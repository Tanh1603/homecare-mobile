package com.tanh.homecare_mobile.feature.customer.review

import com.tanh.homecare_mobile.core.network.HomeCareApiClient

class ReviewRepository(
    private val api: ReviewApiService = HomeCareApiClient.createService()
) {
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
        comment: String?
    ): Result<ReviewDto> = runCatching {
        val response = api.updateServiceReview(
            reviewId = reviewId,
            request = UpdateReviewRequest(rating = rating, comment = comment)
        )
        val body = response.body()
        if (!response.isSuccessful || body == null || body.success != true || body.data == null) {
            throw IllegalStateException(body?.message ?: "Cập nhật đánh giá thất bại (${response.code()})")
        }
        body.data
    }

    suspend fun deleteServiceReview(reviewId: String): Result<Unit> = runCatching {
        val response = api.deleteServiceReview(reviewId)
        if (!response.isSuccessful) {
            throw IllegalStateException("Xóa đánh giá thất bại (${response.code()})")
        }
    }
}
