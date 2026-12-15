package com.tanh.homecare_mobile.feature.customer.review

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class ReviewDto(
    val id: String,
    val authorProfileId: String? = null,
    val authorName: String? = null,
    val targetType: String? = null,
    val sourceId: String? = null,
    val targetId: String? = null,
    val rating: Int,
    val comment: String = "",
    val status: String = "PUBLISHED",
    val verified: Boolean = true,
    val editCount: Int = 0,
    val editedAt: String? = null,
    val editableUntil: String? = null,
    val version: Long? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class RatingSummaryDto(
    val targetType: String? = null,
    val targetId: String? = null,
    val ratingAvg: Double = 0.0,
    val reviewCount: Int = 0,
    val distribution: Map<String, Long> = emptyMap()
)

@Serializable
data class ServiceReviewEligibilityDto(
    val eligible: Boolean,
    val reasonCode: String,
    val acceptedAt: String? = null,
    val reviewDeadlineAt: String? = null,
    val existingReview: ReviewDto? = null
)

@Serializable
data class CreateServiceReviewRequest(
    val bookingId: String,
    val providerId: String? = null,
    val rating: Int,
    val comment: String
)

@Serializable
data class UpdateReviewRequest(
    val rating: Int? = null,
    val comment: String? = null
)

@Serializable
data class CreateProductReviewRequest(
    val orderLineId: String,
    val rating: Int,
    val comment: String
)

interface ReviewApiService {
    @GET("service-reviews/eligibility/{bookingId}")
    suspend fun getServiceReviewEligibility(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<ServiceReviewEligibilityDto>>

    @POST("service-reviews")
    suspend fun createServiceReview(
        @Body request: CreateServiceReviewRequest
    ): Response<ApiEnvelope<ReviewDto>>

    @PATCH("service-reviews/{reviewId}")
    suspend fun updateServiceReview(
        @Path("reviewId") reviewId: String,
        @Body request: UpdateReviewRequest,
        @Header("If-Match") ifMatch: String? = null
    ): Response<ApiEnvelope<ReviewDto>>

    @GET("service-reviews/by-booking/{bookingId}")
    suspend fun getServiceReviewByBooking(
        @Path("bookingId") bookingId: String
    ): Response<ApiEnvelope<ReviewDto>>

    @DELETE("service-reviews/{reviewId}")
    suspend fun deleteServiceReview(
        @Path("reviewId") reviewId: String,
        @Header("If-Match") ifMatch: String? = null
    ): Response<Unit>

    @GET("providers/{providerId}/service-reviews")
    suspend fun listProviderReviews(
        @Path("providerId") providerId: String,
        @Query("rating") rating: Int? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<ReviewDto>>>

    @GET("providers/{providerId}/service-reviews/summary")
    suspend fun getProviderReviewSummary(
        @Path("providerId") providerId: String
    ): Response<ApiEnvelope<RatingSummaryDto>>

    @POST("products/{productId}/reviews")
    suspend fun createProductReview(
        @Path("productId") productId: String,
        @Body request: CreateProductReviewRequest
    ): Response<ApiEnvelope<ReviewDto>>

    @GET("products/{productId}/reviews")
    suspend fun listProductReviews(
        @Path("productId") productId: String,
        @Query("rating") rating: Int? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<ReviewDto>>>

    @GET("products/{productId}/reviews/summary")
    suspend fun getProductReviewSummary(
        @Path("productId") productId: String
    ): Response<ApiEnvelope<RatingSummaryDto>>

    @PATCH("products/{productId}/reviews/{reviewId}")
    suspend fun updateProductReview(
        @Path("productId") productId: String,
        @Path("reviewId") reviewId: String,
        @Body request: UpdateReviewRequest
    ): Response<ApiEnvelope<ReviewDto>>

    @DELETE("products/{productId}/reviews/{reviewId}")
    suspend fun deleteProductReview(
        @Path("productId") productId: String,
        @Path("reviewId") reviewId: String
    ): Response<Unit>
}
