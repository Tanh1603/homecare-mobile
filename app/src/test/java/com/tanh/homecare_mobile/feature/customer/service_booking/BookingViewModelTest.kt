package com.tanh.homecare_mobile.feature.customer.service_booking

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepo: FakeBookingRepository
    private lateinit var viewModel: BookingViewModel

    private val sampleService = ServiceOfferingDto(
        id = "srv-01",
        providerId = "prv-10",
        providerName = "Điện máy Xanh Services",
        name = "Vệ sinh & Nạp gas điều hòa",
        category = "AIR_CONDITIONER",
        basePrice = 250000L
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = FakeBookingRepository(listOf(sampleService))
        viewModel = BookingViewModel(fakeRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsCatalogServicesOnLaunch() = runTest {
        advanceUntilIdle()

        val state = viewModel.catalogState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.services.size)
        assertEquals("Vệ sinh & Nạp gas điều hòa", state.services[0].name)
        assertEquals(listOf("SOLAR_PANEL_CARE"), state.categories.map { it.code })
    }

    @Test
    fun exposesCategoriesErrorAndSupportsReload() = runTest {
        fakeRepo.categoriesResult = Result.failure(IllegalStateException("Mất kết nối"))
        val vm = BookingViewModel(fakeRepo)
        advanceUntilIdle()
        assertEquals("Mất kết nối", vm.catalogState.value.categoriesError)

        fakeRepo.categoriesResult = Result.success(
            listOf(
                ServiceCategoryDto(
                    id = "cat-1",
                    code = "AC_CLEANING_MAINTENANCE",
                    name = "Vệ sinh & Bảo dưỡng máy lạnh"
                )
            )
        )
        vm.loadCategories()
        advanceUntilIdle()
        assertEquals(null, vm.catalogState.value.categoriesError)
        assertEquals(listOf("AC_CLEANING_MAINTENANCE"), vm.catalogState.value.categories.map { it.code })
    }

    @Test
    fun warrantyClaimBookingCreatesBookingWithZeroCost() = runTest {
        advanceUntilIdle()

        viewModel.createWarrantyClaimBooking(
            serviceId = "srv-01",
            deviceId = "dev-daikin-01",
            warrantyId = "war-auto-99",
            address = "123 Nguyen Thi Thap, Q7, TP.HCM",
            notes = "Máy lạnh không lạnh, báo lỗi đèn nháy"
        )
        advanceUntilIdle()

        val state = viewModel.createState.value
        assertTrue(state is BookingCreateUiState.Success)
        val booking = (state as BookingCreateUiState.Success).booking
        assertEquals("WARRANTY_CLAIM", booking.bookingType)
        assertEquals("war-auto-99", booking.warrantyId)
        assertEquals(0L, booking.quotedPrice)
        assertTrue(booking.isWarrantyClaim)
        assertEquals("0 ₫ (Bảo hành chính hãng)", booking.formattedPrice)
    }

    @Test
    fun preferredProviderBookingAttachesPreferredProviderId() = runTest {
        advanceUntilIdle()

        viewModel.createPreferredProviderBooking(
            serviceId = "srv-01",
            providerId = "prv-familiar-88",
            deviceId = "dev-01",
            address = "456 Le Van Luong, Q7, TP.HCM",
            notes = "Yêu cầu thợ quen từng lắp máy"
        )
        advanceUntilIdle()

        val state = viewModel.createState.value
        assertTrue(state is BookingCreateUiState.Success)
        val booking = (state as BookingCreateUiState.Success).booking
        assertEquals("STANDARD", booking.bookingType)
        assertEquals("prv-familiar-88", booking.providerId)
        assertEquals(250000L, booking.quotedPrice)
    }

    @Test
    fun standardMarketplaceBookingCreatesStandardBooking() = runTest {
        advanceUntilIdle()

        viewModel.createStandardMarketplaceBooking(
            serviceId = "srv-01",
            address = "789 Tran Xuan Soan, Q7",
            notes = "Cần thợ đến sáng thứ 7"
        )
        advanceUntilIdle()

        val state = viewModel.createState.value
        assertTrue(state is BookingCreateUiState.Success)
        val booking = (state as BookingCreateUiState.Success).booking
        assertEquals("STANDARD", booking.bookingType)
        assertEquals(250000L, booking.quotedPrice)
    }

    @Test
    fun bookingForwardsBothEndsOfSelectedWindow() = runTest {
        val start = "2026-12-01T01:00:00Z"
        val end = "2026-12-01T05:00:00Z"
        viewModel.createStandardMarketplaceBooking(
            serviceId = "srv-01",
            address = "789 Tran Xuan Soan, Q7",
            scheduledAt = start,
            scheduledEnd = end
        )
        advanceUntilIdle()
        assertEquals(start, fakeRepo.lastCreateRequest?.preferredStart)
        assertEquals(end, fakeRepo.lastCreateRequest?.preferredEnd)
    }

    @Test
    fun bookingWindowsUseVietnamTimeAcrossMidnight() {
        val now = 1796056200000L // 2026-11-30 23:30 in Vietnam
        assertEquals("2026-11-30T18:30:00Z", BookingTimeSlot.NEXT_TWO_HOURS.window(now).end)
        assertEquals("2026-12-01T01:00:00Z", BookingTimeSlot.TOMORROW_MORNING.window(now).start)
        assertEquals("2026-12-01T05:00:00Z", BookingTimeSlot.TOMORROW_MORNING.window(now).end)
        assertEquals("2026-12-01T06:00:00Z", BookingTimeSlot.TOMORROW_AFTERNOON.window(now).start)
        assertEquals("2026-12-01T10:00:00Z", BookingTimeSlot.TOMORROW_AFTERNOON.window(now).end)
    }

    @Test
    fun quoteRequiredServiceDoesNotDisplayBasePriceAsFixed() {
        assertEquals("250.000 ₫", sampleService.formattedPrice)
        assertEquals("Cần báo giá", sampleService.copy(priceType = "QUOTE_REQUIRED").formattedPrice)
        assertEquals("Chưa có giá", sampleService.copy(basePrice = null).formattedPrice)
    }

    @Test
    fun quoteRequiredOfferingSendsDirectedRequestAndKeepsKeyOnRetry() = runTest {
        val service = sampleService.copy(
            priceType = "QUOTE_REQUIRED",
            inspectionFee = 150000,
            inspectionFeePolicy = "CREDIT_FULL"
        )
        val window = BookingTimeWindow("2026-12-01T01:00:00Z", "2026-12-01T05:00:00Z")
        repeat(2) {
            viewModel.submitServiceOrder(service, null, null, null, "123 Q7", "Máy không mát", "address-1", window)
            advanceUntilIdle()
        }
        val request = fakeRepo.quoteRequests.first().first
        assertEquals(service.id, request.serviceOfferingId)
        assertEquals(service.providerId, request.preferredProviderId)
        assertEquals("QUOTE_REQUIRED", request.priceType)
        assertEquals(150000L, request.inspectionFee)
        assertEquals("CREDIT_FULL", request.inspectionFeePolicy)
        assertTrue(request.requiresOnsiteSurvey)
        assertEquals(window.start, request.preferredStart)
        assertEquals(window.end, request.preferredEnd)
        assertEquals(fakeRepo.quoteRequests.first(), fakeRepo.quoteRequests.last())
        assertEquals(null, fakeRepo.lastCreateRequest)

        fakeRepo.quoteResponse = ServiceRequestDto(
            id = "request-1",
            requestType = "PAID_REPAIR",
            serviceCategory = service.category,
            status = "AWAITING_PROVIDER"
        )
        viewModel.submitServiceOrder(service, null, null, null, "123 Q7", "Máy không mát", "address-1", window)
        advanceUntilIdle()
        assertEquals(BookingCreateUiState.QuoteRequestSent("request-1"), viewModel.createState.value)
        assertEquals(fakeRepo.quoteRequests.first(), fakeRepo.quoteRequests.last())
    }

    @Test
    fun fixedOfferingStillCreatesBooking() = runTest {
        val service = sampleService.copy(priceType = "FIXED")
        val window = BookingTimeWindow("2026-12-01T01:00:00Z", "2026-12-01T05:00:00Z")
        viewModel.submitServiceOrder(service, null, null, null, "123 Q7", null, "address-1", window)
        advanceUntilIdle()
        assertEquals(service.id, fakeRepo.lastCreateRequest?.serviceId)
        assertEquals(window.end, fakeRepo.lastCreateRequest?.preferredEnd)
        assertTrue(fakeRepo.quoteRequests.isEmpty())
    }

    @Test
    fun bookingWithServiceAddressIdForwardsAddressIdWithoutManualString() = runTest {
        advanceUntilIdle()

        viewModel.createStandardMarketplaceBooking(
            serviceId = "srv-01",
            address = "",
            notes = "Dùng sổ địa chỉ",
            serviceAddressId = "addr-saved-1"
        )
        advanceUntilIdle()

        val state = viewModel.createState.value
        assertTrue(state is BookingCreateUiState.Success)
        assertEquals("addr-saved-1", fakeRepo.lastCreateRequest?.serviceAddressId)
    }

    @Test
    fun lostBookingResponseRetryReusesExactPayloadAndIdempotencyKey() = runTest {
        fakeRepo.bookingFailuresRemaining = 1
        val service = sampleService.copy(priceType = "FIXED", estimatedDurationMinutes = 60)
        val window = BookingTimeSlot.TOMORROW_MORNING.appointment(1796056200000L, 60)

        viewModel.submitServiceOrder(service, null, null, "device-1", "Địa chỉ chuẩn", "Ghi chú",
            "address-1", window, listOf("media-1", "media-2"))
        advanceUntilIdle()
        assertTrue(viewModel.createState.value is BookingCreateUiState.Error)

        viewModel.resetCreateState()
        viewModel.submitServiceOrder(service, null, null, "device-1", "Địa chỉ chuẩn", "Ghi chú",
            "address-1", window, listOf("media-1", "media-2"))
        advanceUntilIdle()

        assertEquals(2, fakeRepo.bookingAttempts.size)
        assertEquals(fakeRepo.bookingAttempts.first(), fakeRepo.bookingAttempts.last())
        assertTrue(viewModel.createState.value is BookingCreateUiState.Success)
        assertEquals(1, fakeRepo.bookingsByIdempotencyKey.size)
        assertEquals(
            fakeRepo.bookingsByIdempotencyKey.values.single().id,
            (viewModel.createState.value as BookingCreateUiState.Success).booking.id
        )
    }

    @Test
    fun acceptQuotationForwardsVersionAndIdempotencyKeyAndSelectFallbackProviderUpdatesState() = runTest {
        advanceUntilIdle()

        viewModel.acceptQuotation(
            requestId = "req-01",
            quoteId = "quote-02",
            version = 2,
            repairStart = "2030-12-01T06:00:00Z",
            repairEnd = "2030-12-01T10:00:00Z",
            idempotencyKey = "idem-quote-02-v2"
        )
        viewModel.selectFallbackProvider(
            requestId = "req-01",
            providerId = "prv-fallback-99",
            priceType = "QUOTE_REQUIRED",
            requiresOnsiteSurvey = true,
            inspectionFee = 120000L
        )
        advanceUntilIdle()

        assertEquals(AcceptQuotationRequest(2, "2030-12-01T06:00:00Z", "2030-12-01T10:00:00Z"), fakeRepo.lastAcceptedRequest)
        assertEquals("idem-quote-02-v2", fakeRepo.lastIdempotencyKey)
        assertEquals("ACCEPTED", viewModel.quoteAcceptState.value?.getOrNull()?.status)
        assertEquals("prv-fallback-99", fakeRepo.lastFallbackRequest?.providerId)
        assertEquals("AWAITING_PROVIDER", viewModel.fallbackSelectionState.value?.getOrNull()?.status)
    }

    @Test
    fun loadServiceAvailabilityTracksProvinceWardCancelsStaleRequestAndHandlesErrors() = runTest {
        advanceUntilIdle()
        val svcUuid = "11111111-1111-1111-1111-111111111111"
        val firstGate = CompletableDeferred<Result<ServiceAvailabilityDto>>()
        val secondGate = CompletableDeferred<Result<ServiceAvailabilityDto>>()
        fakeRepo.availabilityByDate["2027-01-03"] = firstGate
        fakeRepo.availabilityByDate["2027-01-04"] = secondGate

        // Start first request for 2027-01-03, province 79 and let it suspend in-flight
        viewModel.loadServiceAvailability(svcUuid, "2027-01-03", provinceCode = "79", wardCode = "26734")
        runCurrent()
        assertTrue(viewModel.serviceAvailabilityState.value is ServiceAvailabilityUiState.Loading)

        // Supersede with 2027-01-04, province 01 while first request is still in-flight
        viewModel.loadServiceAvailability(svcUuid, "2027-01-04", provinceCode = "01", wardCode = " ")
        runCurrent()

        // Complete the newer request, then resolve the cancelled stale request
        secondGate.complete(
            Result.success(
                ServiceAvailabilityDto(
                    serviceId = svcUuid,
                    providerId = "prv-10",
                    date = "2027-01-04",
                    coverageMatched = true,
                    durationMinutes = 60
                )
            )
        )
        firstGate.complete(
            Result.success(
                ServiceAvailabilityDto(
                    serviceId = svcUuid,
                    providerId = "prv-10",
                    date = "2027-01-03",
                    coverageMatched = false,
                    durationMinutes = 60
                )
            )
        )
        advanceUntilIdle()

        val loaded = viewModel.serviceAvailabilityState.value as ServiceAvailabilityUiState.Loaded
        assertEquals("2027-01-04", loaded.availability.date)
        assertEquals("01", loaded.provinceCode)
        assertEquals(null, loaded.wardCode)

        // Failure transitions cleanly to Error
        val errGate = CompletableDeferred<Result<ServiceAvailabilityDto>>()
        errGate.complete(Result.failure(IllegalStateException("Mạng chập chờn")))
        fakeRepo.availabilityByDate["2027-01-05"] = errGate
        viewModel.loadServiceAvailability(svcUuid, "2027-01-05", provinceCode = "79")
        advanceUntilIdle()
        val errState = viewModel.serviceAvailabilityState.value as ServiceAvailabilityUiState.Error
        assertEquals("Mạng chập chờn", errState.message)

        // clearServiceAvailability resets to Idle
        viewModel.clearServiceAvailability()
        assertTrue(viewModel.serviceAvailabilityState.value is ServiceAvailabilityUiState.Idle)
    }

    private class FakeBookingRepository(
        private val services: List<ServiceOfferingDto>
    ) : BookingRepository {
        var lastCreateRequest: CreateBookingRequest? = null
        val bookingAttempts = mutableListOf<Pair<CreateBookingRequest, String?>>()
        var bookingFailuresRemaining = 0
        val bookingsByIdempotencyKey = mutableMapOf<String, BookingDto>()
        val quoteRequests = mutableListOf<Pair<CreateServiceRequestInput, String>>()
        var quoteResponse: ServiceRequestDto? = null
        val availabilityByDate = mutableMapOf<String, CompletableDeferred<Result<ServiceAvailabilityDto>>>()

        override suspend fun getServiceAvailability(
            serviceId: String,
            date: String?,
            startsAt: String?,
            endsAt: String?,
            provinceCode: String?,
            wardCode: String?
        ): Result<ServiceAvailabilityDto> {
            val gate = date?.let { availabilityByDate[it] }
            return gate?.await() ?: Result.failure(UnsupportedOperationException())
        }

        override suspend fun createServiceRequest(
            request: CreateServiceRequestInput,
            idempotencyKey: String
        ): Result<ServiceRequestDto> {
            quoteRequests += request to idempotencyKey
            return quoteResponse?.let { Result.success(it) }
                ?: Result.failure(IllegalStateException("Connection lost"))
        }
        var lastAcceptedRequest: AcceptQuotationRequest? = null
        var lastIdempotencyKey: String? = null
        var lastFallbackRequest: SelectFallbackProviderRequest? = null
        var categoriesResult: Result<List<ServiceCategoryDto>> = Result.success(
            listOf(
                ServiceCategoryDto(
                    id = "cat-solar",
                    code = "SOLAR_PANEL_CARE",
                    name = "Bảo trì điện mặt trời"
                )
            )
        )

        override suspend fun listServiceCategories(): Result<List<ServiceCategoryDto>> =
            categoriesResult

        override suspend fun listServices(category: String?): Result<List<ServiceOfferingDto>> {
            val list = if (category != null) services.filter { it.category == category } else services
            return Result.success(list)
        }

        override suspend fun getProvider(providerId: String): Result<ProviderDto> {
            return Result.success(
                ProviderDto(
                    id = providerId,
                    name = "Trung tâm kỹ thuật HomeCare",
                    ratingAvg = 4.9
                )
            )
        }

        override suspend fun createBooking(request: CreateBookingRequest): Result<BookingDto> {
            lastCreateRequest = request
            val isWarranty = request.bookingType == "WARRANTY_CLAIM"
            val price = if (isWarranty) 0L else 250000L
            return Result.success(
                BookingDto(
                    id = "bk-1234",
                    serviceId = request.serviceId,
                    serviceName = "Vệ sinh điều hòa Daikin",
                    providerId = request.preferredProviderId,
                    bookingType = request.bookingType,
                    warrantyId = request.warrantyId,
                    deviceId = request.deviceId,
                    address = request.address ?: "",
                    notes = request.notes,
                    status = "PENDING",
                    allocationStatus = "UNALLOCATED",
                    quotedPrice = price
                )
            )
        }

        override suspend fun createBooking(
            request: CreateBookingRequest,
            idempotencyKey: String?
        ): Result<BookingDto> {
            bookingAttempts += request to idempotencyKey
            val existing = idempotencyKey?.let(bookingsByIdempotencyKey::get)
            if (existing != null) return Result.success(existing)
            val created = createBooking(request).getOrElse { return Result.failure(it) }
            if (idempotencyKey != null) bookingsByIdempotencyKey[idempotencyKey] = created
            if (bookingFailuresRemaining > 0) {
                bookingFailuresRemaining--
                return Result.failure(IllegalStateException("response lost after create"))
            }
            return Result.success(created)
        }

        override suspend fun listBookings(status: String?): Result<List<BookingDto>> =
            Result.success(emptyList())

        override suspend fun getBooking(bookingId: String): Result<BookingDto> =
            Result.failure(NotImplementedError())

        override suspend fun acceptQuotation(
            requestId: String,
            quoteId: String,
            request: AcceptQuotationRequest,
            idempotencyKey: String
        ): Result<QuotationDto> {
            lastAcceptedRequest = request
            lastIdempotencyKey = idempotencyKey
            return Result.success(
                QuotationDto(
                    id = quoteId,
                    serviceRequestId = requestId,
                    providerId = "prv-01",
                    version = request.version,
                    itemsTotal = 500000L,
                    inspectionFeePaid = 150000L,
                    inspectionFeeCredit = 150000L,
                    totalDueAfterCredit = 350000L,
                    status = "ACCEPTED",
                    repairBookingId = "bk-repair-99"
                )
            )
        }

        override suspend fun selectFallbackProvider(
            requestId: String,
            request: SelectFallbackProviderRequest
        ): Result<ServiceRequestDto> {
            lastFallbackRequest = request
            return Result.success(
                ServiceRequestDto(
                    id = requestId,
                    requestType = "WARRANTY_CLAIM",
                    serviceCategory = "AC",
                    priceType = request.priceType ?: "FIXED",
                    requiresOnsiteSurvey = request.requiresOnsiteSurvey ?: false,
                    inspectionFee = request.inspectionFee ?: 0L,
                    assignedProviderId = request.providerId,
                    status = "AWAITING_PROVIDER"
                )
            )
        }
    }
}
