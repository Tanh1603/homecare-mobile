package com.tanh.homecare_mobile.feature.customer.household

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface HouseholdApiService {

    @GET("households")
    suspend fun listHouseholds(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<HouseholdDto>>>

    @POST("households")
    suspend fun createHousehold(
        @Body request: CreateHouseholdRequest
    ): Response<ApiEnvelope<HouseholdDto>>

    @GET("households/{householdId}")
    suspend fun getHousehold(
        @Path("householdId") householdId: String
    ): Response<ApiEnvelope<HouseholdDto>>

    @PATCH("households/{householdId}")
    suspend fun updateHousehold(
        @Path("householdId") householdId: String,
        @Body request: UpdateHouseholdRequest
    ): Response<ApiEnvelope<HouseholdDto>>

    @DELETE("households/{householdId}")
    suspend fun deleteHousehold(
        @Path("householdId") householdId: String
    ): Response<ApiEnvelope<Unit>>

    @PUT("households/{householdId}/service-address")
    suspend fun assignHouseholdServiceAddress(
        @Path("householdId") householdId: String,
        @Body request: AssignHouseholdServiceAddressRequest
    ): Response<ApiEnvelope<HouseholdDto>>

    @GET("locations/provinces")
    suspend fun listProvinces(
        @Query("q") query: String? = null
    ): Response<ApiEnvelope<List<LocationDto>>>

    @GET("locations/{provinceCode}/wards")
    suspend fun listWards(
        @Path("provinceCode") provinceCode: String,
        @Query("q") query: String? = null
    ): Response<ApiEnvelope<List<LocationDto>>>

    @GET("addresses")
    suspend fun listAddresses(): Response<ApiEnvelope<List<UserAddressDto>>>

    @POST("addresses")
    suspend fun createAddress(
        @Body request: CreateUserAddressRequest
    ): Response<ApiEnvelope<UserAddressDto>>

    @PUT("addresses/{addressId}")
    suspend fun updateAddress(
        @Path("addressId") addressId: String,
        @Body request: UpdateUserAddressRequest
    ): Response<ApiEnvelope<UserAddressDto>>

    @PATCH("addresses/{addressId}/default")
    suspend fun setDefaultAddress(
        @Path("addressId") addressId: String
    ): Response<ApiEnvelope<UserAddressDto>>

    @DELETE("addresses/{addressId}")
    suspend fun deleteAddress(
        @Path("addressId") addressId: String
    ): Response<ApiEnvelope<Unit>>

    @GET("devices")
    suspend fun listDevices(
        @Query("householdId") householdId: String? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 50
    ): Response<ApiEnvelope<PageResponse<DeviceDto>>>

    @POST("devices")
    suspend fun createDevice(
        @Body request: CreateDeviceRequest
    ): Response<ApiEnvelope<DeviceDto>>

    @GET("devices/{deviceId}")
    suspend fun getDevice(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<DeviceDto>>

    @GET("devices/{deviceId}/lifecycle")
    suspend fun getDeviceLifecycle(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<DeviceLifecycleDto>>

    @PATCH("devices/{deviceId}")
    suspend fun updateDevice(
        @Path("deviceId") deviceId: String,
        @Body request: UpdateDeviceRequest
    ): Response<ApiEnvelope<DeviceDto>>

    @POST("devices/{deviceId}/archive")
    suspend fun archiveDevice(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<DeviceDto>>

    @DELETE("devices/{deviceId}")
    suspend fun deleteDevice(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<DeviceRemovalResponse>>

    @GET("devices/{deviceId}/warranties")
    suspend fun getDeviceWarranties(
        @Path("deviceId") deviceId: String,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<WarrantyDto>>>

    @POST("devices/{deviceId}/warranties")
    suspend fun createWarranty(
        @Path("deviceId") deviceId: String,
        @Body request: CreateWarrantyRequest
    ): Response<ApiEnvelope<WarrantyDto>>

    @PATCH("warranties/{warrantyId}")
    suspend fun updateWarranty(
        @Path("warrantyId") warrantyId: String,
        @Body request: UpdateWarrantyRequest
    ): Response<ApiEnvelope<WarrantyDto>>

    @DELETE("warranties/{warrantyId}")
    suspend fun deleteWarranty(
        @Path("warrantyId") warrantyId: String
    ): Response<ApiEnvelope<Unit>>

    @GET("devices/{deviceId}/care-history")
    suspend fun getDeviceCareRecords(
        @Path("deviceId") deviceId: String,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<CareRecordDto>>>

    @POST("devices/{deviceId}/care-history")
    suspend fun createCareRecord(
        @Path("deviceId") deviceId: String,
        @Body request: CreateCareRecordRequest
    ): Response<ApiEnvelope<CareRecordDto>>

    @PATCH("care-history/{recordId}")
    suspend fun updateCareRecord(
        @Path("recordId") recordId: String,
        @Body request: UpdateCareRecordRequest
    ): Response<ApiEnvelope<CareRecordDto>>

    @DELETE("care-history/{recordId}")
    suspend fun deleteCareRecord(
        @Path("recordId") recordId: String
    ): Response<ApiEnvelope<Unit>>

    @GET("devices/{deviceId}/maintenance-schedules")
    suspend fun getDeviceMaintenanceSchedules(
        @Path("deviceId") deviceId: String,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<MaintenanceScheduleDto>>>

    @POST("devices/{deviceId}/maintenance-schedules")
    suspend fun createMaintenanceSchedule(
        @Path("deviceId") deviceId: String,
        @Body request: CreateMaintenanceScheduleRequest,
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<ApiEnvelope<MaintenanceScheduleDto>>

    @PATCH("maintenance-schedules/{scheduleId}")
    suspend fun updateMaintenanceSchedule(
        @Path("scheduleId") scheduleId: String,
        @Body request: UpdateMaintenanceScheduleRequest
    ): Response<ApiEnvelope<MaintenanceScheduleDto>>

    @POST("maintenance-schedules/{scheduleId}/skip")
    suspend fun skipMaintenanceSchedule(
        @Path("scheduleId") scheduleId: String
    ): Response<ApiEnvelope<MaintenanceScheduleDto>>

    @POST("maintenance-schedules/{scheduleId}/complete")
    suspend fun completeMaintenanceSchedule(
        @Path("scheduleId") scheduleId: String,
        @Body request: CompleteMaintenanceScheduleRequest
    ): Response<ApiEnvelope<MaintenanceCompletionDto>>

    @DELETE("maintenance-schedules/{scheduleId}")
    suspend fun deleteMaintenanceSchedule(
        @Path("scheduleId") scheduleId: String
    ): Response<ApiEnvelope<Unit>>
}
