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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CommerceCheckoutViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var cartManager: CartManager
    private lateinit var fakeRepository: FakeCommerceRepository
    private lateinit var viewModel: CommerceCheckoutViewModel

    private val sampleProduct = ProductDto(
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

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        cartManager = CartManager()
        fakeRepository = FakeCommerceRepository()
        viewModel = CommerceCheckoutViewModel(cartManager, fakeRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun checkoutWithEmptyCartShowsError() = runTest {
        viewModel.checkout("123 Tran Hung Dao, Q1")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is CheckoutUiState.Error)
        assertEquals("Giỏ hàng đang trống", (viewModel.uiState.value as CheckoutUiState.Error).message)
    }

    @Test
    fun checkoutWithBlankAddressShowsError() = runTest {
        cartManager.addProduct(sampleProduct, 1)
        viewModel.checkout("   ")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is CheckoutUiState.Error)
        assertEquals("Vui lòng nhập địa chỉ nhận hàng", (viewModel.uiState.value as CheckoutUiState.Error).message)
    }

    @Test
    fun checkoutSuccessfulTriggersLaunchingPayment() = runTest {
        cartManager.addProduct(sampleProduct, 2)
        viewModel.checkout("Số 1 Đại Cồ Việt, Hai Bà Trưng, Hà Nội")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is CheckoutUiState.LaunchingPayment)
        val launching = state as CheckoutUiState.LaunchingPayment
        assertEquals("ord-123", launching.orderId)
        assertTrue(launching.paymentUrl.contains("vnpayment.vn"))
    }

    @Test
    fun handlePaymentSuccessClearsCart() = runTest {
        cartManager.addProduct(sampleProduct, 2)
        assertEquals(1, cartManager.items.value.size)

        viewModel.handlePaymentResult(isSuccess = true, orderId = "ord-123")

        assertTrue(cartManager.items.value.isEmpty())
        assertTrue(viewModel.uiState.value is CheckoutUiState.PaymentSuccess)
    }

    @Test
    fun handlePaymentFailureKeepsCartAndEmitsPaymentFailed() = runTest {
        cartManager.addProduct(sampleProduct, 2)
        assertEquals(1, cartManager.items.value.size)

        viewModel.handlePaymentResult(isSuccess = false, orderId = "ord-123", responseCode = "24")

        assertEquals(1, cartManager.items.value.size)
        val state = viewModel.uiState.value as CheckoutUiState.PaymentFailed
        assertEquals("ord-123", state.orderId)
        assertEquals("24", state.responseCode)
    }

    @Test
    fun payExistingOrderLaunchesPaymentWithoutCreatingNewOrder() = runTest {
        viewModel.payExistingOrder("ord-existing-99")
        advanceUntilIdle()
        val state = viewModel.uiState.value as CheckoutUiState.LaunchingPayment
        assertEquals("ord-existing-99", state.orderId)
        assertTrue(state.paymentUrl.contains("vnpayment"))
    }

    @Test
    fun checkoutSendsPerDeviceUnknownAckAndReusesIdempotencyKeyAcrossFailureRetries() = runTest {
        cartManager.addProduct(sampleProduct, 1, targetDeviceId = "dev-1", compatibilityStatus = "UNKNOWN")
        cartManager.addProduct(sampleProduct, 1, targetDeviceId = "dev-2", compatibilityStatus = "UNKNOWN")
        val items = cartManager.items.value
        val ackMap = mapOf(
            items[0].selectionKey to true,
            items[1].selectionKey to false
        )

        fakeRepository.failNextOrderCreate = true
        viewModel.checkout(
            shippingAddress = "10 Lê Lợi",
            acknowledgeUnknownCompatibility = false,
            acknowledgeUnknownCompatibilityMap = ackMap
        )
        advanceUntilIdle()
        val firstKey = fakeRepository.lastOrderIdempotencyKey

        fakeRepository.failNextOrderCreate = false
        viewModel.checkout(
            shippingAddress = "10 Lê Lợi",
            acknowledgeUnknownCompatibility = false,
            acknowledgeUnknownCompatibilityMap = ackMap
        )
        advanceUntilIdle()

        assertEquals(firstKey, fakeRepository.lastOrderIdempotencyKey)
        assertEquals(true, fakeRepository.lastOrderLines?.get(0)?.acknowledgeUnknownCompatibility)
        assertEquals(false, fakeRepository.lastOrderLines?.get(1)?.acknowledgeUnknownCompatibility)
    }

    @Test
    fun retryAfterChangingFreeTextShippingAddressGeneratesNewIdempotencyKey() = runTest {
        cartManager.addProduct(sampleProduct, quantity = 1)
        fakeRepository.failNextOrderCreate = true

        viewModel.checkout(shippingAddress = "10 Lê Lợi, Q1")
        advanceUntilIdle()
        val firstKey = fakeRepository.lastOrderIdempotencyKey

        viewModel.checkout(shippingAddress = "99 Hai Bà Trưng, Q3")
        advanceUntilIdle()
        val secondKey = fakeRepository.lastOrderIdempotencyKey

        assertNotNull(firstKey)
        assertNotNull(secondKey)
        assertNotEquals(firstKey, secondKey)
    }

    @Test
    fun payExistingOrderGuardsAgainstDuplicateConcurrentSubmissions() = runTest {
        viewModel.payExistingOrder("ord-unpaid-1")
        viewModel.payExistingOrder("ord-unpaid-1")
        advanceUntilIdle()

        assertEquals(1, fakeRepository.paymentAttemptCount)
        assertTrue(viewModel.uiState.value is CheckoutUiState.LaunchingPayment)
    }

    private class FakeCommerceRepository : CommerceRepository {
        var failNextOrderCreate: Boolean = false
        var lastOrderIdempotencyKey: String? = null
        var lastOrderLines: List<OrderLineRequest>? = null
        var paymentAttemptCount: Int = 0
        override suspend fun getProducts(
            query: String?, category: String?, minPrice: Long?, maxPrice: Long?,
            inStock: Boolean?, page: Int, size: Int, sort: String?
        ): Result<List<ProductDto>> = Result.success(emptyList())

        override suspend fun getFeaturedServices(): Result<List<ServiceOfferingItemDto>> =
            Result.success(emptyList())

        override suspend fun getProductDetail(productId: String): Result<ProductDto> =
            Result.failure(NotImplementedError())

        override suspend fun createOrder(
            items: List<OrderLineRequest>,
            shippingAddress: String
        ): Result<OrderResponse> {
            return Result.success(
                OrderResponse(
                    id = "ord-123",
                    shippingAddress = shippingAddress,
                    totalAmount = 370000L,
                    status = "PENDING_PAYMENT",
                    paymentStatus = "UNPAID"
                )
            )
        }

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
            lastOrderLines = items
            lastOrderIdempotencyKey = idempotencyKey
            if (failNextOrderCreate) {
                return Result.failure(IllegalStateException("Network timeout"))
            }
            return createOrder(items, shippingAddress ?: "")
        }

        override suspend fun listOrders(page: Int, size: Int): Result<List<OrderResponse>> =
            Result.success(emptyList())

        override suspend fun getOrder(orderId: String): Result<OrderResponse> =
            Result.failure(NotImplementedError())

        override suspend fun createPaymentAttempt(
            orderId: String,
            returnUrl: String
        ): Result<PaymentAttemptResponse> {
            paymentAttemptCount += 1
            return Result.success(
                PaymentAttemptResponse(
                    id = "pay-01",
                    orderId = orderId,
                    amount = 370000L,
                    status = "INITIATED",
                    paymentUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?token=test"
                )
            )
        }

        override suspend fun createOrderReturn(
            orderId: String,
            lineId: String,
            returnType: String,
            quantity: Int,
            reason: String
        ): Result<OrderReturnResponse> = Result.failure(NotImplementedError())
    }
}
