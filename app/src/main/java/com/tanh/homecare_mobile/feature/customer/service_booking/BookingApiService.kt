package com.tanh.homecare_mobile.feature.customer.service_booking

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface BookingApiService {

    @GET("services")
    suspend fun listServices(
        @Query("category") category: String? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 50
    ): Response<ApiEnvelope<PageResponse<ServiceOfferingDto>>>

    @GET("providers/{providerId}")
    suspend fun getProvider(
        @Path("providerId") providerId: String
    ): Response<ApiEnvelope<ProviderDto>>

    @POST("bookings")
    suspend fun createBooking(
        @Body request: CreateBookingRequest
    ): Response<ApiEnvelope<BookingDto>>

    @GET("bookings")
    suspend fun listBookings(
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<BookingDto>>>

    @GET("bookings/{bookingId}")
    suspend fun getBooking(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<BookingDto>>
}
