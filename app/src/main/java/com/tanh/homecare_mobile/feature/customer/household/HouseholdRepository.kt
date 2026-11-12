package com.tanh.homecare_mobile.feature.customer.household

interface HouseholdRepository {
    suspend fun listHouseholds(): Result<List<HouseholdDto>>
    suspend fun createHousehold(name: String, address: String): Result<HouseholdDto>
    suspend fun listDevices(householdId: String? = null): Result<List<DeviceDto>>
    suspend fun createDevice(request: CreateDeviceRequest): Result<DeviceDto>
    suspend fun getDevice(deviceId: String): Result<DeviceDto>
    suspend fun getDeviceWarranties(deviceId: String): Result<List<WarrantyDto>>
    suspend fun getDeviceCareRecords(deviceId: String): Result<List<CareRecordDto>>
    suspend fun getDeviceMaintenanceSchedules(deviceId: String): Result<List<MaintenanceScheduleDto>>
}

class DefaultHouseholdRepository(
    private val apiService: HouseholdApiService
) : HouseholdRepository {

    override suspend fun listHouseholds(): Result<List<HouseholdDto>> {
        return try {
            val res = apiService.listHouseholds()
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!.items)
            } else {
                Result.failure(Exception("Failed to list households"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createHousehold(name: String, address: String): Result<HouseholdDto> {
        return try {
            val res = apiService.createHousehold(CreateHouseholdRequest(name, address))
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception("Failed to create household"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listDevices(householdId: String?): Result<List<DeviceDto>> {
        return try {
            val res = apiService.listDevices(householdId = householdId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!.items)
            } else {
                Result.failure(Exception("Failed to list devices"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createDevice(request: CreateDeviceRequest): Result<DeviceDto> {
        return try {
            val res = apiService.createDevice(request)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception("Failed to create device"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDevice(deviceId: String): Result<DeviceDto> {
        return try {
            val res = apiService.getDevice(deviceId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception("Device not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDeviceWarranties(deviceId: String): Result<List<WarrantyDto>> {
        return try {
            val res = apiService.getDeviceWarranties(deviceId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDeviceCareRecords(deviceId: String): Result<List<CareRecordDto>> {
        return try {
            val res = apiService.getDeviceCareRecords(deviceId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDeviceMaintenanceSchedules(deviceId: String): Result<List<MaintenanceScheduleDto>> {
        return try {
            val res = apiService.getDeviceMaintenanceSchedules(deviceId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
