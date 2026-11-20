package com.tanh.homecare_mobile.feature.customer.service_booking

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

    private class FakeBookingRepository(
        private val services: List<ServiceOfferingDto>
    ) : BookingRepository {
        var lastCreateRequest: CreateBookingRequest? = null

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

        override suspend fun listBookings(status: String?): Result<List<BookingDto>> =
            Result.success(emptyList())

        override suspend fun getBooking(bookingId: String): Result<BookingDto> =
            Result.failure(NotImplementedError())
    }
}
