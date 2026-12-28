package com.tanh.homecare_mobile.feature.customer.commerce

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CartItem(
    val product: ProductDto,
    val quantity: Int,
    val targetDeviceId: String? = null,
    val compatibilityStatus: String? = null,
    val serverItemId: String? = null
) {
    val selectionKey: String
        get() = "${product.id}:${targetDeviceId ?: "none"}"

    val subtotal: Long
        get() = product.resolvedUnitPrice * quantity
}

sealed interface AddCartResult {
    data class Success(val item: CartItem) : AddCartResult
    data class DifferentMerchantConflict(
        val currentMerchantId: String,
        val newProduct: ProductDto
    ) : AddCartResult
}

sealed interface CartSyncResult {
    data class Success(val cart: CartResponseDto) : CartSyncResult
    data object MixedMerchantConflict : CartSyncResult
    data class VersionConflict(val refreshedCart: CartResponseDto?) : CartSyncResult
    data class Failure(val message: String, val httpStatus: Int? = null) : CartSyncResult
}

class CartManager(
    private var cartRepository: CartRepository? = null,
    private val debounceMs: Long = 300L
) {

    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    private val _cartVersion = MutableStateFlow<Long?>(null)
    val cartVersion: StateFlow<Long?> = _cartVersion.asStateFlow()

    private val _selectedInstallation = MutableStateFlow<ServiceOfferingItemDto?>(null)
    val selectedInstallation: StateFlow<ServiceOfferingItemDto?> = _selectedInstallation.asStateFlow()
    private val _installationOfferingId = MutableStateFlow<String?>(null)
    val installationOfferingId: StateFlow<String?> = _installationOfferingId.asStateFlow()
    private var selectedInstallProductId: String? = null

    private val _hasPendingMutations = MutableStateFlow(false)
    val hasPendingMutations: StateFlow<Boolean> = _hasPendingMutations.asStateFlow()

    private val writeMutex = Mutex()
    private val debounceJobs = mutableMapOf<String, Job>()
    private var pendingMutationCount = 0
    private var sessionGeneration = 0L
    private var editSequence = 0L

    fun attachRepository(repository: CartRepository?) {
        cartRepository = repository
    }

    fun setInstallationOffering(offering: ServiceOfferingItemDto?, productId: String? = null) {
        _selectedInstallation.value = offering
        selectedInstallProductId = if (offering != null) productId else null
    }

    private fun syncSelectedInstallation() {
        val currentOffering = _selectedInstallation.value ?: return
        val installableItems = _items.value.filter { it.product.installable }
        val totalInstallableQty = installableItems.sumOf { it.quantity }
        val targetStillValid = selectedInstallProductId == null ||
            installableItems.any { it.product.id == selectedInstallProductId }
        if (totalInstallableQty != 1 || !targetStillValid) {
            _selectedInstallation.value = null
            selectedInstallProductId = null
        }
    }

    private fun incrementPending() {
        pendingMutationCount += 1
        _hasPendingMutations.value = true
    }

    private fun decrementPending() {
        pendingMutationCount = (pendingMutationCount - 1).coerceAtLeast(0)
        _hasPendingMutations.value = pendingMutationCount > 0 || debounceJobs.isNotEmpty()
    }

    private fun cancelDebounceJobs() {
        debounceJobs.values.forEach { it.cancel() }
        debounceJobs.clear()
        _hasPendingMutations.value = pendingMutationCount > 0
    }

    val currentMerchantId: String?
        get() = _items.value.firstOrNull()?.product?.merchantId

    val currentMerchantName: String?
        get() = _items.value.firstOrNull()?.product?.merchantName

    val totalAmount: Long
        get() = _items.value.sumOf { it.subtotal }

    fun applyServerCart(response: CartResponseDto) {
        val merchantId = response.merchantId.orEmpty()
        val merchantName = response.merchantName.orEmpty()
        val mapped = response.items.map { dto ->
            CartItem(
                product = ProductDto(
                    id = dto.productId,
                    merchantId = merchantId,
                    merchantName = merchantName,
                    name = dto.name ?: dto.sku ?: "Sản phẩm HomeCare",
                    category = dto.category.orEmpty(),
                    price = PriceDto(dto.unitPrice.toString(), "VND"),
                    availableQty = dto.availableQty,
                    inStock = dto.availableQty > 0 && dto.active,
                    installable = dto.installable,
                    defaultInstallCategory = dto.defaultInstallCategory
                ),
                quantity = dto.quantity,
                targetDeviceId = dto.targetDeviceId,
                serverItemId = dto.id
            )
        }
        _items.value = mapped
        _cartVersion.value = response.version
        _installationOfferingId.value = response.installationOfferingId
        selectedInstallProductId = response.installationProductId
        if (response.installationOfferingId == null) {
            _selectedInstallation.value = null
            selectedInstallProductId = null
        } else if (_selectedInstallation.value?.id != response.installationOfferingId) {
            // Do not fabricate provider/price metadata; let UI resolve real offering details from backend API.
            _selectedInstallation.value = null
        }
    }

    private fun reconcileServerCart(
        response: CartResponseDto,
        requestGen: Long,
        requestSeq: Long
    ) {
        if (requestGen != sessionGeneration) return
        if (requestSeq == editSequence) {
            applyServerCart(response)
        } else {
            // Newer local optimistic edit exists; advance authoritative version without clobbering UI
            _cartVersion.value = response.version
        }
    }

    suspend fun syncFromServer(): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        val requestGen = sessionGeneration
        val requestSeq = editSequence
        return repo.getCart().fold(
            onSuccess = { cart ->
                reconcileServerCart(cart, requestGen, requestSeq)
                CartSyncResult.Success(cart)
            },
            onFailure = { err ->
                val apiErr = err as? CartApiException
                CartSyncResult.Failure(err.message ?: "Không thể tải giỏ hàng", apiErr?.httpStatus)
            }
        )
    }

    suspend fun addProductSynced(
        productId: String,
        quantity: Int = 1,
        targetDeviceId: String? = null,
        replaceMerchant: Boolean = false
    ): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        val requestGen = sessionGeneration
        incrementPending()
        return try {
            writeMutex.withLock {
                if (requestGen != sessionGeneration) {
                    return@withLock CartSyncResult.Failure("Phiên làm việc đã thay đổi")
                }
                val requestSeq = ++editSequence
                val expectedVersion = _cartVersion.value
                repo.addItem(
                    productId = productId,
                    quantity = quantity,
                    targetDeviceId = targetDeviceId,
                    expectedVersion = expectedVersion,
                    replaceMerchant = if (replaceMerchant) true else null
                ).fold(
                    onSuccess = { cart ->
                        reconcileServerCart(cart, requestGen, requestSeq)
                        CartSyncResult.Success(cart)
                    },
                    onFailure = { err -> mapSyncError(repo, err, requestGen) }
                )
            }
        } finally {
            decrementPending()
        }
    }

    /**
     * Optimistically updates item quantity in StateFlow immediately and coalesces rapid clicks
     * within [debounceMs] into a single serialized backend request.
     */
    fun updateQuantityDebounced(
        itemIdOrProductId: String,
        newQuantity: Int,
        scope: CoroutineScope,
        onResult: (CartSyncResult) -> Unit = {}
    ) {
        val repo = cartRepository
        if (repo == null) {
            onResult(CartSyncResult.Failure("Cart repository not configured"))
            return
        }
        val item = findItem(itemIdOrProductId)
        if (item == null) {
            onResult(CartSyncResult.Failure("Không tìm thấy sản phẩm trong giỏ hàng"))
            return
        }
        val serverId = item.serverItemId
        if (serverId == null) {
            onResult(CartSyncResult.Failure("Sản phẩm chưa đồng bộ với máy chủ"))
            return
        }

        val requestGen = sessionGeneration
        val requestSeq = ++editSequence
        val clampedQty = if (newQuantity <= 0) 0 else newQuantity.coerceAtMost(item.product.availableQty.coerceAtLeast(1))
        applyOptimisticItemQuantity(serverId, clampedQty)

        debounceJobs.remove(serverId)?.cancel()
        val job = scope.launch {
            delay(debounceMs)
            debounceJobs.remove(serverId)
            incrementPending()
            val result = try {
                writeMutex.withLock {
                    if (requestGen != sessionGeneration) {
                        return@withLock CartSyncResult.Failure("Phiên làm việc đã thay đổi")
                    }
                    val expectedVersion = _cartVersion.value
                    val apiResult = if (clampedQty <= 0) {
                        repo.removeItem(serverId, expectedVersion)
                    } else {
                        repo.updateItem(serverId, clampedQty, expectedVersion)
                    }
                    apiResult.fold(
                        onSuccess = { cart ->
                            reconcileServerCart(cart, requestGen, requestSeq)
                            CartSyncResult.Success(cart)
                        },
                        onFailure = { err ->
                            val mapped = mapSyncError(repo, err, requestGen)
                            if (mapped is CartSyncResult.Failure && requestGen == sessionGeneration) {
                                repo.getCart().getOrNull()?.let { applyServerCart(it) }
                            }
                            mapped
                        }
                    )
                }
            } finally {
                decrementPending()
            }
            if (requestGen == sessionGeneration) {
                onResult(result)
            }
        }
        debounceJobs[serverId] = job
        _hasPendingMutations.value = true
    }

    suspend fun updateQuantitySynced(itemIdOrProductId: String, newQuantity: Int): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        val item = findItem(itemIdOrProductId)
            ?: return CartSyncResult.Failure("Không tìm thấy sản phẩm trong giỏ hàng")
        val serverId = item.serverItemId ?: return CartSyncResult.Failure("Sản phẩm chưa đồng bộ với máy chủ")

        debounceJobs.remove(serverId)?.cancel()
        val requestGen = sessionGeneration
        val previousItems = _items.value
        val requestSeq = ++editSequence
        applyOptimisticItemQuantity(serverId, newQuantity)

        incrementPending()
        return try {
            writeMutex.withLock {
                if (requestGen != sessionGeneration) {
                    return@withLock CartSyncResult.Failure("Phiên làm việc đã thay đổi")
                }
                val expectedVersion = _cartVersion.value
                val apiResult = if (newQuantity <= 0) {
                    repo.removeItem(serverId, expectedVersion)
                } else {
                    repo.updateItem(serverId, newQuantity, expectedVersion)
                }
                apiResult.fold(
                    onSuccess = { cart ->
                        reconcileServerCart(cart, requestGen, requestSeq)
                        CartSyncResult.Success(cart)
                    },
                    onFailure = { err ->
                        val mapped = mapSyncError(repo, err, requestGen)
                        if (mapped is CartSyncResult.Failure && requestGen == sessionGeneration && requestSeq == editSequence) {
                            _items.value = previousItems
                            syncSelectedInstallation()
                        }
                        mapped
                    }
                )
            }
        } finally {
            decrementPending()
        }
    }

    suspend fun removeItemSynced(itemIdOrProductId: String): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        val item = findItem(itemIdOrProductId)
            ?: return CartSyncResult.Failure("Không tìm thấy sản phẩm trong giỏ hàng")
        val serverId = item.serverItemId ?: return CartSyncResult.Failure("Sản phẩm chưa đồng bộ với máy chủ")

        debounceJobs.remove(serverId)?.cancel()
        val requestGen = sessionGeneration
        val previousItems = _items.value
        val requestSeq = ++editSequence
        applyOptimisticItemQuantity(serverId, 0)

        incrementPending()
        return try {
            writeMutex.withLock {
                if (requestGen != sessionGeneration) {
                    return@withLock CartSyncResult.Failure("Phiên làm việc đã thay đổi")
                }
                repo.removeItem(serverId, _cartVersion.value).fold(
                    onSuccess = { cart ->
                        reconcileServerCart(cart, requestGen, requestSeq)
                        CartSyncResult.Success(cart)
                    },
                    onFailure = { err ->
                        val mapped = mapSyncError(repo, err, requestGen)
                        if (mapped is CartSyncResult.Failure && requestGen == sessionGeneration && requestSeq == editSequence) {
                            _items.value = previousItems
                            syncSelectedInstallation()
                        }
                        mapped
                    }
                )
            }
        } finally {
            decrementPending()
        }
    }

    suspend fun clearCartSynced(): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        cancelDebounceJobs()
        val requestGen = sessionGeneration
        val previousItems = _items.value
        val requestSeq = ++editSequence
        _items.value = emptyList()
        syncSelectedInstallation()

        incrementPending()
        return try {
            writeMutex.withLock {
                if (requestGen != sessionGeneration) {
                    return@withLock CartSyncResult.Failure("Phiên làm việc đã thay đổi")
                }
                repo.clearCart(_cartVersion.value).fold(
                    onSuccess = { cart ->
                        reconcileServerCart(cart, requestGen, requestSeq)
                        CartSyncResult.Success(cart)
                    },
                    onFailure = { err ->
                        val mapped = mapSyncError(repo, err, requestGen)
                        if (mapped is CartSyncResult.Failure && requestGen == sessionGeneration && requestSeq == editSequence) {
                            _items.value = previousItems
                            syncSelectedInstallation()
                        }
                        mapped
                    }
                )
            }
        } finally {
            decrementPending()
        }
    }

    suspend fun setInstallationSynced(offeringId: String, productId: String): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        val requestGen = sessionGeneration
        incrementPending()
        return try {
            writeMutex.withLock {
                if (requestGen != sessionGeneration) {
                    return@withLock CartSyncResult.Failure("Phiên làm việc đã thay đổi")
                }
                val requestSeq = ++editSequence
                repo.setInstallation(offeringId, productId, _cartVersion.value).fold(
                    onSuccess = { cart ->
                        reconcileServerCart(cart, requestGen, requestSeq)
                        CartSyncResult.Success(cart)
                    },
                    onFailure = { err -> mapSyncError(repo, err, requestGen) }
                )
            }
        } finally {
            decrementPending()
        }
    }

    suspend fun clearInstallationSynced(): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        val requestGen = sessionGeneration
        incrementPending()
        return try {
            writeMutex.withLock {
                if (requestGen != sessionGeneration) {
                    return@withLock CartSyncResult.Failure("Phiên làm việc đã thay đổi")
                }
                val requestSeq = ++editSequence
                repo.clearInstallation(_cartVersion.value).fold(
                    onSuccess = { cart ->
                        reconcileServerCart(cart, requestGen, requestSeq)
                        CartSyncResult.Success(cart)
                    },
                    onFailure = { err -> mapSyncError(repo, err, requestGen) }
                )
            }
        } finally {
            decrementPending()
        }
    }

    private fun findItem(itemIdOrProductId: String): CartItem? =
        _items.value.firstOrNull {
            it.serverItemId == itemIdOrProductId ||
                it.selectionKey == itemIdOrProductId ||
                it.product.id == itemIdOrProductId
        }

    private fun applyOptimisticItemQuantity(serverId: String, newQuantity: Int) {
        if (newQuantity <= 0) {
            _items.update { list -> list.filterNot { it.serverItemId == serverId } }
        } else {
            _items.update { list ->
                list.map { item ->
                    if (item.serverItemId == serverId) item.copy(quantity = newQuantity) else item
                }
            }
        }
        syncSelectedInstallation()
    }

    private suspend fun mapSyncError(
        repo: CartRepository,
        err: Throwable,
        requestGen: Long
    ): CartSyncResult {
        val apiErr = err as? CartApiException
        return when {
            apiErr?.errorCode == "MIXED_MERCHANT_CART" -> CartSyncResult.MixedMerchantConflict
            apiErr?.errorCode == "CART_VERSION_CONFLICT" || apiErr?.httpStatus == 409 -> {
                val latest = repo.getCart().getOrNull()
                if (latest != null && requestGen == sessionGeneration) {
                    applyServerCart(latest)
                }
                CartSyncResult.VersionConflict(latest)
            }
            else -> CartSyncResult.Failure(err.message ?: "Không thể cập nhật giỏ hàng", apiErr?.httpStatus)
        }
    }

    fun addProduct(
        product: ProductDto,
        quantity: Int = 1,
        targetDeviceId: String? = null,
        compatibilityStatus: String? = null
    ): AddCartResult {
        val currentMerchant = currentMerchantId
        if (currentMerchant != null && currentMerchant != product.merchantId) {
            return AddCartResult.DifferentMerchantConflict(
                currentMerchantId = currentMerchant,
                newProduct = product
            )
        }

        val maxQty = product.availableQty.coerceAtLeast(1)
        val clampedQty = quantity.coerceIn(1, maxQty)
        var updatedItem: CartItem? = null

        _items.update { currentList ->
            val existingIndex = currentList.indexOfFirst {
                it.product.id == product.id && it.targetDeviceId == targetDeviceId
            }
            if (existingIndex >= 0) {
                val existing = currentList[existingIndex]
                val newQty = (existing.quantity + clampedQty).coerceAtMost(product.availableQty)
                val newItem = existing.copy(
                    quantity = newQty,
                    compatibilityStatus = compatibilityStatus ?: existing.compatibilityStatus
                )
                updatedItem = newItem
                currentList.toMutableList().apply { set(existingIndex, newItem) }
            } else {
                val newItem = CartItem(
                    product = product,
                    quantity = clampedQty,
                    targetDeviceId = targetDeviceId,
                    compatibilityStatus = compatibilityStatus
                )
                updatedItem = newItem
                currentList + newItem
            }
        }

        syncSelectedInstallation()
        return AddCartResult.Success(updatedItem ?: CartItem(product, clampedQty, targetDeviceId, compatibilityStatus))
    }

    fun clearAndAdd(
        product: ProductDto,
        quantity: Int = 1,
        targetDeviceId: String? = null,
        compatibilityStatus: String? = null
    ): AddCartResult {
        clearCart()
        return addProduct(product, quantity, targetDeviceId, compatibilityStatus)
    }

    fun updateQuantity(productIdOrKey: String, newQuantity: Int) {
        if (newQuantity <= 0) {
            removeItem(productIdOrKey)
            return
        }

        _items.update { currentList ->
            currentList.map { item ->
                if (item.selectionKey == productIdOrKey || item.product.id == productIdOrKey) {
                    val maxQty = item.product.availableQty
                    item.copy(quantity = newQuantity.coerceIn(1, maxQty))
                } else {
                    item
                }
            }
        }
        syncSelectedInstallation()
    }

    fun removeItem(productIdOrKey: String) {
        _items.update { currentList ->
            currentList.filterNot { it.selectionKey == productIdOrKey || it.product.id == productIdOrKey }
        }
        syncSelectedInstallation()
    }

    /** Clears local in-memory cart state and invalidates in-flight/debounced mutations (used on logout/account switch). */
    fun clearLocalState() {
        sessionGeneration += 1
        editSequence += 1
        cancelDebounceJobs()
        pendingMutationCount = 0
        _hasPendingMutations.value = false
        _items.value = emptyList()
        _cartVersion.value = null
        _selectedInstallation.value = null
        _installationOfferingId.value = null
        selectedInstallProductId = null
    }

    fun clearCart() {
        clearLocalState()
    }
}
