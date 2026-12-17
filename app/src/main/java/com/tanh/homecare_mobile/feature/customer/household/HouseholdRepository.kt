package com.tanh.homecare_mobile.feature.customer.household

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.EtagStore
import kotlinx.coroutines.CancellationException
import retrofit2.Response

interface HouseholdRepository {
    suspend fun listHouseholds(): Result<List<HouseholdDto>>
    suspend fun createHousehold(name: String, address: String? = null, defaultServiceAddressId: String? = null): Result<HouseholdDto>
    suspend fun getHousehold(householdId: String): Result<HouseholdDto> =
        Result.failure(NotImplementedError())
    suspend fun updateHousehold(householdId: String, request: UpdateHouseholdRequest): Result<HouseholdDto> =
        Result.failure(NotImplementedError())
    suspend fun deleteHousehold(householdId: String): Result<Unit> =
        Result.failure(NotImplementedError())
    suspend fun assignHouseholdServiceAddress(householdId: String, addressId: String): Result<HouseholdDto> =
        Result.failure(NotImplementedError())
    suspend fun listProvinces(query: String? = null): Result<List<LocationDto>> =
        Result.success(emptyList())
    suspend fun listWards(provinceCode: String, query: String? = null): Result<List<LocationDto>> =
        Result.success(emptyList())
    suspend fun listAddresses(): Result<List<UserAddressDto>> =
        Result.success(emptyList())
    suspend fun createAddress(request: CreateUserAddressRequest): Result<UserAddressDto> =
        Result.failure(NotImplementedError())
    suspend fun updateAddress(addressId: String, request: UpdateUserAddressRequest): Result<UserAddressDto> =
        Result.failure(NotImplementedError())
    suspend fun setDefaultAddress(addressId: String): Result<UserAddressDto> =
        Result.failure(NotImplementedError())
    suspend fun deleteAddress(addressId: String): Result<Unit> =
        Result.failure(NotImplementedError())
    suspend fun listDevices(householdId: String? = null): Result<List<DeviceDto>>
    suspend fun createDevice(request: CreateDeviceRequest): Result<DeviceDto>
    suspend fun getDevice(deviceId: String): Result<DeviceDto>
    suspend fun getDeviceLifecycle(deviceId: String): Result<DeviceLifecycleDto> =
        Result.failure(NotImplementedError())
    suspend fun updateDevice(deviceId: String, request: UpdateDeviceRequest): Result<DeviceDto> =
        Result.failure(NotImplementedError())
    suspend fun archiveDevice(deviceId: String): Result<DeviceDto> =
        Result.failure(NotImplementedError())
    suspend fun removeDevice(deviceId: String): Result<DeviceRemovalResponse> =
        Result.failure(NotImplementedError())
    suspend fun deleteDevice(deviceId: String): Result<Unit> =
        Result.failure(NotImplementedError())
    suspend fun getDeviceWarranties(deviceId: String): Result<List<WarrantyDto>>
    suspend fun createWarranty(deviceId: String, request: CreateWarrantyRequest): Result<WarrantyDto> =
        Result.failure(NotImplementedError())
    suspend fun updateWarranty(deviceId: String, warrantyId: String, request: UpdateWarrantyRequest): Result<WarrantyDto> =
        Result.failure(NotImplementedError())
    suspend fun deleteWarranty(deviceId: String, warrantyId: String): Result<Unit> =
        Result.failure(NotImplementedError())
    suspend fun getDeviceCareRecords(deviceId: String): Result<List<CareRecordDto>>
    suspend fun createCareRecord(deviceId: String, request: CreateCareRecordRequest): Result<CareRecordDto> =
        Result.failure(NotImplementedError())
    suspend fun updateCareRecord(deviceId: String, recordId: String, request: UpdateCareRecordRequest): Result<CareRecordDto> =
        Result.failure(NotImplementedError())
    suspend fun deleteCareRecord(deviceId: String, recordId: String): Result<Unit> =
        Result.failure(NotImplementedError())
    suspend fun getDeviceMaintenanceSchedules(deviceId: String): Result<List<MaintenanceScheduleDto>>
    suspend fun createMaintenanceSchedule(
        deviceId: String,
        request: CreateMaintenanceScheduleRequest,
        idempotencyKey: String? = null
    ): Result<MaintenanceScheduleDto> =
        Result.failure(NotImplementedError())
    suspend fun updateMaintenanceSchedule(deviceId: String, scheduleId: String, request: UpdateMaintenanceScheduleRequest): Result<MaintenanceScheduleDto> =
        Result.failure(NotImplementedError())
    suspend fun skipMaintenanceSchedule(deviceId: String, scheduleId: String): Result<MaintenanceScheduleDto> =
        Result.failure(NotImplementedError())
    suspend fun completeMaintenanceSchedule(
        scheduleId: String,
        request: CompleteMaintenanceScheduleRequest
    ): Result<MaintenanceCompletionDto> = Result.failure(NotImplementedError())
    suspend fun deleteMaintenanceSchedule(deviceId: String, scheduleId: String): Result<Unit> =
        Result.failure(NotImplementedError())
}

class DefaultHouseholdRepository(
    private val apiService: HouseholdApiService
) : HouseholdRepository {

    private inline fun <T> unwrapData(
        errorMsg: String,
        call: () -> Response<ApiEnvelope<T>>
    ): Result<T> {
        return try {
            val res = call()
            val body = res.body()?.data
            if (res.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(Exception("$errorMsg (${res.code()})"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private inline fun unwrapUnit(
        errorMsg: String,
        call: () -> Response<ApiEnvelope<Unit>>
    ): Result<Unit> {
        return try {
            val res = call()
            if (res.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("$errorMsg (${res.code()})"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listHouseholds(): Result<List<HouseholdDto>> =
        unwrapData("Failed to list households") { apiService.listHouseholds() }.map { it.items }

    override suspend fun createHousehold(name: String, address: String?, defaultServiceAddressId: String?): Result<HouseholdDto> =
        unwrapData("Failed to create household") {
            apiService.createHousehold(
                CreateHouseholdRequest(
                    name = name,
                    address = if (defaultServiceAddressId != null) null else address,
                    defaultServiceAddressId = defaultServiceAddressId
                )
            )
        }

    override suspend fun getHousehold(householdId: String): Result<HouseholdDto> =
        unwrapData("Household not found") { apiService.getHousehold(householdId) }

    override suspend fun updateHousehold(householdId: String, request: UpdateHouseholdRequest): Result<HouseholdDto> =
        unwrapData("Failed to update household") { apiService.updateHousehold(householdId, request) }

    override suspend fun deleteHousehold(householdId: String): Result<Unit> =
        unwrapUnit("Failed to delete household") { apiService.deleteHousehold(householdId) }

    override suspend fun assignHouseholdServiceAddress(householdId: String, addressId: String): Result<HouseholdDto> =
        unwrapData("Failed to assign household address") {
            apiService.assignHouseholdServiceAddress(householdId, AssignHouseholdServiceAddressRequest(addressId))
        }

    override suspend fun listProvinces(query: String?): Result<List<LocationDto>> =
        unwrapData("Failed to list provinces") { apiService.listProvinces(query) }

    override suspend fun listWards(provinceCode: String, query: String?): Result<List<LocationDto>> =
        unwrapData("Failed to list wards") { apiService.listWards(provinceCode, query) }

    override suspend fun listAddresses(): Result<List<UserAddressDto>> =
        unwrapData("Failed to list addresses") { apiService.listAddresses() }

    override suspend fun createAddress(request: CreateUserAddressRequest): Result<UserAddressDto> =
        unwrapData("Failed to create address") { apiService.createAddress(request) }

    override suspend fun updateAddress(addressId: String, request: UpdateUserAddressRequest): Result<UserAddressDto> =
        unwrapData("Failed to update address") { apiService.updateAddress(addressId, request) }

    override suspend fun setDefaultAddress(addressId: String): Result<UserAddressDto> =
        unwrapData("Failed to set default address") { apiService.setDefaultAddress(addressId) }

    override suspend fun deleteAddress(addressId: String): Result<Unit> =
        unwrapUnit("Failed to delete address") { apiService.deleteAddress(addressId) }

    override suspend fun listDevices(householdId: String?): Result<List<DeviceDto>> =
        unwrapData("Failed to list devices") { apiService.listDevices(householdId = householdId) }.map { it.items }

    override suspend fun createDevice(request: CreateDeviceRequest): Result<DeviceDto> =
        unwrapData("Failed to create device") { apiService.createDevice(request) }

    override suspend fun getDevice(deviceId: String): Result<DeviceDto> =
        try {
            val res = apiService.getDevice(deviceId)
            val body = res.body()?.data
            if (res.isSuccessful && body != null) {
                val etag = res.headers()["ETag"]?.takeIf { it.isNotBlank() }
                    ?: body.version?.let(EtagStore::formatEtag)
                etag?.let { EtagStore.save("/api/v1/devices/$deviceId", it) }
                Result.success(body)
            } else {
                Result.failure(Exception("Device not found (${res.code()})"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun getDeviceLifecycle(deviceId: String): Result<DeviceLifecycleDto> =
        unwrapData("Device lifecycle not found") { apiService.getDeviceLifecycle(deviceId) }

    override suspend fun updateDevice(deviceId: String, request: UpdateDeviceRequest): Result<DeviceDto> =
        try {
            val res = apiService.updateDevice(deviceId, request)
            val body = res.body()?.data
            if (res.isSuccessful && body != null) {
                val etag = res.headers()["ETag"]?.takeIf { it.isNotBlank() }
                    ?: body.version?.let(EtagStore::formatEtag)
                etag?.let { EtagStore.save("/api/v1/devices/$deviceId", it) }
                Result.success(body)
            } else {
                Result.failure(Exception("Failed to update device (${res.code()})"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun archiveDevice(deviceId: String): Result<DeviceDto> =
        unwrapData("Failed to archive device") { apiService.archiveDevice(deviceId) }

    override suspend fun removeDevice(deviceId: String): Result<DeviceRemovalResponse> =
        unwrapData("Failed to remove device") { apiService.deleteDevice(deviceId) }

    override suspend fun deleteDevice(deviceId: String): Result<Unit> =
        removeDevice(deviceId).map { Unit }

    override suspend fun getDeviceWarranties(deviceId: String): Result<List<WarrantyDto>> {
        return try {
            val res = apiService.getDeviceWarranties(deviceId)
            if (!res.isSuccessful) return Result.failure(IllegalStateException("Failed to load warranties (${res.code()})."))
            val data = res.body()?.data ?: return Result.failure(IllegalStateException("Warranty response was empty."))
            Result.success(data.items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createWarranty(deviceId: String, request: CreateWarrantyRequest): Result<WarrantyDto> =
        unwrapData("Failed to create warranty") { apiService.createWarranty(deviceId, request) }

    override suspend fun updateWarranty(deviceId: String, warrantyId: String, request: UpdateWarrantyRequest): Result<WarrantyDto> =
        unwrapData("Failed to update warranty") { apiService.updateWarranty(warrantyId, request) }

    override suspend fun deleteWarranty(deviceId: String, warrantyId: String): Result<Unit> =
        unwrapUnit("Failed to delete warranty") { apiService.deleteWarranty(warrantyId) }

    override suspend fun getDeviceCareRecords(deviceId: String): Result<List<CareRecordDto>> {
        return try {
            val res = apiService.getDeviceCareRecords(deviceId)
            if (!res.isSuccessful) return Result.failure(IllegalStateException("Failed to load care history (${res.code()})."))
            val data = res.body()?.data ?: return Result.failure(IllegalStateException("Care history response was empty."))
            Result.success(data.items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createCareRecord(deviceId: String, request: CreateCareRecordRequest): Result<CareRecordDto> =
        unwrapData("Failed to create care record") { apiService.createCareRecord(deviceId, request) }

    override suspend fun updateCareRecord(deviceId: String, recordId: String, request: UpdateCareRecordRequest): Result<CareRecordDto> =
        unwrapData("Failed to update care record") { apiService.updateCareRecord(recordId, request) }

    override suspend fun deleteCareRecord(deviceId: String, recordId: String): Result<Unit> =
        unwrapUnit("Failed to delete care record") { apiService.deleteCareRecord(recordId) }

    override suspend fun getDeviceMaintenanceSchedules(deviceId: String): Result<List<MaintenanceScheduleDto>> {
        return try {
            val res = apiService.getDeviceMaintenanceSchedules(deviceId)
            if (!res.isSuccessful) {
                return Result.failure(IllegalStateException("Failed to load maintenance schedules (${res.code()})."))
            }
            val data = res.body()?.data
                ?: return Result.failure(IllegalStateException("Maintenance schedule response was empty."))
            Result.success(data.items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createMaintenanceSchedule(
        deviceId: String,
        request: CreateMaintenanceScheduleRequest,
        idempotencyKey: String?
    ): Result<MaintenanceScheduleDto> =
        unwrapData("Failed to create maintenance schedule") {
            apiService.createMaintenanceSchedule(deviceId, request, idempotencyKey)
        }

    override suspend fun updateMaintenanceSchedule(
        deviceId: String,
        scheduleId: String,
        request: UpdateMaintenanceScheduleRequest
    ): Result<MaintenanceScheduleDto> =
        unwrapData("Failed to update maintenance schedule") { apiService.updateMaintenanceSchedule(scheduleId, request) }

    override suspend fun skipMaintenanceSchedule(
        deviceId: String,
        scheduleId: String
    ): Result<MaintenanceScheduleDto> =
        unwrapData("Failed to skip maintenance schedule") { apiService.skipMaintenanceSchedule(scheduleId) }

    override suspend fun completeMaintenanceSchedule(
        scheduleId: String,
        request: CompleteMaintenanceScheduleRequest
    ): Result<MaintenanceCompletionDto> =
        unwrapData("Failed to complete maintenance schedule") {
            apiService.completeMaintenanceSchedule(scheduleId, request)
        }

    override suspend fun deleteMaintenanceSchedule(deviceId: String, scheduleId: String): Result<Unit> =
        unwrapUnit("Failed to delete maintenance schedule") { apiService.deleteMaintenanceSchedule(scheduleId) }
}
