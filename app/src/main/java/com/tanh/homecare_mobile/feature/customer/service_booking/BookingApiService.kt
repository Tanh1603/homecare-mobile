package com.tanh.homecare_mobile.feature.customer.service_booking

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import com.tanh.homecare_mobile.feature.technician.TechnicianProfileDto
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

@Serializable
data class LinkDeviceRequest(
    val deviceId: String
)

interface BookingApiService {

    @GET("services")
    suspend fun listServices(
        @Query("category") category: String? = null,
        @Query("providerId") providerId: String? = null,
        @Query("q") q: String? = null,
        @Query("priceType") priceType: String? = null,
        @Query("minPrice") minPrice: Long? = null,
        @Query("maxPrice") maxPrice: Long? = null,
        @Query("provinceCode") provinceCode: String? = null,
        @Query("wardCode") wardCode: String? = null,
        @Query("minRating") minRating: Double? = null,
        @Query("sort") sort: String? = null,
        @QueryMap attrFilters: Map<String, String> = emptyMap(),
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 50
    ): Response<ApiEnvelope<PageResponse<ServiceOfferingDto>>>

    @GET("service-categories/{code}/fields")
    suspend fun listCategoryFields(
        @Path("code") categoryCode: String
    ): Response<ApiEnvelope<List<ServiceCategoryFieldDto>>>

    @GET("services/{serviceId}")
    suspend fun getService(
        @Path("serviceId") serviceId: String
    ): Response<ApiEnvelope<ServiceOfferingDto>>

    @GET("services/{serviceId}/availability")
    suspend fun getServiceAvailability(
        @Path("serviceId") serviceId: String,
        @Query("date") date: String? = null,
        @Query("startsAt") startsAt: String? = null,
        @Query("endsAt") endsAt: String? = null,
        @Query("provinceCode") provinceCode: String? = null,
        @Query("wardCode") wardCode: String? = null
    ): Response<ApiEnvelope<ServiceAvailabilityDto>>

    @GET("providers")
    suspend fun listProviders(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<ProviderDto>>>

    @GET("providers/{providerId}")
    suspend fun getProvider(
        @Path("providerId") providerId: String
    ): Response<ApiEnvelope<ProviderDto>>

    @GET("technicians")
    suspend fun listTechnicians(
        @Query("providerId") providerId: String? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<TechnicianProfileDto>>>

    @POST("bookings/availability-preview")
    suspend fun previewAvailability(
        @Body request: AvailabilityPreviewRequest
    ): Response<ApiEnvelope<AvailabilityPreviewDto>>

    @POST("bookings")
    suspend fun createBooking(
        @Body request: CreateBookingRequest,
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<ApiEnvelope<BookingDto>>

    @GET("bookings/{bookingId}/issue-media/{mediaId}/url")
    suspend fun getBookingIssueMediaUrl(
        @Path("bookingId") bookingId: String,
        @Path("mediaId") mediaId: String
    ): Response<ApiEnvelope<IssueMediaUrlDto>>

    @GET("bookings")
    suspend fun listBookings(
        @Query("status") status: String? = null,
        @Query("scope") scope: String = "CUSTOMER",
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<BookingDto>>>

    @GET("bookings/{bookingId}")
    suspend fun getBooking(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/cancel")
    suspend fun cancelBooking(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: CancelBookingRequest = CancelBookingRequest()
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/work-updates/{updateId}/approve-extra-cost")
    suspend fun approveExtraCost(
        @Path("bookingId") bookingId: String,
        @Path("updateId") updateId: String,
        @Header("If-Match") ifMatch: String?,
        @Body request: ApproveExtraCostRequest
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/link-device")
    suspend fun linkDevice(
        @Path("bookingId") bookingId: String,
        @Body request: LinkDeviceRequest
    ): Response<ApiEnvelope<BookingDto>>

    @POST("service-requests")
    suspend fun createServiceRequest(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateServiceRequestInput
    ): Response<ApiEnvelope<ServiceRequestDto>>

    @GET("service-requests")
    suspend fun listServiceRequests(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<ServiceRequestDto>>>

    @GET("service-requests/{requestId}")
    suspend fun getServiceRequest(
        @Path("requestId") requestId: String
    ): Response<ApiEnvelope<ServiceRequestDto>>

    @GET("service-requests/{requestId}/issue-media/{mediaId}/url")
    suspend fun getServiceRequestIssueMediaUrl(
        @Path("requestId") requestId: String,
        @Path("mediaId") mediaId: String
    ): Response<ApiEnvelope<IssueMediaUrlDto>>

    @GET("service-requests/{requestId}/quotations")
    suspend fun listQuotations(
        @Path("requestId") requestId: String
    ): Response<ApiEnvelope<List<QuotationDto>>>

    @POST("service-requests/{requestId}/quotations/{quoteId}/accept")
    suspend fun acceptQuotation(
        @Path("requestId") requestId: String,
        @Path("quoteId") quoteId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: AcceptQuotationRequest
    ): Response<ApiEnvelope<QuotationDto>>

    @POST("service-requests/{requestId}/quotations/{quoteId}/reject")
    suspend fun rejectQuotation(
        @Path("requestId") requestId: String,
        @Path("quoteId") quoteId: String,
        @Body request: RejectQuotationRequest
    ): Response<ApiEnvelope<QuotationDto>>

    @POST("service-requests/{requestId}/fallback-provider")
    suspend fun selectFallbackProvider(
        @Path("requestId") requestId: String,
        @Body request: SelectFallbackProviderRequest
    ): Response<ApiEnvelope<ServiceRequestDto>>

    @POST("service-requests/{requestId}/cancel")
    suspend fun cancelServiceRequest(
        @Path("requestId") requestId: String,
        @Body request: CancelServiceRequestRequest
    ): Response<ApiEnvelope<ServiceRequestDto>>

    @POST("bookings/{bookingId}/reschedule-request")
    suspend fun requestReschedule(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String?,
        @Body request: RescheduleBookingRequest
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/free-reschedule")
    suspend fun freeReschedule(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String?,
        @Body request: FreeRescheduleRequest
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/reschedule-confirm")
    suspend fun confirmReschedule(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String?,
        @Body request: ConfirmRescheduleRequest
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/report-no-show")
    suspend fun reportTechnicianNoShow(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Body request: ReportNoShowRequest
    ): Response<ApiEnvelope<BookingDto>>

    @GET("bookings/{bookingId}/revised-quotations")
    suspend fun listRevisedQuotations(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<List<QuotationDto>>>

    @POST("bookings/{bookingId}/revised-quotations/{quoteId}/accept")
    suspend fun acceptRevisedQuotation(
        @Path("bookingId") bookingId: String,
        @Path("quoteId") quoteId: String,
        @Body request: AcceptQuotationRequest
    ): Response<ApiEnvelope<QuotationDto>>

    @POST("bookings/{bookingId}/revised-quotations/{quoteId}/reject")
    suspend fun rejectRevisedQuotation(
        @Path("bookingId") bookingId: String,
        @Path("quoteId") quoteId: String,
        @Body request: RejectQuotationRequest
    ): Response<ApiEnvelope<QuotationDto>>

    @POST("bookings/{bookingId}/accept")
    suspend fun acceptBooking(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Header("Idempotency-Key") idempotencyKey: String? = null,
        @Body request: AcceptBookingRequest = AcceptBookingRequest()
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/request-revision")
    suspend fun requestRevision(
        @Path("bookingId") bookingId: String,
        @Header("If-Match") ifMatch: String? = null,
        @Header("Idempotency-Key") idempotencyKey: String? = null,
        @Body request: RequestRevisionRequest
    ): Response<ApiEnvelope<BookingDto>>

    @POST("bookings/{bookingId}/disputes")
    suspend fun openDispute(
        @Path("bookingId") bookingId: String,
        @Header("Idempotency-Key") idempotencyKey: String? = null,
        @Body request: OpenDisputeRequest
    ): Response<ApiEnvelope<DisputeDto>>

    @GET("disputes")
    suspend fun listDisputes(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<DisputeDto>>>

    @GET("service-categories")
    suspend fun listServiceCategories(): Response<ApiEnvelope<List<ServiceCategoryDto>>>

    @GET("bookings/{bookingId}/payments")
    suspend fun getBookingPayments(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<BookingPaymentSummaryDto>>

    @GET("bookings/{bookingId}/warranty-snapshots")
    suspend fun getBookingWarrantySnapshots(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<BookingWarrantySnapshotsDto>>

    @GET("bookings/{bookingId}/parts-usage")
    suspend fun listPartsUsage(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<List<BookingPartsUsageDto>>>

    @GET("warranty-claims")
    suspend fun listWarrantyClaims(
        @Query("bookingId") bookingId: String,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 50
    ): Response<ApiEnvelope<PageResponse<WarrantyClaimDto>>>

    @POST("warranty-claims")
    suspend fun submitWarrantyClaim(
        @Header("Idempotency-Key") idempotencyKey: String? = null,
        @Body request: SubmitWarrantyClaimRequest
    ): Response<ApiEnvelope<WarrantyClaimDto>>
}
