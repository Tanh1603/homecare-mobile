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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddressBookViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsAddressesProvincesWardsAndCreatesDefaultAddress() = runTest {
        val fakeRepo = object : HouseholdRepository {
            private val stored = mutableListOf<UserAddressDto>()

            override suspend fun listHouseholds() = Result.success(emptyList<HouseholdDto>())
            override suspend fun createHousehold(
                name: String,
                address: String?,
                defaultServiceAddressId: String?
            ) = Result.failure<HouseholdDto>(UnsupportedOperationException())
            override suspend fun listDevices(householdId: String?) = Result.success(emptyList<DeviceDto>())
            override suspend fun createDevice(request: CreateDeviceRequest) =
                Result.failure<DeviceDto>(UnsupportedOperationException())
            override suspend fun getDevice(deviceId: String) =
                Result.failure<DeviceDto>(UnsupportedOperationException())
            override suspend fun getDeviceWarranties(deviceId: String) = Result.success(emptyList<WarrantyDto>())
            override suspend fun getDeviceCareRecords(deviceId: String) = Result.success(emptyList<CareRecordDto>())
            override suspend fun getDeviceMaintenanceSchedules(deviceId: String) =
                Result.success(emptyList<MaintenanceScheduleDto>())

            override suspend fun listProvinces(query: String?) = Result.success(
                listOf(LocationDto("79", "Thành phố Hồ Chí Minh", "PROVINCE"))
            )

            override suspend fun listWards(provinceCode: String, query: String?) = Result.success(
                listOf(LocationDto("26734", "Phường Tân Định", "WARD", parentCode = provinceCode))
            )

            override suspend fun listAddresses() = Result.success(stored.toList())

            override suspend fun createAddress(request: CreateUserAddressRequest): Result<UserAddressDto> {
                val created = UserAddressDto(
                    id = "addr-${stored.size + 1}",
                    label = request.label,
                    recipientName = request.recipientName,
                    phoneNumber = request.phoneNumber,
                    addressLine = request.addressLine,
                    wardCode = request.locationCode,
                    wardName = "Phường Tân Định",
                    provinceCode = "79",
                    provinceName = "Thành phố Hồ Chí Minh",
                    formattedAddress = "${request.addressLine}, Phường Tân Định, Thành phố Hồ Chí Minh",
                    latitude = request.latitude,
                    longitude = request.longitude,
                    defaultShipping = request.defaultShipping
                )
                stored.add(created)
                return Result.success(created)
            }
        }

        val vm = HouseholdViewModel(fakeRepo)
        vm.loadProvinces()
        vm.loadWards("79")
        vm.createAddress(
            CreateUserAddressRequest(
                label = "Nhà riêng",
                recipientName = "Nguyen Van A",
                phoneNumber = "0901234567",
                addressLine = "10 Hai Ba Trung",
                locationCode = "26734",
                defaultShipping = true
            )
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.provinces.size)
        assertEquals(1, state.wards.size)
        assertEquals(1, state.addresses.size)
        assertTrue(state.addresses.first().defaultShipping)
        assertEquals("10 Hai Ba Trung, Phường Tân Định, Thành phố Hồ Chí Minh", state.addresses.first().formattedAddress)
    }

    @Test
    fun loadWardsCachesByProvinceAndSurfacesFailure() = runTest {
        var wardFetchCount = 0
        val fakeRepo = object : HouseholdRepository {
            override suspend fun listHouseholds() = Result.success(emptyList<HouseholdDto>())
            override suspend fun createHousehold(name: String, address: String?, defaultServiceAddressId: String?) =
                Result.failure<HouseholdDto>(UnsupportedOperationException())
            override suspend fun listDevices(householdId: String?) = Result.success(emptyList<DeviceDto>())
            override suspend fun createDevice(request: CreateDeviceRequest) =
                Result.failure<DeviceDto>(UnsupportedOperationException())
            override suspend fun getDevice(deviceId: String) =
                Result.failure<DeviceDto>(UnsupportedOperationException())
            override suspend fun getDeviceWarranties(deviceId: String) = Result.success(emptyList<WarrantyDto>())
            override suspend fun getDeviceCareRecords(deviceId: String) = Result.success(emptyList<CareRecordDto>())
            override suspend fun getDeviceMaintenanceSchedules(deviceId: String) =
                Result.success(emptyList<MaintenanceScheduleDto>())

            override suspend fun listWards(provinceCode: String, query: String?): Result<List<LocationDto>> {
                wardFetchCount++
                return if (provinceCode == "ERR") {
                    Result.failure(RuntimeException("Network timeout"))
                } else {
                    Result.success(listOf(LocationDto("26734", "Phường Tân Định", "WARD", parentCode = provinceCode)))
                }
            }
        }

        val vm = HouseholdViewModel(fakeRepo)
        vm.loadWards("79")
        advanceUntilIdle()
        assertEquals(1, wardFetchCount)
        assertEquals(1, vm.uiState.value.wards.size)

        // Second call for same province should hit cache without refetching
        vm.loadWards("79")
        advanceUntilIdle()
        assertEquals(1, wardFetchCount)

        // Error case should clear old wards and populate wardsError
        vm.loadWards("ERR")
        advanceUntilIdle()
        assertEquals(2, wardFetchCount)
        assertTrue(vm.uiState.value.wards.isEmpty())
        assertEquals("Network timeout", vm.uiState.value.wardsError)
    }
}
