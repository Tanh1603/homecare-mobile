package com.tanh.homecare_mobile.feature.customer.commerce

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CartManagerTest {

    private lateinit var cartManager: CartManager

    private val productMerchantA1 = ProductDto(
        id = "prd-01",
        merchantId = "mch-01",
        merchantName = "Cửa hàng Điện lạnh Bách Khoa",
        name = "Tụ điều hòa Daikin 35uF",
        category = "AIR_CONDITIONER_PARTS",
        price = PriceDto("185000", "VND"),
        availableQty = 10,
        inStock = true,
        warrantyMonths = 12
    )

    private val productMerchantA2 = ProductDto(
        id = "prd-02",
        merchantId = "mch-01",
        merchantName = "Cửa hàng Điện lạnh Bách Khoa",
        name = "Bộ túi vệ sinh máy lạnh",
        category = "CLEANING",
        price = PriceDto("95000", "VND"),
        availableQty = 20,
        inStock = true,
        returnWindowDays = 7
    )

    private val productMerchantB = ProductDto(
        id = "prd-03",
        merchantId = "mch-02",
        merchantName = "Kho Vật Tư Nước Gia Đình",
        name = "Lõi lọc nước RO số 1 Kangaroo",
        category = "WATER_FILTER",
        price = PriceDto("45000", "VND"),
        availableQty = 15,
        inStock = true,
        returnWindowDays = 7
    )

    @Before
    fun setUp() {
        cartManager = CartManager()
    }

    @Test
    fun addingProductFromSameMerchantSucceeds() {
        val res1 = cartManager.addProduct(productMerchantA1, 2)
        assertTrue(res1 is AddCartResult.Success)
        assertEquals(1, cartManager.items.value.size)
        assertEquals(2, cartManager.items.value[0].quantity)
        assertEquals(370000L, cartManager.totalAmount)

        val res2 = cartManager.addProduct(productMerchantA2, 1)
        assertTrue(res2 is AddCartResult.Success)
        assertEquals(2, cartManager.items.value.size)
        assertEquals(465000L, cartManager.totalAmount)
    }

    @Test
    fun addingProductFromDifferentMerchantDetectsConflict() {
        cartManager.addProduct(productMerchantA1, 1)
        val res = cartManager.addProduct(productMerchantB, 1)

        assertTrue(res is AddCartResult.DifferentMerchantConflict)
        val conflict = res as AddCartResult.DifferentMerchantConflict
        assertEquals("mch-01", conflict.currentMerchantId)
        assertEquals("mch-02", conflict.newProduct.merchantId)
        // Giỏ cũ chưa bị xóa
        assertEquals(1, cartManager.items.value.size)
    }

    @Test
    fun clearingAndReplacingCartWithNewMerchantWorks() {
        cartManager.addProduct(productMerchantA1, 1)
        cartManager.clearAndAdd(productMerchantB, 3)

        assertEquals(1, cartManager.items.value.size)
        assertEquals("mch-02", cartManager.currentMerchantId)
        assertEquals(3, cartManager.items.value[0].quantity)
        assertEquals(135000L, cartManager.totalAmount)
    }

    @Test
    fun quantityCannotExceedAvailableStock() {
        cartManager.addProduct(productMerchantA1, 8)
        cartManager.updateQuantity("prd-01", 15) // availableQty is 10

        assertEquals(10, cartManager.items.value[0].quantity)
    }

    @Test
    fun sameProductForDistinctTargetDevicesKeepsSeparateCartItemsAndKeys() {
        cartManager.addProduct(productMerchantA1, 1, targetDeviceId = "dev-A", compatibilityStatus = "VERIFIED_COMPATIBLE")
        cartManager.addProduct(productMerchantA1, 2, targetDeviceId = "dev-B", compatibilityStatus = "UNKNOWN")

        assertEquals(2, cartManager.items.value.size)
        assertEquals(370000L + 185000L, cartManager.totalAmount)
        val itemA = cartManager.items.value.first { it.targetDeviceId == "dev-A" }
        val itemB = cartManager.items.value.first { it.targetDeviceId == "dev-B" }
        cartManager.updateQuantity(itemB.selectionKey, 3)
        assertEquals(1, cartManager.items.value.first { it.targetDeviceId == "dev-A" }.quantity)
        assertEquals(3, cartManager.items.value.first { it.targetDeviceId == "dev-B" }.quantity)
    }
}
