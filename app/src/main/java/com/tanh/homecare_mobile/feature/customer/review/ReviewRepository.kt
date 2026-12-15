package com.tanh.homecare_mobile.feature.customer.review

import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.core.network.PageResponse

class ReviewRepository(
    private val api: ReviewApiService = HomeCareApiClient.createService()
) {
    suspend fun getServiceReviewEligibility(bookingId: String): Result<ServiceReviewEligibilityDto> = runCatching {
        val response = api.getServiceReviewEligibility(bookingId)
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Không thể kiểm tra điều kiện đánh giá (${response.code()})")
        }
        body.data
    }

    suspend fun getServiceReviewByBooking(bookingId: String): Result<ReviewDto?> = runCatching {
        val response = api.getServiceReviewByBooking(bookingId)
        if (response.code() == 404) {
            return@runCatching null
        }
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true) {
            throw IllegalStateException(body?.message ?: "Không thể tải đánh giá (${response.code()})")
        }
        body.data
    }

    suspend fun createServiceReview(
        bookingId: String,
        rating: Int,
        comment: String
    ): Result<ReviewDto> = runCatching {
        val response = api.createServiceReview(
            CreateServiceReviewRequest(bookingId = bookingId, rating = rating, comment = comment)
        )
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Gửi đánh giá thất bại (${response.code()})")
        }
        body.data
    }

    suspend fun updateServiceReview(
        reviewId: String,
        rating: Int?,
        comment: String?,
        version: Long? = null
    ): Result<ReviewDto> = runCatching {
        val ifMatchHeader = "\"v${version ?: 0L}\""
        val response = api.updateServiceReview(
            reviewId = reviewId,
            request = UpdateReviewRequest(rating = rating, comment = comment),
            ifMatch = ifMatchHeader
        )
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Cập nhật đánh giá thất bại (${response.code()})")
        }
        body.data
    }

    suspend fun deleteServiceReview(reviewId: String, version: Long? = null): Result<Unit> = runCatching {
        val ifMatchHeader = "\"v${version ?: 0L}\""
        val response = api.deleteServiceReview(reviewId, ifMatch = ifMatchHeader)
        if (!response.isSuccessful) {
            throw IllegalStateException("Xóa đánh giá thất bại (${response.code()})")
        }
    }

    suspend fun listProviderReviews(
        providerId: String,
        rating: Int? = null,
        page: Int = 1,
        size: Int = 10
    ): Result<PageResponse<ReviewDto>> = runCatching {
        val response = api.listProviderReviews(providerId = providerId, rating = rating, page = page, size = size)
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Không tải được danh sách đánh giá (${response.code()})")
        }
        body.data
    }

    suspend fun getProviderReviewSummary(providerId: String): Result<RatingSummaryDto> = runCatching {
        val response = api.getProviderReviewSummary(providerId)
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Không tải được tổng hợp đánh giá (${response.code()})")
        }
        body.data
    }

    suspend fun listProductReviews(
        productId: String,
        rating: Int? = null,
        page: Int = 1,
        size: Int = 10
    ): Result<PageResponse<ReviewDto>> = runCatching {
        val response = api.listProductReviews(productId = productId, rating = rating, page = page, size = size)
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Không tải được đánh giá sản phẩm (${response.code()})")
        }
        body.data
    }

    suspend fun getProductReviewSummary(productId: String): Result<RatingSummaryDto> = runCatching {
        val response = api.getProductReviewSummary(productId)
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Không tải được tổng hợp đánh giá sản phẩm (${response.code()})")
        }
        body.data
    }

    suspend fun createProductReview(
        productId: String,
        orderLineId: String,
        rating: Int,
        comment: String
    ): Result<ReviewDto> = runCatching {
        val response = api.createProductReview(
            productId = productId,
            request = CreateProductReviewRequest(orderLineId = orderLineId, rating = rating, comment = comment)
        )
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Gửi đánh giá sản phẩm thất bại (${response.code()})")
        }
        body.data
    }

    suspend fun updateProductReview(
        productId: String,
        reviewId: String,
        rating: Int?,
        comment: String?
    ): Result<ReviewDto> = runCatching {
        val response = api.updateProductReview(
            productId = productId,
            reviewId = reviewId,
            request = UpdateReviewRequest(rating = rating, comment = comment)
        )
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Cập nhật đánh giá sản phẩm thất bại (${response.code()})")
        }
        body.data
    }

    suspend fun deleteProductReview(productId: String, reviewId: String): Result<Unit> = runCatching {
        val response = api.deleteProductReview(productId = productId, reviewId = reviewId)
        if (!response.isSuccessful) {
            throw IllegalStateException("Xóa đánh giá sản phẩm thất bại (${response.code()})")
        }
    }
}
