package com.tanh.homecare_mobile.feature.customer.commerce

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CartItem(
    val product: ProductDto,
    val quantity: Int,
    val targetDeviceId: String? = null,
    val compatibilityStatus: String? = null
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

class CartManager {

    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    private val _selectedInstallation = MutableStateFlow<ServiceOfferingItemDto?>(null)
    val selectedInstallation: StateFlow<ServiceOfferingItemDto?> = _selectedInstallation.asStateFlow()
    private var selectedInstallProductId: String? = null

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

    fun clearCart() {
        _items.value = emptyList()
        _selectedInstallation.value = null
        selectedInstallProductId = null
    }
}
