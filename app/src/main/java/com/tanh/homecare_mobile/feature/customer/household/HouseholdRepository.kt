package com.tanh.homecare_mobile.feature.customer.household

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import retrofit2.Response

interface HouseholdRepository {
    suspend fun listHouseholds(): Result<List<HouseholdDto>>
    suspend fun createHousehold(name: String, address: String): Result<HouseholdDto>
    suspend fun getHousehold(householdId: String): Result<HouseholdDto> =
        Result.failure(NotImplementedError())
    suspend fun updateHousehold(householdId: String, request: UpdateHouseholdRequest): Result<HouseholdDto> =
        Result.failure(NotImplementedError())
    suspend fun deleteHousehold(householdId: String): Result<Unit> =
        Result.failure(NotImplementedError())
    suspend fun listDevices(householdId: String? = null): Result<List<DeviceDto>>
    suspend fun createDevice(request: CreateDeviceRequest): Result<DeviceDto>
    suspend fun getDevice(deviceId: String): Result<DeviceDto>
    suspend fun updateDevice(deviceId: String, request: UpdateDeviceRequest): Result<DeviceDto> =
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
    suspend fun createMaintenanceSchedule(deviceId: String, request: CreateMaintenanceScheduleRequest): Result<MaintenanceScheduleDto> =
        Result.failure(NotImplementedError())
    suspend fun updateMaintenanceSchedule(deviceId: String, scheduleId: String, request: UpdateMaintenanceScheduleRequest): Result<MaintenanceScheduleDto> =
        Result.failure(NotImplementedError())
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
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listHouseholds(): Result<List<HouseholdDto>> =
        unwrapData("Failed to list households") { apiService.listHouseholds() }.map { it.items }

    override suspend fun createHousehold(name: String, address: String): Result<HouseholdDto> =
        unwrapData("Failed to create household") { apiService.createHousehold(CreateHouseholdRequest(name, address)) }

    override suspend fun getHousehold(householdId: String): Result<HouseholdDto> =
        unwrapData("Household not found") { apiService.getHousehold(householdId) }

    override suspend fun updateHousehold(householdId: String, request: UpdateHouseholdRequest): Result<HouseholdDto> =
        unwrapData("Failed to update household") { apiService.updateHousehold(householdId, request) }

    override suspend fun deleteHousehold(householdId: String): Result<Unit> =
        unwrapUnit("Failed to delete household") { apiService.deleteHousehold(householdId) }

    override suspend fun listDevices(householdId: String?): Result<List<DeviceDto>> =
        unwrapData("Failed to list devices") { apiService.listDevices(householdId = householdId) }.map { it.items }

    override suspend fun createDevice(request: CreateDeviceRequest): Result<DeviceDto> =
        unwrapData("Failed to create device") { apiService.createDevice(request) }

    override suspend fun getDevice(deviceId: String): Result<DeviceDto> =
        unwrapData("Device not found") { apiService.getDevice(deviceId) }

    override suspend fun updateDevice(deviceId: String, request: UpdateDeviceRequest): Result<DeviceDto> =
        unwrapData("Failed to update device") { apiService.updateDevice(deviceId, request) }

    override suspend fun deleteDevice(deviceId: String): Result<Unit> =
        unwrapUnit("Failed to delete device") { apiService.deleteDevice(deviceId) }

    override suspend fun getDeviceWarranties(deviceId: String): Result<List<WarrantyDto>> {
        return try {
            val res = apiService.getDeviceWarranties(deviceId)
            Result.success(if (res.isSuccessful) res.body()?.data ?: emptyList() else emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createWarranty(deviceId: String, request: CreateWarrantyRequest): Result<WarrantyDto> =
        unwrapData("Failed to create warranty") { apiService.createWarranty(deviceId, request) }

    override suspend fun updateWarranty(deviceId: String, warrantyId: String, request: UpdateWarrantyRequest): Result<WarrantyDto> =
        unwrapData("Failed to update warranty") { apiService.updateWarranty(deviceId, warrantyId, request) }

    override suspend fun deleteWarranty(deviceId: String, warrantyId: String): Result<Unit> =
        unwrapUnit("Failed to delete warranty") { apiService.deleteWarranty(deviceId, warrantyId) }

    override suspend fun getDeviceCareRecords(deviceId: String): Result<List<CareRecordDto>> {
        return try {
            val res = apiService.getDeviceCareRecords(deviceId)
            Result.success(if (res.isSuccessful) res.body()?.data ?: emptyList() else emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createCareRecord(deviceId: String, request: CreateCareRecordRequest): Result<CareRecordDto> =
        unwrapData("Failed to create care record") { apiService.createCareRecord(deviceId, request) }

    override suspend fun updateCareRecord(deviceId: String, recordId: String, request: UpdateCareRecordRequest): Result<CareRecordDto> =
        unwrapData("Failed to update care record") { apiService.updateCareRecord(deviceId, recordId, request) }

    override suspend fun deleteCareRecord(deviceId: String, recordId: String): Result<Unit> =
        unwrapUnit("Failed to delete care record") { apiService.deleteCareRecord(deviceId, recordId) }

    override suspend fun getDeviceMaintenanceSchedules(deviceId: String): Result<List<MaintenanceScheduleDto>> {
        return try {
            val res = apiService.getDeviceMaintenanceSchedules(deviceId)
            Result.success(if (res.isSuccessful) res.body()?.data ?: emptyList() else emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createMaintenanceSchedule(
        deviceId: String,
        request: CreateMaintenanceScheduleRequest
    ): Result<MaintenanceScheduleDto> =
        unwrapData("Failed to create maintenance schedule") { apiService.createMaintenanceSchedule(deviceId, request) }

    override suspend fun updateMaintenanceSchedule(
        deviceId: String,
        scheduleId: String,
        request: UpdateMaintenanceScheduleRequest
    ): Result<MaintenanceScheduleDto> =
        unwrapData("Failed to update maintenance schedule") { apiService.updateMaintenanceSchedule(deviceId, scheduleId, request) }

    override suspend fun deleteMaintenanceSchedule(deviceId: String, scheduleId: String): Result<Unit> =
        unwrapUnit("Failed to delete maintenance schedule") { apiService.deleteMaintenanceSchedule(deviceId, scheduleId) }
}
