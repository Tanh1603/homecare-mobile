package com.tanh.homecare_mobile.feature.customer.commerce

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CommerceCodCheckoutTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var cartManager: CartManager
    private lateinit var fakeRepo: CodFakeCommerceRepository
    private lateinit var viewModel: CommerceCheckoutViewModel

    private val sampleProduct = ProductDto(
        id = "prd-cod-1",
        merchantId = "mch-01",
        merchantName = "HomeCare Shop",
        name = "Bộ ốc vít đa năng",
        category = "OTHER",
        price = PriceDto("900000", "VND"),
        availableQty = 5,
        inStock = true,
        warrantyMonths = 6
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        cartManager = CartManager()
        fakeRepo = CodFakeCommerceRepository()
        viewModel = CommerceCheckoutViewModel(cartManager, fakeRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun codCheckoutEmitsCodOrderConfirmedAndSkipsVnpayAttempt() = runTest {
        fakeRepo.codEnabled = true
        viewModel.loadCapabilities()
        advanceUntilIdle()
        assertTrue(viewModel.codEnabled.value)

        cartManager.addProduct(sampleProduct, 1)
        viewModel.checkout(shippingAddress = "123 Le Loi, Q1", paymentMethod = "COD")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Expected CodOrderConfirmed, got $state", state is CheckoutUiState.CodOrderConfirmed)
        assertFalse(state is CheckoutUiState.PaymentSuccess)
        assertEquals(0, fakeRepo.paymentAttemptCount)
        assertEquals("COD", fakeRepo.lastPaymentMethod)
        assertTrue(cartManager.items.value.isEmpty())
    }

    @Test
    fun codCheckoutRejectedWhenInstallOfferingSelected() = runTest {
        fakeRepo.codEnabled = true
        viewModel.loadCapabilities()
        advanceUntilIdle()

        cartManager.addProduct(sampleProduct, 1)
        viewModel.checkout(
            shippingAddress = "123 Le Loi, Q1",
            installOfferingId = "off-1",
            serviceAddressId = "addr-1",
            paymentMethod = "COD"
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is CheckoutUiState.Error)
        assertEquals(0, fakeRepo.createOrderCount)
    }

    @Test
    fun switchingPaymentMethodGeneratesFreshIdempotencyKey() = runTest {
        fakeRepo.codEnabled = true
        fakeRepo.failNextOrderCreate = true
        viewModel.loadCapabilities()
        advanceUntilIdle()

        cartManager.addProduct(sampleProduct, 1)
        viewModel.checkout(shippingAddress = "123 Le Loi", paymentMethod = "VNPAY")
        advanceUntilIdle()
        val vnpayKey = fakeRepo.lastIdempotencyKey

        viewModel.checkout(shippingAddress = "123 Le Loi", paymentMethod = "COD")
        advanceUntilIdle()
        val codKey = fakeRepo.lastIdempotencyKey

        assertNotEquals(vnpayKey, codKey)
    }

    @Test
    fun codOrderFlagsHideVnpayAndGateCancellationOnDispatch() {
        val preDispatchCod = OrderResponse(
            id = "ord-cod-1",
            shippingAddress = "123 Le Loi",
            totalAmount = 900000L,
            status = "CONFIRMED",
            paymentStatus = "UNPAID",
            paymentMethod = "COD",
            dispatchedAt = null
        )
        assertTrue(preDispatchCod.isCod)
        assertFalse(preDispatchCod.isPendingPayment)
        assertFalse(preDispatchCod.isPaid)
        assertTrue(preDispatchCod.isCancellableUnpaid)

        val dispatchedCod = preDispatchCod.copy(dispatchedAt = "2026-12-14T10:00:00Z")
        assertFalse(dispatchedCod.isCancellableUnpaid)
        assertFalse(dispatchedCod.isPendingPayment)

        val deliveredCod = dispatchedCod.copy(status = "DELIVERED", paymentStatus = "PAID")
        assertTrue(deliveredCod.isPaid)
        assertFalse(deliveredCod.isPendingPayment)
        assertFalse(deliveredCod.isCancellableUnpaid)
    }

    @Test
    fun lostResponseAndProcessRestartReusesPersistedOrderIdempotencyKey() = runTest {
        val durableStore = InMemoryPendingCheckoutStore()
        fakeRepo.codEnabled = true
        fakeRepo.failNextOrderCreate = true

        // Process 1: checkout fails due to lost network response
        val vm1 = CommerceCheckoutViewModel(cartManager, fakeRepo, durableStore)
        vm1.loadCapabilities()
        advanceUntilIdle()
        cartManager.addProduct(sampleProduct, 1)
        vm1.checkout(shippingAddress = "123 Le Loi", paymentMethod = "COD")
        advanceUntilIdle()
        val firstKey = fakeRepo.lastIdempotencyKey

        // Process 2 (simulated process restart: brand new ViewModel instance with same durable store)
        fakeRepo.failNextOrderCreate = false
        val vm2 = CommerceCheckoutViewModel(cartManager, fakeRepo, durableStore)
        vm2.loadCapabilities()
        advanceUntilIdle()
        vm2.checkout(shippingAddress = "123 Le Loi", paymentMethod = "COD")
        advanceUntilIdle()
        val retryKey = fakeRepo.lastIdempotencyKey

        assertEquals(firstKey, retryKey)
        assertTrue(vm2.uiState.value is CheckoutUiState.CodOrderConfirmed)
    }

    @Test
    fun paymentAttemptRetryReusesKeyUntilClearedForNewUserAttempt() = runTest {
        val durableStore = InMemoryPendingCheckoutStore()
        val vm = CommerceCheckoutViewModel(cartManager, fakeRepo, durableStore)

        // Lost response on first payment-attempt init -> retry must reuse same key
        fakeRepo.failNextPaymentAttempt = true
        vm.payExistingOrder("ord-vnp-1")
        advanceUntilIdle()
        val firstKey = fakeRepo.lastPaymentIdempotencyKey

        fakeRepo.failNextPaymentAttempt = false
        vm.payExistingOrder("ord-vnp-1")
        advanceUntilIdle()
        val retryKey = fakeRepo.lastPaymentIdempotencyKey
        assertEquals(firstKey, retryKey)

        // User cancels / fails payment in WebView -> clears key; next intentional payment gets new key
        vm.handlePaymentResult(isSuccess = false, orderId = "ord-vnp-1", responseCode = "24")
        advanceUntilIdle()
        vm.resetState()

        vm.payExistingOrder("ord-vnp-1")
        advanceUntilIdle()
        val freshKey = fakeRepo.lastPaymentIdempotencyKey
        assertNotEquals(firstKey, freshKey)
    }

    private class CodFakeCommerceRepository : CommerceRepository {
        var codEnabled = false
        var failNextOrderCreate = false
        var failNextPaymentAttempt = false
        var createOrderCount = 0
        var paymentAttemptCount = 0
        var lastPaymentMethod: String? = null
        var lastIdempotencyKey: String? = null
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
            createOrderCount++
            lastPaymentMethod = paymentMethod
            lastIdempotencyKey = idempotencyKey
            if (failNextOrderCreate) {
                return Result.failure(IllegalStateException("Temporary failure"))
            }
            return Result.success(
                OrderResponse(
                    id = "ord-cod-99",
                    shippingAddress = shippingAddress ?: "",
                    totalAmount = 900000L,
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
            lastPaymentIdempotencyKey = idempotencyKey
            if (failNextPaymentAttempt) {
                return Result.failure(IllegalStateException("Payment attempt timeout"))
            }
            return createPaymentAttempt(orderId, returnUrl)
        }

        override suspend fun createPaymentAttempt(orderId: String, returnUrl: String): Result<PaymentAttemptResponse> {
            paymentAttemptCount++
            return Result.success(
                PaymentAttemptResponse(
                    id = "pay-1",
                    orderId = orderId,
                    amount = 900000L,
                    status = "PENDING",
                    paymentUrl = "https://sandbox.vnpayment.vn/test"
                )
            )
        }

        override suspend fun createOrderReturn(
            orderId: String, lineId: String, returnType: String, quantity: Int, reason: String
        ): Result<OrderReturnResponse> = Result.failure(NotImplementedError())
    }
}
