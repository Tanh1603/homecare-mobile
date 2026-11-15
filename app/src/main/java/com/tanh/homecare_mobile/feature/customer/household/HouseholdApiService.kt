package com.tanh.homecare_mobile.feature.customer.household

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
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

    @GET("devices")
    suspend fun listDevices(
        @Query("householdId") householdId: String? = null,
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

    @PATCH("devices/{deviceId}")
    suspend fun updateDevice(
        @Path("deviceId") deviceId: String,
        @Body request: UpdateDeviceRequest
    ): Response<ApiEnvelope<DeviceDto>>

    @DELETE("devices/{deviceId}")
    suspend fun deleteDevice(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<Unit>>

    @GET("devices/{deviceId}/warranties")
    suspend fun getDeviceWarranties(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<List<WarrantyDto>>>

    @POST("devices/{deviceId}/warranties")
    suspend fun createWarranty(
        @Path("deviceId") deviceId: String,
        @Body request: CreateWarrantyRequest
    ): Response<ApiEnvelope<WarrantyDto>>

    @PATCH("devices/{deviceId}/warranties/{warrantyId}")
    suspend fun updateWarranty(
        @Path("deviceId") deviceId: String,
        @Path("warrantyId") warrantyId: String,
        @Body request: UpdateWarrantyRequest
    ): Response<ApiEnvelope<WarrantyDto>>

    @DELETE("devices/{deviceId}/warranties/{warrantyId}")
    suspend fun deleteWarranty(
        @Path("deviceId") deviceId: String,
        @Path("warrantyId") warrantyId: String
    ): Response<ApiEnvelope<Unit>>

    @GET("devices/{deviceId}/care-history")
    suspend fun getDeviceCareRecords(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<List<CareRecordDto>>>

    @POST("devices/{deviceId}/care-history")
    suspend fun createCareRecord(
        @Path("deviceId") deviceId: String,
        @Body request: CreateCareRecordRequest
    ): Response<ApiEnvelope<CareRecordDto>>

    @PATCH("devices/{deviceId}/care-history/{recordId}")
    suspend fun updateCareRecord(
        @Path("deviceId") deviceId: String,
        @Path("recordId") recordId: String,
        @Body request: UpdateCareRecordRequest
    ): Response<ApiEnvelope<CareRecordDto>>

    @DELETE("devices/{deviceId}/care-history/{recordId}")
    suspend fun deleteCareRecord(
        @Path("deviceId") deviceId: String,
        @Path("recordId") recordId: String
    ): Response<ApiEnvelope<Unit>>

    @GET("devices/{deviceId}/maintenance-schedules")
    suspend fun getDeviceMaintenanceSchedules(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<List<MaintenanceScheduleDto>>>

    @POST("devices/{deviceId}/maintenance-schedules")
    suspend fun createMaintenanceSchedule(
        @Path("deviceId") deviceId: String,
        @Body request: CreateMaintenanceScheduleRequest
    ): Response<ApiEnvelope<MaintenanceScheduleDto>>

    @PATCH("devices/{deviceId}/maintenance-schedules/{scheduleId}")
    suspend fun updateMaintenanceSchedule(
        @Path("deviceId") deviceId: String,
        @Path("scheduleId") scheduleId: String,
        @Body request: UpdateMaintenanceScheduleRequest
    ): Response<ApiEnvelope<MaintenanceScheduleDto>>

    @DELETE("devices/{deviceId}/maintenance-schedules/{scheduleId}")
    suspend fun deleteMaintenanceSchedule(
        @Path("deviceId") deviceId: String,
        @Path("scheduleId") scheduleId: String
    ): Response<ApiEnvelope<Unit>>
}
