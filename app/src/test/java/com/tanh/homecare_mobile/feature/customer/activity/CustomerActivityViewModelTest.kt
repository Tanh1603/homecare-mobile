package com.tanh.homecare_mobile.feature.customer.activity

import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineRequest
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import com.tanh.homecare_mobile.feature.customer.commerce.PaymentAttemptResponse
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingPartsUsageDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto
import com.tanh.homecare_mobile.feature.customer.service_booking.QuotationDto
import com.tanh.homecare_mobile.feature.customer.service_booking.QuotationItemDto
import com.tanh.homecare_mobile.feature.customer.service_booking.RescheduleBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.SubmitWarrantyClaimRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.WarrantyClaimDto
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerActivityViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeCommerceRepo: FakeCommerceRepo
    private lateinit var fakeBookingRepo: FakeBookingRepo
    private lateinit var viewModel: CustomerActivityViewModel

    private val sampleOrder = OrderResponse(
        id = "ord-01",
        shippingAddress = "123 Tran Hung Dao, Q1",
        totalAmount = 550000L,
        status = "CONFIRMED",
        paymentStatus = "PAID"
    )

    private val sampleBooking = BookingDto(
        id = "bk-01",
        serviceId = "srv-01",
        serviceName = "Vệ sinh máy lạnh Daikin",
        address = "123 Tran Hung Dao, Q1",
        status = "ASSIGNED",
        quotedPrice = 250000L
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeCommerceRepo = FakeCommerceRepo(listOf(sampleOrder))
        fakeBookingRepo = FakeBookingRepo(mutableListOf(sampleBooking))
        viewModel = CustomerActivityViewModel(fakeCommerceRepo, fakeBookingRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun surveyAloneDoesNotMoveJourneyIntoHistory() {
        assertFalse(isHistoricalJourney("DIAGNOSTIC_BOOKED", null))
        assertFalse(isHistoricalJourney("QUOTATION_SENT", null))
        assertFalse(isHistoricalJourney("BOOKED", "COMPLETED_PENDING_ACCEPTANCE"))
        assertEquals(true, isHistoricalJourney("BOOKED", "ACCEPTED"))
        assertEquals(true, isHistoricalJourney("CANCELLED", null))
    }

    @Test
    fun loadsOrdersAndBookingsConcurrently() = runTest {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.orders.size)
        assertEquals("ord-01", state.orders[0].id)
        assertEquals(1, state.bookings.size)
        assertEquals("bk-01", state.bookings[0].id)
    }

    @Test
    fun loadBookingDetailPopulatesSelectedBooking() = runTest {
        advanceUntilIdle()

        viewModel.loadBookingDetail("bk-01")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.selectedBooking)
        assertEquals("Vệ sinh máy lạnh Daikin", state.selectedBooking?.serviceName)
        assertEquals("ASSIGNED", state.selectedBooking?.status)
    }

    @Test
    fun loadsRevisedQuotationsAcceptsRejectsAndRequestsReschedule() = runTest {
        advanceUntilIdle()

        viewModel.loadBookingDetail("bk-01")
        advanceUntilIdle()

        val loaded = viewModel.uiState.value
        assertEquals(1, loaded.revisedQuotations.size)
        assertEquals("SENT", loaded.revisedQuotations.first().status)

        viewModel.acceptRevisedQuotation("bk-01", "rq-1", 1)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSubmittingRevisedQuote)
        assertEquals("ACCEPTED", viewModel.uiState.value.revisedQuotations.first().status)
        assertEquals(400000L, viewModel.uiState.value.selectedBooking?.quotedPrice)

        fakeBookingRepo.seedSecondRevisedQuotation()
        viewModel.loadBookingDetail("bk-01")
        advanceUntilIdle()

        viewModel.rejectRevisedQuotation("bk-01", "rq-2", "Chi phí cao hơn thỏa thuận")
        advanceUntilIdle()

        assertEquals("REJECTED", viewModel.uiState.value.revisedQuotations.first { it.id == "rq-2" }.status)
        assertEquals("Chi phí cao hơn thỏa thuận", fakeBookingRepo.lastRejectReason)

        viewModel.requestReschedule(
            bookingId = "bk-01",
            preferredStart = "2026-12-10T02:00:00Z",
            preferredEnd = "2026-12-10T04:00:00Z",
            reason = "Khách đổi giờ"
        )
        advanceUntilIdle()

        assertEquals("2026-12-10T02:00:00Z", viewModel.uiState.value.selectedBooking?.pendingRescheduleStart)
        assertEquals("CUSTOMER", viewModel.uiState.value.selectedBooking?.pendingRescheduleBy)
    }

    @Test
    fun loadsActualPartsUsageForPendingAcceptanceAndAcceptedAndSurfacesWarrantyClaims() = runTest {
        val pendingBooking = sampleBooking.copy(id = "bk-pending", status = "COMPLETED_PENDING_ACCEPTANCE")
        val acceptedBooking = sampleBooking.copy(id = "bk-accepted", status = "ACCEPTED")
        fakeBookingRepo.bookings.addAll(listOf(pendingBooking, acceptedBooking))
        fakeBookingRepo.partsByBooking["bk-pending"] = listOf(
            BookingPartsUsageDto(
                id = "part-1",
                bookingId = "bk-pending",
                partName = "Tụ đề 35uF",
                quantity = 1,
                partSource = "PROVIDER_INVENTORY",
                partsWarrantyStatus = "AVAILABLE",
                warrantyIssuer = "PROVIDER"
            )
        )
        fakeBookingRepo.partsByBooking["bk-accepted"] = listOf(
            BookingPartsUsageDto(
                id = "part-2",
                bookingId = "bk-accepted",
                partName = "Cảm biến nhiệt",
                quantity = 1,
                partSource = "EXTERNAL_SUPPLIER",
                partsWarrantyStatus = "NONE"
            )
        )
        fakeBookingRepo.claimsByBooking["bk-accepted"] = mutableListOf(
            WarrantyClaimDto(
                id = "wc-1",
                bookingId = "bk-accepted",
                warrantyCategory = "WORKMANSHIP",
                warrantyIssuer = "PROVIDER",
                claimStatus = "SUBMITTED",
                issueDescription = "Máy vẫn rò nước"
            )
        )

        viewModel.loadBookingDetail("bk-pending")
        advanceUntilIdle()
        assertEquals(listOf("Tụ đề 35uF"), viewModel.uiState.value.partsUsage.map { it.partName })
        assertTrue(viewModel.uiState.value.warrantyClaims.isEmpty())
        assertNull(viewModel.uiState.value.partsUsageError)

        viewModel.loadBookingDetail("bk-accepted")
        advanceUntilIdle()
        assertEquals(listOf("Cảm biến nhiệt"), viewModel.uiState.value.partsUsage.map { it.partName })
        assertEquals(listOf("SUBMITTED"), viewModel.uiState.value.warrantyClaims.map { it.claimStatus })
    }

    @Test
    fun submitWarrantyClaimRefreshesClaimsAndRecordsErrorWhenRepositoryFails() = runTest {
        val acceptedBooking = sampleBooking.copy(id = "bk-accepted-claim", status = "ACCEPTED")
        fakeBookingRepo.bookings.add(acceptedBooking)

        var submittedCalled = false
        viewModel.submitWarrantyClaim(
            bookingId = "bk-accepted-claim",
            warrantyCategory = "WORKMANSHIP",
            issueDescription = "Kêu to sau sửa"
        ) { submittedCalled = true }
        advanceUntilIdle()

        assertTrue(submittedCalled)
        assertEquals(1, viewModel.uiState.value.warrantyClaims.size)

        fakeBookingRepo.failNextWarrantyClaim = true
        viewModel.submitWarrantyClaim(
            bookingId = "bk-accepted-claim",
            warrantyCategory = "WORKMANSHIP",
            issueDescription = "Lần 2"
        )
        advanceUntilIdle()
        assertEquals("Đã tồn tại yêu cầu bảo hành", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun loadOrderDetailUpdatesSelectedOrderAndList() = runTest {
        advanceUntilIdle()

        val updatedOrder = sampleOrder.copy(
            status = "AWAITING_PAYMENT",
            paymentStatus = "UNPAID",
            shippingAddress = "456 Lê Lợi, Q1, TP.HCM"
        )
        fakeCommerceRepo.detailedOrders["ord-01"] = updatedOrder

        viewModel.loadOrderDetail("ord-01")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoadingOrderDetail)
        assertEquals(updatedOrder, state.selectedOrder)
        assertEquals("AWAITING_PAYMENT", state.orders.first { it.id == "ord-01" }.status)
        assertEquals(1, fakeCommerceRepo.getOrderCalls)

        viewModel.clearSelectedOrder()
        assertNull(viewModel.uiState.value.selectedOrder)
    }

    @Test
    fun refreshIfStaleReloadsImmediatelyWhenMinAgeIsZero() = runTest {
        advanceUntilIdle()
        val initialCalls = fakeCommerceRepo.listOrdersCalls

        viewModel.refreshIfStale(minAgeMillis = 0L)
        advanceUntilIdle()

        assertEquals(initialCalls + 1, fakeCommerceRepo.listOrdersCalls)
    }

    private class FakeCommerceRepo(val orders: List<OrderResponse>) : CommerceRepository {
        val detailedOrders = mutableMapOf<String, OrderResponse>()
        var listOrdersCalls = 0
        var getOrderCalls = 0

        override suspend fun getProducts(query: String?, category: String?, minPrice: Long?, maxPrice: Long?, inStock: Boolean?, page: Int, size: Int, sort: String?): Result<List<ProductDto>> = Result.success(emptyList())
        override suspend fun getFeaturedServices(): Result<List<ServiceOfferingItemDto>> = Result.success(emptyList())
        override suspend fun getProductDetail(productId: String): Result<ProductDto> = Result.failure(NotImplementedError())
        override suspend fun createOrder(items: List<OrderLineRequest>, shippingAddress: String): Result<OrderResponse> = Result.failure(NotImplementedError())
        override suspend fun listOrders(page: Int, size: Int): Result<List<OrderResponse>> {
            listOrdersCalls++
            return Result.success(orders)
        }
        override suspend fun getOrder(orderId: String): Result<OrderResponse> {
            getOrderCalls++
            val resolved = detailedOrders[orderId] ?: orders.firstOrNull { it.id == orderId }
            return if (resolved != null) Result.success(resolved) else Result.failure(NoSuchElementException(orderId))
        }
        override suspend fun createPaymentAttempt(orderId: String, returnUrl: String): Result<PaymentAttemptResponse> = Result.failure(NotImplementedError())
        override suspend fun createOrderReturn(orderId: String, lineId: String, returnType: String, quantity: Int, reason: String): Result<OrderReturnResponse> = Result.failure(NotImplementedError())
    }

    private class FakeBookingRepo(val bookings: MutableList<BookingDto>) : BookingRepository {
        private val revised = mutableListOf(
            QuotationDto(
                id = "rq-1",
                bookingId = "bk-01",
                quoteKind = "REVISED",
                providerId = "prv-1",
                version = 1,
                items = listOf(QuotationItemDto("it-1", 1, "MATERIAL", "Tụ điện", 1, 150000L, 150000L)),
                itemsTotal = 150000L,
                totalDueAfterCredit = 150000L,
                revisionReason = "Thay tụ quạt",
                status = "SENT"
            )
        )
        var lastRejectReason: String? = null
        val partsByBooking = mutableMapOf<String, List<BookingPartsUsageDto>>()
        val claimsByBooking = mutableMapOf<String, MutableList<WarrantyClaimDto>>()
        var failNextWarrantyClaim: Boolean = false

        fun seedSecondRevisedQuotation() {
            revised.add(
                QuotationDto(
                    id = "rq-2",
                    bookingId = "bk-01",
                    quoteKind = "REVISED",
                    providerId = "prv-1",
                    version = 2,
                    items = listOf(QuotationItemDto("it-2", 1, "LABOR", "Nạp thêm gas", 1, 200000L, 200000L)),
                    itemsTotal = 200000L,
                    totalDueAfterCredit = 200000L,
                    revisionReason = "Bổ sung gas",
                    status = "SENT"
                )
            )
        }

        override suspend fun listServices(category: String?): Result<List<ServiceOfferingDto>> = Result.success(emptyList())
        override suspend fun getProvider(providerId: String): Result<ProviderDto> = Result.failure(NotImplementedError())
        override suspend fun createBooking(request: CreateBookingRequest): Result<BookingDto> = Result.failure(NotImplementedError())
        override suspend fun listBookings(status: String?): Result<List<BookingDto>> = Result.success(bookings.toList())
        override suspend fun getBooking(bookingId: String): Result<BookingDto> {
            val found = bookings.find { it.id == bookingId }
            return if (found != null) Result.success(found) else Result.failure(Exception("Not found"))
        }

        override suspend fun listRevisedQuotations(bookingId: String): Result<List<QuotationDto>> =
            Result.success(revised.toList())

        override suspend fun acceptRevisedQuotation(bookingId: String, quoteId: String, version: Int): Result<QuotationDto> {
            val idx = revised.indexOfFirst { it.id == quoteId }
            val updated = revised[idx].copy(status = "ACCEPTED")
            revised[idx] = updated
            val bIdx = bookings.indexOfFirst { it.id == bookingId }
            bookings[bIdx] = bookings[bIdx].copy(quotedPrice = bookings[bIdx].quotedPrice + updated.totalDueAfterCredit)
            return Result.success(updated)
        }

        override suspend fun rejectRevisedQuotation(bookingId: String, quoteId: String, reason: String): Result<QuotationDto> {
            lastRejectReason = reason
            val idx = revised.indexOfFirst { it.id == quoteId }
            val updated = revised[idx].copy(status = "REJECTED", rejectionReason = reason)
            revised[idx] = updated
            return Result.success(updated)
        }

        override suspend fun requestReschedule(bookingId: String, request: RescheduleBookingRequest): Result<BookingDto> {
            val bIdx = bookings.indexOfFirst { it.id == bookingId }
            val updated = bookings[bIdx].copy(
                pendingRescheduleStart = request.preferredStart,
                pendingRescheduleEnd = request.preferredEnd,
                pendingRescheduleBy = "CUSTOMER",
                pendingRescheduleReason = request.reason
            )
            bookings[bIdx] = updated
            return Result.success(updated)
        }

        override suspend fun listPartsUsage(bookingId: String): Result<List<BookingPartsUsageDto>> =
            Result.success(partsByBooking[bookingId].orEmpty())

        override suspend fun listWarrantyClaims(bookingId: String): Result<List<WarrantyClaimDto>> =
            Result.success(claimsByBooking[bookingId]?.toList().orEmpty())

        override suspend fun submitWarrantyClaim(request: SubmitWarrantyClaimRequest): Result<WarrantyClaimDto> {
            if (failNextWarrantyClaim) {
                failNextWarrantyClaim = false
                return Result.failure(IllegalStateException("Đã tồn tại yêu cầu bảo hành"))
            }
            val created = WarrantyClaimDto(
                id = "wc-${(claimsByBooking[request.bookingId]?.size ?: 0) + 1}",
                bookingId = request.bookingId,
                warrantyCategory = request.warrantyCategory,
                warrantyIssuer = request.warrantyIssuer,
                claimStatus = "SUBMITTED",
                issueDescription = request.issueDescription
            )
            val list = claimsByBooking.getOrPut(request.bookingId ?: "") { mutableListOf() }
            list.add(created)
            return Result.success(created)
        }
    }
}
