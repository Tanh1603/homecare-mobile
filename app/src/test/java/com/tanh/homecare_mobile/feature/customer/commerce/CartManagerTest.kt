package com.tanh.homecare_mobile.feature.customer.commerce

import kotlinx.coroutines.runBlocking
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
        cartManager.updateQuantity("prd-01", 15)

        assertEquals(10, cartManager.items.value[0].quantity)
    }

    @Test
    fun sameProductForDistinctTargetDevicesKeepsSeparateCartItemsAndKeys() {
        cartManager.addProduct(productMerchantA1, 1, targetDeviceId = "dev-A", compatibilityStatus = "VERIFIED_COMPATIBLE")
        cartManager.addProduct(productMerchantA1, 2, targetDeviceId = "dev-B", compatibilityStatus = "UNKNOWN")

        assertEquals(2, cartManager.items.value.size)
        assertEquals(370000L + 185000L, cartManager.totalAmount)
        val itemB = cartManager.items.value.first { it.targetDeviceId == "dev-B" }
        cartManager.updateQuantity(itemB.selectionKey, 3)
        assertEquals(1, cartManager.items.value.first { it.targetDeviceId == "dev-A" }.quantity)
        assertEquals(3, cartManager.items.value.first { it.targetDeviceId == "dev-B" }.quantity)
    }

    @Test
    fun syncFromServerAppliesItemsAndVersionAndLogoutClearsLocalOnly() = runBlocking {
        var deleteCalled = false
        val fakeRepo = object : CartRepository {
            private val snapshot = CartResponseDto(
                cartId = "cart-1",
                version = 3L,
                merchantId = "mch-01",
                merchantName = "Bách Khoa",
                items = listOf(
                    CartItemResponseDto(
                        id = "ci-1",
                        productId = "prd-01",
                        name = "Tụ Daikin",
                        unitPrice = 185000L,
                        quantity = 2,
                        availableQty = 10,
                        active = true
                    )
                ),
                subtotal = 370000L,
                totalQuantity = 2
            )

            override suspend fun getCart() = Result.success(snapshot)
            override suspend fun addItem(
                productId: String,
                quantity: Int,
                targetDeviceId: String?,
                expectedVersion: Long?,
                replaceMerchant: Boolean?
            ) = Result.failure<CartResponseDto>(CartApiException(409, "MIXED_MERCHANT_CART", "Khác cửa hàng"))

            override suspend fun updateItem(itemId: String, quantity: Int, expectedVersion: Long?) =
                Result.failure<CartResponseDto>(CartApiException(409, "CART_VERSION_CONFLICT", "Phiên bản cũ"))

            override suspend fun removeItem(itemId: String, expectedVersion: Long?) = Result.success(snapshot)
            override suspend fun clearCart(expectedVersion: Long?): Result<CartResponseDto> {
                deleteCalled = true
                return Result.success(CartResponseDto())
            }
            override suspend fun setInstallation(offeringId: String, productId: String, expectedVersion: Long?) =
                Result.success(snapshot.copy(installationOfferingId = offeringId, installationProductId = productId))
            override suspend fun clearInstallation(expectedVersion: Long?) = Result.success(snapshot)
        }

        val synced = CartManager(fakeRepo)
        val loadRes = synced.syncFromServer()
        assertTrue(loadRes is CartSyncResult.Success)
        assertEquals(3L, synced.cartVersion.value)
        assertEquals("ci-1", synced.items.value.single().serverItemId)

        val mixRes = synced.addProductSynced("prd-03", 1)
        assertTrue(mixRes is CartSyncResult.MixedMerchantConflict)

        val conflictRes = synced.updateQuantitySynced("ci-1", 4)
        assertTrue(conflictRes is CartSyncResult.VersionConflict)

        synced.clearLocalState()
        assertTrue(synced.items.value.isEmpty())
        assertEquals(null, synced.cartVersion.value)
        assertTrue(!deleteCalled)

        // Verify version 0L is preserved as expectedVersion = 0L (never dropped to null)
        var capturedExpectedVersion: Long? = -1L
        val zeroVerRepo = object : CartRepository {
            override suspend fun getCart() = Result.success(CartResponseDto(cartId = "c0", version = 0L))
            override suspend fun addItem(
                productId: String,
                quantity: Int,
                targetDeviceId: String?,
                expectedVersion: Long?,
                replaceMerchant: Boolean?
            ): Result<CartResponseDto> {
                capturedExpectedVersion = expectedVersion
                return Result.success(CartResponseDto(cartId = "c0", version = 1L, installationOfferingId = "off-1"))
            }
            override suspend fun updateItem(itemId: String, quantity: Int, expectedVersion: Long?) = Result.success(CartResponseDto())
            override suspend fun removeItem(itemId: String, expectedVersion: Long?) = Result.success(CartResponseDto())
            override suspend fun clearCart(expectedVersion: Long?) = Result.success(CartResponseDto())
            override suspend fun setInstallation(offeringId: String, productId: String, expectedVersion: Long?) = Result.success(CartResponseDto())
            override suspend fun clearInstallation(expectedVersion: Long?) = Result.success(CartResponseDto())
        }
        val zeroManager = CartManager(zeroVerRepo)
        zeroManager.syncFromServer()
        assertEquals(0L, zeroManager.cartVersion.value)
        zeroManager.addProductSynced("prd-01", 1)
        assertEquals(0L, capturedExpectedVersion)
        // Does not fabricate ServiceOfferingItemDto metadata on server sync
        assertEquals("off-1", zeroManager.installationOfferingId.value)
        assertEquals(null, zeroManager.selectedInstallation.value)

        // Verify clearInstallationSynced removes installation on server & local state
        val clearInstallRes = zeroManager.clearInstallationSynced()
        assertTrue(clearInstallRes is CartSyncResult.Success)
        assertEquals(null, zeroManager.installationOfferingId.value)
    }

    @Test
    fun emptyCartPullToRefreshPopulatesItemsAddedOnAnotherDevice() = runBlocking {
        var calls = 0
        val remoteAddedRepo = object : CartRepository {
            override suspend fun getCart(): Result<CartResponseDto> {
                calls++
                return if (calls == 1) {
                    Result.success(CartResponseDto(cartId = null, version = 0L, items = emptyList()))
                } else {
                    Result.success(
                        CartResponseDto(
                            cartId = "c-sync",
                            version = 1L,
                            merchantId = "mch-01",
                            merchantName = "Shop A",
                            items = listOf(
                                CartItemResponseDto(
                                    id = "ci-web",
                                    productId = "prd-01",
                                    name = "Tụ Daikin",
                                    unitPrice = 185000L,
                                    quantity = 1,
                                    availableQty = 5,
                                    active = true
                                )
                            ),
                            subtotal = 185000L,
                            totalQuantity = 1
                        )
                    )
                }
            }
            override suspend fun addItem(productId: String, quantity: Int, targetDeviceId: String?, expectedVersion: Long?, replaceMerchant: Boolean?) = Result.success(CartResponseDto())
            override suspend fun updateItem(itemId: String, quantity: Int, expectedVersion: Long?) = Result.success(CartResponseDto())
            override suspend fun removeItem(itemId: String, expectedVersion: Long?) = Result.success(CartResponseDto())
            override suspend fun clearCart(expectedVersion: Long?) = Result.success(CartResponseDto())
            override suspend fun setInstallation(offeringId: String, productId: String, expectedVersion: Long?) =
                Result.failure<CartResponseDto>(CartApiException(409, "CART_VERSION_CONFLICT", "Stale"))
            override suspend fun clearInstallation(expectedVersion: Long?) = Result.success(CartResponseDto())
        }

        val mgr = CartManager(remoteAddedRepo)
        mgr.syncFromServer()
        assertTrue(mgr.items.value.isEmpty())

        // Simulate pull-to-refresh on empty cart after Web added a product
        val refreshRes = mgr.syncFromServer()
        assertTrue(refreshRes is CartSyncResult.Success)
        assertEquals(1, mgr.items.value.size)
        assertEquals("ci-web", mgr.items.value.single().serverItemId)

        // Failed/conflicted setInstallationSynced returns VersionConflict without mutating local installation
        val conflictInstall = mgr.setInstallationSynced("off-99", "prd-01")
        assertTrue(conflictInstall is CartSyncResult.VersionConflict)
        assertEquals(null, mgr.selectedInstallation.value)
    }
}
