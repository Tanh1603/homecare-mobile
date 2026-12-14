package com.tanh.homecare_mobile.feature.customer.commerce

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PendingCheckoutStoreDataStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    private val sampleProduct = ProductDto(
        id = "prd-ds-1",
        merchantId = "mch-01",
        merchantName = "HomeCare Shop",
        name = "Tụ đề điều hòa",
        category = "AC",
        price = PriceDto("250000", "VND"),
        availableQty = 5,
        inStock = true,
        warrantyMonths = 6
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun openStore(file: File): Pair<CoroutineScope, DataStorePendingCheckoutStore> {
        val scope = CoroutineScope(SupervisorJob() + testDispatcher)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file }
        )
        return scope to DataStorePendingCheckoutStore(dataStore)
    }

    @Test
    fun realDataStoreFilePersistsOrderAndPaymentKeysAcrossStoreReopen() = runTest(testDispatcher) {
        val prefsFile = File(tempFolder.newFolder("ds-restart"), "pending_checkout.preferences_pb")

        // Process 1: write keys to disk, then close DataStore scope
        val (scope1, store1) = openStore(prefsFile)
        val orderKey1 = store1.getOrCreateOrderKey("user-A", "fp-cod-1")
        val payKey1 = store1.getOrCreatePaymentKey("user-A", "ord-100")
        scope1.cancel()
        scope1.coroutineContext[Job]?.join()

        // Process 2: brand new DataStore instance reading the same file from disk
        val (scope2, store2) = openStore(prefsFile)
        try {
            val orderKey2 = store2.getOrCreateOrderKey("user-A", "fp-cod-1")
            val payKey2 = store2.getOrCreatePaymentKey("user-A", "ord-100")
            assertEquals(orderKey1, orderKey2)
            assertEquals(payKey1, payKey2)
        } finally {
            scope2.cancel()
            scope2.coroutineContext[Job]?.join()
        }
    }

    @Test
    fun concurrentGetOrCreateOrderKeyReturnsSingleKeyForSameFingerprint() = runTest(testDispatcher) {
        val prefsFile = File(tempFolder.newFolder("ds-concurrent"), "pending_checkout.preferences_pb")
        val (scope, store) = openStore(prefsFile)
        try {
            val keys = (1..16).map {
                async {
                    store.getOrCreateOrderKey("user-concurrent", "same-fp-123")
                }
            }.awaitAll()
            assertEquals(1, keys.toSet().size)
        } finally {
            scope.cancel()
            scope.coroutineContext[Job]?.join()
        }
    }

    @Test
    fun persistenceFailureFailsClosedWithoutCallingCreateOrderOrCreatePaymentAttempt() = runTest {
        val failingStore = object : PendingCheckoutStore {
            override suspend fun getOrCreateOrderKey(accountScope: String, fingerprint: String): String {
                throw IOException("Simulated DataStore write failure")
            }

            override suspend fun clearPendingOrder(accountScope: String) {}
            override suspend fun getOrCreatePaymentKey(
                accountScope: String,
                orderId: String,
                forceNewAttempt: Boolean
            ): String {
                throw IOException("Simulated DataStore write failure")
            }

            override suspend fun clearPendingPayment(accountScope: String, orderId: String) {}
            override suspend fun clearAccount(accountScope: String) {}
        }

        val repo = RecordingCommerceRepository(codEnabled = true)
        val cart = CartManager().apply { addProduct(sampleProduct, 1) }
        val vm = CommerceCheckoutViewModel(cart, repo, failingStore) { "user-fail" }
        vm.loadCapabilities()
        advanceUntilIdle()

        vm.checkout(shippingAddress = "123 Le Loi", paymentMethod = "COD")
        advanceUntilIdle()
        assertTrue(vm.uiState.value is CheckoutUiState.Error)
        assertEquals(0, repo.createOrderCalls)

        vm.resetState()
        vm.payExistingOrder("ord-existing-1")
        advanceUntilIdle()
        assertTrue(vm.uiState.value is CheckoutUiState.Error)
        assertEquals(0, repo.paymentAttemptCalls)
    }

    @Test
    fun lostPaymentResponseAndReopenedStoreReusesPaymentKeyFromActivityOrVnpayResult() = runTest(testDispatcher) {
        val prefsFile = File(tempFolder.newFolder("ds-pay-retry"), "pending_checkout.preferences_pb")
        val repo = RecordingCommerceRepository(codEnabled = true).apply {
            failNextPaymentAttempt = true
        }

        // Attempt 1 (lost response)
        val (scope1, store1) = openStore(prefsFile)
        val vm1 = CommerceCheckoutViewModel(CartManager(), repo, store1) { "user-pay" }
        vm1.payExistingOrder("ord-retry-55")
        advanceUntilIdle()
        val firstPayKey = repo.lastPaymentIdempotencyKey
        assertTrue(vm1.uiState.value is CheckoutUiState.Error)
        scope1.cancel()
        scope1.coroutineContext[Job]?.join()

        // Reopen store (process restart) and retry from Activity / VNPay Result
        repo.failNextPaymentAttempt = false
        val (scope2, store2) = openStore(prefsFile)
        try {
            val vm2 = CommerceCheckoutViewModel(CartManager(), repo, store2) { "user-pay" }
            vm2.payExistingOrder("ord-retry-55")
            advanceUntilIdle()
            val retryPayKey = repo.lastPaymentIdempotencyKey
            assertEquals(firstPayKey, retryPayKey)
            assertTrue(vm2.uiState.value is CheckoutUiState.LaunchingPayment)
        } finally {
            scope2.cancel()
            scope2.coroutineContext[Job]?.join()
        }
    }

    @Test
    fun accountScopesIsolateKeysAndClearAccountOnlyClearsLoggedOutUser() = runTest(testDispatcher) {
        val prefsFile = File(tempFolder.newFolder("ds-accounts"), "pending_checkout.preferences_pb")
        val (scope, store) = openStore(prefsFile)
        try {
            val keyUserA = store.getOrCreateOrderKey("user-A", "shared-fp")
            val keyUserB = store.getOrCreateOrderKey("user-B", "shared-fp")
            assertNotEquals(keyUserA, keyUserB)

            val payUserA = store.getOrCreatePaymentKey("user-A", "ord-1")
            val payUserB = store.getOrCreatePaymentKey("user-B", "ord-1")
            assertNotEquals(payUserA, payUserB)

            // Logout user-A -> clears user-A only; user-B remains intact
            store.clearAccount("user-A")
            val newKeyUserA = store.getOrCreateOrderKey("user-A", "shared-fp")
            val stillKeyUserB = store.getOrCreateOrderKey("user-B", "shared-fp")
            val stillPayUserB = store.getOrCreatePaymentKey("user-B", "ord-1")

            assertNotEquals(keyUserA, newKeyUserA)
            assertEquals(keyUserB, stillKeyUserB)
            assertEquals(payUserB, stillPayUserB)
        } finally {
            scope.cancel()
            scope.coroutineContext[Job]?.join()
        }
    }

    private class RecordingCommerceRepository(
        private val codEnabled: Boolean = false
    ) : CommerceRepository {
        var createOrderCalls = 0
        var paymentAttemptCalls = 0
        var failNextPaymentAttempt = false
        var lastPaymentIdempotencyKey: String? = null

        override suspend fun getCapabilities(): Result<CommerceCapabilitiesResponse> =
            Result.success(CommerceCapabilitiesResponse(codEnabled = codEnabled))

        override suspend fun getProducts(
            query: String?, category: String?, minPrice: Long?, maxPrice: Long?,
            inStock: Boolean?, page: Int, size: Int, sort: String?
        ): Result<List<ProductDto>> = Result.success(emptyList())

        override suspend fun getFeaturedServices(): Result<List<ServiceOfferingItemDto>> =
            Result.success(emptyList())

        override suspend fun getProductDetail(productId: String): Result<ProductDto> =
            Result.failure(NotImplementedError())

        override suspend fun createOrder(items: List<OrderLineRequest>, shippingAddress: String): Result<OrderResponse> =
            createOrderWithAddress(items, shippingAddress)

        override suspend fun createOrderWithAddress(
            items: List<OrderLineRequest>,
            shippingAddress: String?,
            shippingAddressId: String?,
            installOfferingId: String?,
            serviceAddressId: String?,
            preferredInstallStart: String?,
            installProviderId: String?,
            installConsentAccepted: Boolean?,
            installConsentVersion: String?,
            idempotencyKey: String?,
            paymentMethod: String
        ): Result<OrderResponse> {
            createOrderCalls++
            return Result.success(
                OrderResponse(
                    id = "ord-ds-1",
                    shippingAddress = shippingAddress ?: "",
                    totalAmount = 250000L,
                    status = if (paymentMethod == "COD") "CONFIRMED" else "AWAITING_PAYMENT",
                    paymentStatus = "UNPAID",
                    paymentMethod = paymentMethod
                )
            )
        }

        override suspend fun listOrders(page: Int, size: Int): Result<List<OrderResponse>> =
            Result.success(emptyList())

        override suspend fun getOrder(orderId: String): Result<OrderResponse> =
            Result.failure(NotImplementedError())

        override suspend fun createPaymentAttempt(
            orderId: String,
            returnUrl: String,
            idempotencyKey: String?
        ): Result<PaymentAttemptResponse> {
            paymentAttemptCalls++
            lastPaymentIdempotencyKey = idempotencyKey
            if (failNextPaymentAttempt) {
                return Result.failure(IOException("Network timeout"))
            }
            return createPaymentAttempt(orderId, returnUrl)
        }

        override suspend fun createPaymentAttempt(orderId: String, returnUrl: String): Result<PaymentAttemptResponse> =
            Result.success(
                PaymentAttemptResponse(
                    id = "pay-ds-1",
                    orderId = orderId,
                    amount = 250000L,
                    status = "PENDING",
                    paymentUrl = "https://sandbox.vnpayment.vn/test"
                )
            )

        override suspend fun createOrderReturn(
            orderId: String, lineId: String, returnType: String, quantity: Int, reason: String
        ): Result<OrderReturnResponse> = Result.failure(NotImplementedError())
    }
}
