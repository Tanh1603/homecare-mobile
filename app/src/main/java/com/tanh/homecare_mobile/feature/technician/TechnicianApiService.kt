package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingHistoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.IssueMediaUrlDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.WorkEvidenceDto
import com.tanh.homecare_mobile.feature.customer.service_booking.WorkUpdateDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface TechnicianApiService {

    @GET("bookings/{bookingId}/issue-media/{mediaId}/url")
    suspend fun getBookingIssueMediaUrl(
        @Path("bookingId") bookingId: String,
        @Path("mediaId") mediaId: String
    ): Response<ApiEnvelope<IssueMediaUrlDto>>

    @GET("bookings")
    suspend fun listAssignedBookings(
        @Query("status") status: String? = "ASSIGNED",
        @Query("scope") scope: String = "TECHNICIAN",
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 50
    ): Response<ApiEnvelope<PageResponse<BookingDto>>>

    @GET("bookings/{bookingId}")
    suspend fun getBooking(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/work-updates")
    suspend fun createWorkUpdate(
        @Path("bookingId") bookingId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: TechWorkUpdateRequest,
        @Header("If-Match") ifMatch: String? = null
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/offer-accept")
    suspend fun acceptJobOffer(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: TechOfferDecisionRequest = TechOfferDecisionRequest()
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/offer-decline")
    suspend fun declineJobOffer(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: TechOfferDecisionRequest = TechOfferDecisionRequest()
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/complete")
    suspend fun submitCompletion(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: TechSubmitCompletionRequest
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/waiting-for-parts")
    suspend fun markWaitingForParts(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: TechWaitingForPartsRequest
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/resume-from-parts")
    suspend fun resumeFromWaitingForParts(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: TechResumeFromPartsRequest = TechResumeFromPartsRequest()
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/customer-no-show")
    suspend fun reportCustomerNoShow(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: TechCustomerNoShowRequest
    ): Response<ApiEnvelope<BookingDto>>

    @Multipart
    @POST("bookings/{bookingId}/work-evidence")
    suspend fun uploadWorkEvidence(
        @Path("bookingId") bookingId: String,
        @Part file: MultipartBody.Part
    ): Response<ApiEnvelope<WorkEvidenceDto>>

    @GET("technicians/me")
    suspend fun getMyProfile(): Response<ApiEnvelope<TechnicianProfileDto>>

    @PATCH("technicians/me/online-status")
    suspend fun updateMyOnlineStatus(
        @Body request: UpdateOnlineStatusRequest
    ): Response<ApiEnvelope<TechnicianProfileDto>>

    @GET("technicians/me/calendar")
    suspend fun getMyCalendar(
        @Query("from") from: String,
        @Query("to") to: String
    ): Response<ApiEnvelope<TechnicianCalendarDto>>

    @POST("technicians/me/schedule-requests")
    suspend fun submitMyScheduleRequest(
        @Body request: CreateScheduleChangeRequestDto
    ): Response<ApiEnvelope<ScheduleChangeRequestDto>>

    @GET("technicians/me/schedule-requests")
    suspend fun listMyScheduleRequests(
        @Query("status") status: String? = null
    ): Response<ApiEnvelope<List<ScheduleChangeRequestDto>>>

    @DELETE("technicians/me/schedule-requests/{requestId}")
    suspend fun cancelMyScheduleRequest(
        @Path("requestId") requestId: String
    ): Response<ApiEnvelope<ScheduleChangeRequestDto>>

    @GET("service-categories")
    suspend fun listServiceCategories(): Response<ApiEnvelope<List<ServiceCategoryDto>>>

    @GET("technicians")
    suspend fun listTechnicians(
        @Query("providerId") providerId: String? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 100
    ): Response<ApiEnvelope<PageResponse<TechnicianProfileDto>>>

    @GET("technicians/{technicianId}")
    suspend fun getTechnicianProfile(
        @Path("technicianId") technicianId: String
    ): Response<ApiEnvelope<TechnicianProfileDto>>

    @POST("bookings/{bookingId}/parts-requests")
    suspend fun createPartsRequest(
        @Path("bookingId") bookingId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreatePartsRequestInput
    ): Response<ApiEnvelope<PartsRequestDto>>

    @GET("bookings/{bookingId}/parts-requests")
    suspend fun listPartsRequests(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<List<PartsRequestDto>>>

    @POST("bookings/{bookingId}/parts-requests/{requestId}/refuse-customer-part")
    suspend fun refuseCustomerPart(
        @Path("bookingId") bookingId: String,
        @Path("requestId") requestId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: RefuseCustomerPartRequest
    ): Response<ApiEnvelope<PartsRequestDto>>

    @POST("bookings/{bookingId}/parts-usage")
    suspend fun recordPartsUsage(
        @Path("bookingId") bookingId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: RecordPartsUsageRequest
    ): Response<ApiEnvelope<PartsUsageDto>>

    @GET("bookings/{bookingId}/parts-usage")
    suspend fun listPartsUsage(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<List<PartsUsageDto>>>

    @GET("technicians/me/credentials")
    suspend fun getMyCredentials(): Response<ApiEnvelope<List<TechCredentialDto>>>

    @GET("technicians/me/eligibility")
    suspend fun getMyEligibility(): Response<ApiEnvelope<List<TechCategoryEligibilityDto>>>

    @POST("technicians/me/credentials/{credentialTypeId}")
    suspend fun submitMyCredential(
        @Path("credentialTypeId") credentialTypeId: String,
        @Body request: UpsertTechCredentialRequest
    ): Response<ApiEnvelope<TechCredentialDto>>

    @DELETE("technicians/me/credentials/{credentialId}")
    suspend fun deleteMyCredential(
        @Path("credentialId") credentialId: String
    ): Response<Unit>

    @GET("technicians/me/credentials/evidence/read-url")
    suspend fun getMyCredentialEvidenceReadUrl(
        @Query("mediaId") mediaId: String? = null,
        @Query("objectKey") objectKey: String? = null
    ): Response<ApiEnvelope<EvidenceReadUrlDto>>
}
