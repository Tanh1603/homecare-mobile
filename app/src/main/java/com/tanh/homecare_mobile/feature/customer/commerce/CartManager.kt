package com.tanh.homecare_mobile.feature.customer.commerce

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
    private var cartRepository: CartRepository? = null
) {

    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    private val _cartVersion = MutableStateFlow(0L)
    val cartVersion: StateFlow<Long> = _cartVersion.asStateFlow()

    private val _selectedInstallation = MutableStateFlow<ServiceOfferingItemDto?>(null)
    val selectedInstallation: StateFlow<ServiceOfferingItemDto?> = _selectedInstallation.asStateFlow()
    private val _installationOfferingId = MutableStateFlow<String?>(null)
    val installationOfferingId: StateFlow<String?> = _installationOfferingId.asStateFlow()
    private var selectedInstallProductId: String? = null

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
                    installable = dto.installable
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
            // Preserve the server-selected installation offering ID even before full offering metadata is loaded.
            _selectedInstallation.value = ServiceOfferingItemDto(
                id = response.installationOfferingId,
                providerId = merchantId,
                name = "Dịch vụ lắp đặt đã chọn",
                category = "INSTALLATION"
            )
        }
    }

    suspend fun syncFromServer(): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        return repo.getCart().fold(
            onSuccess = { cart ->
                applyServerCart(cart)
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
        val expectedVersion = _cartVersion.value.takeIf { it > 0L }
        return repo.addItem(
            productId = productId,
            quantity = quantity,
            targetDeviceId = targetDeviceId,
            expectedVersion = expectedVersion,
            replaceMerchant = if (replaceMerchant) true else null
        ).fold(
            onSuccess = { cart ->
                applyServerCart(cart)
                CartSyncResult.Success(cart)
            },
            onFailure = { err -> mapSyncError(repo, err) }
        )
    }

    suspend fun updateQuantitySynced(itemIdOrProductId: String, newQuantity: Int): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        val item = _items.value.firstOrNull {
            it.serverItemId == itemIdOrProductId ||
                it.selectionKey == itemIdOrProductId ||
                it.product.id == itemIdOrProductId
        } ?: return CartSyncResult.Failure("Không tìm thấy sản phẩm trong giỏ hàng")
        val serverId = item.serverItemId ?: return CartSyncResult.Failure("Sản phẩm chưa đồng bộ với máy chủ")
        val expectedVersion = _cartVersion.value.takeIf { it > 0L }
        return if (newQuantity <= 0) {
            repo.removeItem(serverId, expectedVersion)
        } else {
            repo.updateItem(serverId, newQuantity, expectedVersion)
        }.fold(
            onSuccess = { cart ->
                applyServerCart(cart)
                CartSyncResult.Success(cart)
            },
            onFailure = { err -> mapSyncError(repo, err) }
        )
    }

    suspend fun removeItemSynced(itemIdOrProductId: String): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        val item = _items.value.firstOrNull {
            it.serverItemId == itemIdOrProductId ||
                it.selectionKey == itemIdOrProductId ||
                it.product.id == itemIdOrProductId
        } ?: return CartSyncResult.Failure("Không tìm thấy sản phẩm trong giỏ hàng")
        val serverId = item.serverItemId ?: return CartSyncResult.Failure("Sản phẩm chưa đồng bộ với máy chủ")
        return repo.removeItem(serverId, _cartVersion.value.takeIf { it > 0L }).fold(
            onSuccess = { cart ->
                applyServerCart(cart)
                CartSyncResult.Success(cart)
            },
            onFailure = { err -> mapSyncError(repo, err) }
        )
    }

    suspend fun clearCartSynced(): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        return repo.clearCart(_cartVersion.value.takeIf { it > 0L }).fold(
            onSuccess = { cart ->
                applyServerCart(cart)
                CartSyncResult.Success(cart)
            },
            onFailure = { err -> mapSyncError(repo, err) }
        )
    }

    suspend fun setInstallationSynced(offeringId: String, productId: String): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        return repo.setInstallation(offeringId, productId, _cartVersion.value.takeIf { it > 0L }).fold(
            onSuccess = { cart ->
                applyServerCart(cart)
                CartSyncResult.Success(cart)
            },
            onFailure = { err -> mapSyncError(repo, err) }
        )
    }

    suspend fun clearInstallationSynced(): CartSyncResult {
        val repo = cartRepository ?: return CartSyncResult.Failure("Cart repository not configured")
        return repo.clearInstallation(_cartVersion.value.takeIf { it > 0L }).fold(
            onSuccess = { cart ->
                applyServerCart(cart)
                CartSyncResult.Success(cart)
            },
            onFailure = { err -> mapSyncError(repo, err) }
        )
    }

    private suspend fun mapSyncError(repo: CartRepository, err: Throwable): CartSyncResult {
        val apiErr = err as? CartApiException
        return when {
            apiErr?.errorCode == "MIXED_MERCHANT_CART" -> CartSyncResult.MixedMerchantConflict
            apiErr?.errorCode == "CART_VERSION_CONFLICT" || apiErr?.httpStatus == 409 -> {
                val latest = repo.getCart().getOrNull()
                if (latest != null) applyServerCart(latest)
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

    /** Clears local in-memory cart state only (used on logout; preserves server cart). */
    fun clearLocalState() {
        _items.value = emptyList()
        _cartVersion.value = 0L
        _selectedInstallation.value = null
        _installationOfferingId.value = null
        selectedInstallProductId = null
    }

    fun clearCart() {
        clearLocalState()
    }
}
