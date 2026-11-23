package com.tanh.homecare_mobile.feature.customer.commerce

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CartItem(
    val product: ProductDto,
    val quantity: Int,
    val targetDeviceId: String? = null
) {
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

    val currentMerchantId: String?
        get() = _items.value.firstOrNull()?.product?.merchantId

    val currentMerchantName: String?
        get() = _items.value.firstOrNull()?.product?.merchantName

    val totalAmount: Long
        get() = _items.value.sumOf { it.subtotal }

    fun addProduct(product: ProductDto, quantity: Int = 1, targetDeviceId: String? = null): AddCartResult {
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
            val existingIndex = currentList.indexOfFirst { it.product.id == product.id }
            if (existingIndex >= 0) {
                val existing = currentList[existingIndex]
                val newQty = (existing.quantity + clampedQty).coerceAtMost(product.availableQty)
                val newItem = existing.copy(
                    quantity = newQty,
                    targetDeviceId = targetDeviceId ?: existing.targetDeviceId
                )
                updatedItem = newItem
                currentList.toMutableList().apply { set(existingIndex, newItem) }
            } else {
                val newItem = CartItem(product = product, quantity = clampedQty, targetDeviceId = targetDeviceId)
                updatedItem = newItem
                currentList + newItem
            }
        }

        return AddCartResult.Success(updatedItem ?: CartItem(product, clampedQty, targetDeviceId))
    }

    fun clearAndAdd(product: ProductDto, quantity: Int = 1, targetDeviceId: String? = null): AddCartResult {
        clearCart()
        return addProduct(product, quantity, targetDeviceId)
    }

    fun updateQuantity(productId: String, newQuantity: Int) {
        if (newQuantity <= 0) {
            removeItem(productId)
            return
        }

        _items.update { currentList ->
            currentList.map { item ->
                if (item.product.id == productId) {
                    val maxQty = item.product.availableQty
                    item.copy(quantity = newQuantity.coerceIn(1, maxQty))
                } else {
                    item
                }
            }
        }
    }

    fun removeItem(productId: String) {
        _items.update { currentList ->
            currentList.filterNot { it.product.id == productId }
        }
    }

    fun clearCart() {
        _items.value = emptyList()
    }
}
