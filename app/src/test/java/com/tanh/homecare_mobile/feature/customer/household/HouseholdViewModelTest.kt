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

    private class FakeHouseholdRepository(
        val initialHouseholds: List<HouseholdDto> = emptyList(),
        val initialDevices: List<DeviceDto> = emptyList(),
        val initialWarranties: List<WarrantyDto> = emptyList()
    ) : HouseholdRepository {
        val households = initialHouseholds.toMutableList()
        val devices = initialDevices.toMutableList()

        override suspend fun listHouseholds(): Result<List<HouseholdDto>> =
            Result.success(households)

        override suspend fun createHousehold(name: String, address: String): Result<HouseholdDto> {
            val newHome = HouseholdDto("hh-${households.size + 1}", name, address)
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
            Result.success(emptyList())

        override suspend fun getDeviceMaintenanceSchedules(deviceId: String): Result<List<MaintenanceScheduleDto>> =
            Result.success(emptyList())
    }
}
