package com.tanh.homecare_mobile.feature.customer.household

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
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

    @GET("devices/{deviceId}/warranties")
    suspend fun getDeviceWarranties(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<List<WarrantyDto>>>

    @GET("devices/{deviceId}/care-history")
    suspend fun getDeviceCareRecords(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<List<CareRecordDto>>>

    @GET("devices/{deviceId}/maintenance-schedules")
    suspend fun getDeviceMaintenanceSchedules(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<List<MaintenanceScheduleDto>>>
}
