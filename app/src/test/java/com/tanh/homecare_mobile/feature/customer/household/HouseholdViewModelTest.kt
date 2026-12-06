package com.tanh.homecare_mobile.feature.customer.household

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HouseholdViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepo: FakeHouseholdRepository
    private lateinit var viewModel: HouseholdViewModel

    private val home1 = HouseholdDto(id = "hh-1", name = "Nhà riêng Q7", address = "123 Nguyen Thi Thap, Q7")
    private val home2 = HouseholdDto(id = "hh-2", name = "Chung cư Sunrise", address = "Toa S2, Tan Phong, Q7")

    private val device1 = DeviceDto(
        id = "dev-1",
        householdId = "hh-1",
        name = "Điều hòa phòng khách",
        deviceType = "AIR_CONDITIONER",
        brand = "Daikin",
        model = "FTKC25UAVMV",
        serialNumber = "SN-DAIKIN-9988",
        purchaseDate = "2026-01-15"
    )

    private val autoWarranty = WarrantyDto(
        id = "war-1",
        deviceId = "dev-1",
        source = "ORDER_AUTO_ACTIVATED",
        providerName = "Daikin Vietnam Official",
        startsOn = "2026-01-15",
        endsOn = "2028-01-15",
        notes = "Kích hoạt tự động từ đơn hàng Commerce #ORD-8899",
        status = "ACTIVE"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = FakeHouseholdRepository(
            initialHouseholds = listOf(home1, home2),
            initialDevices = listOf(device1),
            initialWarranties = listOf(autoWarranty)
        )
        viewModel = HouseholdViewModel(fakeRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsHouseholdsAndSelectsFirstByDefault() = runTest {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.households.size)
        assertEquals("hh-1", state.selectedHousehold?.id)
        assertEquals(1, state.devices.size)
        assertEquals("Điều hòa phòng khách", state.devices[0].name)
    }

    @Test
    fun selectHouseholdLoadsItsDevices() = runTest {
        advanceUntilIdle()

        viewModel.selectHousehold(home2)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("hh-2", state.selectedHousehold?.id)
        // home2 không có thiết bị ban đầu
        assertTrue(state.devices.isEmpty())
    }

    @Test
    fun loadDeviceDetailRetrievesAutoActivatedWarranty() = runTest {
        advanceUntilIdle()

        viewModel.loadDeviceDetail("dev-1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.selectedDevice)
        assertEquals("Điều hòa phòng khách", state.selectedDevice?.name)
        assertEquals(1, state.warranties.size)
        val warranty = state.warranties[0]
        assertTrue(warranty.isAutoActivated)
        assertTrue(warranty.isActive)
        assertEquals("ORDER_AUTO_ACTIVATED", warranty.source)
    }

    @Test
    fun loadDeviceDetailRetrievesLifecycleProvenanceAndPartLinks() = runTest {
        advanceUntilIdle()

        viewModel.loadDeviceDetail("dev-1")
        advanceUntilIdle()

        val lifecycle = viewModel.uiState.value.lifecycle
        assertNotNull(lifecycle)
        assertEquals("ACTIVE", lifecycle?.warrantyStatus)
        assertEquals("NOT_VERIFIED", lifecycle?.manufacturerRegistrationStatus)
        assertEquals(listOf("order-part-1"), lifecycle?.linkedPartOrders)
    }

    @Test
    fun loadDeviceDetailResolvesCompatiblePartsAndCartPreservesTargetDeviceId() = runTest {
        val fakeCommerceRepo = FakeCommerceRepository()
        val vmWithCommerce = HouseholdViewModel(fakeRepo, fakeCommerceRepo)
        advanceUntilIdle()

        vmWithCommerce.loadDeviceDetail("dev-1")
        advanceUntilIdle()

        val parts = vmWithCommerce.uiState.value.compatibleParts
        assertEquals(2, parts.size)
        assertEquals("VERIFIED_COMPATIBLE", parts[0].compatibilityStatus)
        assertEquals("part-verified", parts[0].product.id)
        assertEquals("UNKNOWN", parts[1].compatibilityStatus)

        val cartManager = com.tanh.homecare_mobile.feature.customer.commerce.CartManager()
        cartManager.clearAndAdd(parts[0].product, 1, targetDeviceId = "dev-1")
        assertEquals("dev-1", cartManager.items.value.first().targetDeviceId)
    }

    @Test
    fun loadCompletionBookingsIncludesUnacceptedBookingsForTheSelectedDevice() = runTest {
        val bookings = FakeCompletionBookingRepository(
            listOf(
                completionBooking("pending", "dev-1", "REQUESTED"),
                completionBooking("accepted", "dev-1", "ACCEPTED"),
                completionBooking("cancelled", "dev-1", "CANCELLED"),
                completionBooking("other-device", "dev-2", "REQUESTED")
            )
        )
        val vmWithBookings = HouseholdViewModel(fakeRepo, bookingRepository = bookings)
        advanceUntilIdle()

        vmWithBookings.loadCompletionBookingsForDevice("dev-1")
        advanceUntilIdle()

        assertEquals(null, bookings.requestedStatus)
        assertEquals(listOf("pending", "accepted"), vmWithBookings.uiState.value.completionBookings.map { it.id })
    }

    @Test
    fun completeMaintenanceScheduleSendsExplicitModeAndPreventsDuplicateInFlightSubmission() = runTest {
        advanceUntilIdle()
        var successCount = 0
        viewModel.completeMaintenanceSchedule(
            deviceId = "dev-1",
            scheduleId = "sch-1",
            occurrenceDueOn = "2026-12-10",
            mode = "SELF_REPORTED",
            bookingId = null
        ) { successCount++ }
        // Second tap while request is in-flight must be ignored
        viewModel.completeMaintenanceSchedule(
            deviceId = "dev-1",
            scheduleId = "sch-1",
            occurrenceDueOn = "2026-12-10",
            mode = "SELF_REPORTED",
            bookingId = null
        ) { successCount++ }
        advanceUntilIdle()

        assertEquals(1, fakeRepo.completeCalls.size)
        assertEquals("SELF_REPORTED", fakeRepo.completeCalls[0].second.mode)
        assertTrue(fakeRepo.completeCalls[0].second.confirmed)
        assertEquals("2026-12-10", fakeRepo.completeCalls[0].second.occurrenceDueOn)
        assertEquals(1, successCount)
        assertFalse(viewModel.uiState.value.isCompletingMaintenance)
        assertEquals("2027-06-06", viewModel.uiState.value.maintenanceSchedules.first().dueOn)
        assertEquals("SELF_REPORTED", viewModel.uiState.value.careRecords.first().source)
    }

    @Test
    fun completeMaintenanceSchedulePreservesErrorOnConflictWithoutFabricatingCareRecord() = runTest {
        advanceUntilIdle()
        fakeRepo.failNextComplete = true

        viewModel.completeMaintenanceSchedule(
            deviceId = "dev-1",
            scheduleId = "sch-1",
            occurrenceDueOn = "2026-12-10",
            mode = "BOOKING_VERIFIED",
            bookingId = "bk-pending"
        )
        advanceUntilIdle()

        assertEquals("Booking chưa được nghiệm thu", viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.careRecords.isEmpty())
        assertFalse(viewModel.uiState.value.isCompletingMaintenance)
    }

    private fun completionBooking(id: String, deviceId: String, status: String) =
        com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto(
            id = id,
            serviceId = "service-1",
            deviceId = deviceId,
            address = "Address",
            status = status
        )

    private class FakeCompletionBookingRepository(
        private val bookings: List<com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto>
    ) : com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository {
        var requestedStatus: String? = "not-called"

        override suspend fun listServices(category: String?) =
            Result.success(emptyList<com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto>())

        override suspend fun getProvider(providerId: String) =
            Result.failure<com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto>(NotImplementedError())

        override suspend fun createBooking(
            request: com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
        ) = Result.failure<com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto>(NotImplementedError())

        override suspend fun listBookings(status: String?) = Result.success(bookings).also { requestedStatus = status }

        override suspend fun getBooking(bookingId: String) =
            Result.failure<com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto>(NotImplementedError())
    }

    private class FakeCommerceRepository : com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository {
        override suspend fun getProducts(
            query: String?,
            category: String?,
            minPrice: Long?,
            maxPrice: Long?,
            inStock: Boolean?,
            page: Int,
            size: Int,
            sort: String?
        ) = Result.success(
            listOf(
                com.tanh.homecare_mobile.feature.customer.commerce.ProductDto(
                    id = "part-unknown",
                    merchantId = "m-1",
                    name = "Lưới lọc chưa xác minh",
                    category = "AC",
                    productType = "SMALL_PART"
                ),
                com.tanh.homecare_mobile.feature.customer.commerce.ProductDto(
                    id = "part-verified",
                    merchantId = "m-1",
                    name = "Lưới lọc Daikin chuẩn",
                    category = "AC",
                    productType = "SMALL_PART"
                )
            )
        )

        override suspend fun getPartCompatibility(
            partProductId: String,
            deviceType: String,
            deviceBrand: String,
            deviceModel: String
        ) = Result.success(
            com.tanh.homecare_mobile.feature.customer.commerce.PartCompatibilityResultDto(
                partProductId = partProductId,
                status = if (partProductId == "part-verified") "VERIFIED_COMPATIBLE" else "UNKNOWN",
                source = if (partProductId == "part-verified") "CURATED_PILOT" else "UNMAPPED"
            )
        )

        override suspend fun getFeaturedServices() = Result.success(emptyList<com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto>())
        override suspend fun getProductDetail(productId: String) = Result.failure<com.tanh.homecare_mobile.feature.customer.commerce.ProductDto>(Exception("unused"))
        override suspend fun createOrder(items: List<com.tanh.homecare_mobile.feature.customer.commerce.OrderLineRequest>, shippingAddress: String) =
            Result.failure<com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse>(Exception("unused"))
        override suspend fun listOrders(page: Int, size: Int) = Result.success(emptyList<com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse>())
        override suspend fun getOrder(orderId: String) = Result.failure<com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse>(Exception("unused"))
        override suspend fun createPaymentAttempt(orderId: String, returnUrl: String) =
            Result.failure<com.tanh.homecare_mobile.feature.customer.commerce.PaymentAttemptResponse>(Exception("unused"))
        override suspend fun createOrderReturn(orderId: String, lineId: String, returnType: String, quantity: Int, reason: String) =
            Result.failure<com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse>(Exception("unused"))
    }

    private class FakeHouseholdRepository(
        val initialHouseholds: List<HouseholdDto> = emptyList(),
        val initialDevices: List<DeviceDto> = emptyList(),
        val initialWarranties: List<WarrantyDto> = emptyList()
    ) : HouseholdRepository {
        val households = initialHouseholds.toMutableList()
        val devices = initialDevices.toMutableList()
        val schedules = mutableListOf(
            MaintenanceScheduleDto(
                id = "sch-1",
                deviceId = "dev-1",
                title = "Vệ sinh định kỳ",
                cadenceMonths = 6,
                dueOn = "2026-12-10",
                status = "SCHEDULED",
                reminderEnabled = true,
                reminderLeadTimeDays = 7
            )
        )
        val careRecords = mutableListOf<CareRecordDto>()
        val completeCalls = mutableListOf<Pair<String, CompleteMaintenanceScheduleRequest>>()
        var failNextComplete: Boolean = false

        override suspend fun listHouseholds(): Result<List<HouseholdDto>> =
            Result.success(households)

        override suspend fun createHousehold(
            name: String,
            address: String?,
            defaultServiceAddressId: String?
        ): Result<HouseholdDto> {
            val newHome = HouseholdDto(
                id = "hh-${households.size + 1}",
                name = name,
                address = address ?: "Địa chỉ từ Sổ địa chỉ",
                defaultServiceAddressId = defaultServiceAddressId
            )
            households.add(newHome)
            return Result.success(newHome)
        }

        override suspend fun listDevices(householdId: String?): Result<List<DeviceDto>> {
            val filtered = if (householdId != null) devices.filter { it.householdId == householdId } else devices
            return Result.success(filtered)
        }

        override suspend fun createDevice(request: CreateDeviceRequest): Result<DeviceDto> {
            val dev = DeviceDto(
                id = "dev-${devices.size + 1}",
                householdId = request.householdId,
                name = request.name,
                deviceType = request.deviceType,
                brand = request.brand,
                model = request.model,
                serialNumber = request.serialNumber,
                purchaseDate = request.purchaseDate
            )
            devices.add(dev)
            return Result.success(dev)
        }

        override suspend fun getDevice(deviceId: String): Result<DeviceDto> {
            val found = devices.find { it.id == deviceId }
            return if (found != null) Result.success(found) else Result.failure(Exception("Not found"))
        }

        override suspend fun getDeviceWarranties(deviceId: String): Result<List<WarrantyDto>> =
            Result.success(initialWarranties.filter { it.deviceId == deviceId })

        override suspend fun getDeviceCareRecords(deviceId: String): Result<List<CareRecordDto>> =
            Result.success(careRecords.filter { it.deviceId == deviceId })

        override suspend fun getDeviceMaintenanceSchedules(deviceId: String): Result<List<MaintenanceScheduleDto>> =
            Result.success(schedules.filter { it.deviceId == deviceId })

        override suspend fun completeMaintenanceSchedule(
            scheduleId: String,
            request: CompleteMaintenanceScheduleRequest
        ): Result<MaintenanceCompletionDto> {
            completeCalls.add(scheduleId to request)
            if (failNextComplete) {
                failNextComplete = false
                return Result.failure(IllegalStateException("Booking chưa được nghiệm thu"))
            }
            val updatedSchedule = MaintenanceScheduleDto(
                id = scheduleId,
                deviceId = "dev-1",
                title = "Vệ sinh định kỳ",
                cadenceMonths = 6,
                dueOn = "2027-06-06",
                status = "SCHEDULED",
                reminderEnabled = true,
                reminderLeadTimeDays = 7
            )
            schedules.clear()
            schedules.add(updatedSchedule)
            val record = CareRecordDto(
                id = "cr-1",
                deviceId = "dev-1",
                kind = "MAINTENANCE",
                title = "Vệ sinh định kỳ",
                bookingId = request.bookingId,
                source = request.mode,
                selfReportedAt = if (request.mode == "SELF_REPORTED") "2026-12-06T08:00:00Z" else null
            )
            careRecords.add(record)
            return Result.success(MaintenanceCompletionDto(updatedSchedule, record))
        }

        override suspend fun getDeviceLifecycle(deviceId: String): Result<DeviceLifecycleDto> =
            Result.success(
                DeviceLifecycleDto(
                    deviceId = deviceId,
                    householdId = "hh-1",
                    ownerProfileId = "owner-1",
                    name = "Điều hòa phòng khách",
                    deviceType = "AIR_CONDITIONER",
                    brand = "Daikin",
                    model = "FTKC25UAVMV",
                    serialNumber = "SN-DAIKIN-9988",
                    installationStatus = "COMPLETED",
                    installationCompletedAt = "2026-01-20T10:00:00Z",
                    installationBookingId = "booking-1",
                    orderId = "order-1",
                    orderLineId = "line-1",
                    warrantyStatus = "ACTIVE",
                    warrantySource = "INSTALLATION_COMPLETED",
                    manufacturerRegistrationStatus = "NOT_VERIFIED",
                    triggerEvidenceRef = "evidence-1",
                    linkedPartOrders = listOf("order-part-1")
                )
            )
    }
}
