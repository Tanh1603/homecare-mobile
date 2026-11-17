package com.tanh.homecare_mobile.feature.customer.review

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ReviewRepositoryTest {

    private class FakeReviewApiService : ReviewApiService {
        var existing: ReviewDto? = null
        var deletedId: String? = null
        var updatedRequest: UpdateReviewRequest? = null

        override suspend fun createServiceReview(request: CreateServiceReviewRequest): Response<ApiEnvelope<ReviewDto>> {
            val dto = ReviewDto(
                id = "rev-1",
                authorName = "Nguyen Van A",
                rating = request.rating,
                comment = request.comment,
                status = "PUBLISHED"
            )
            existing = dto
            return Response.success(ApiEnvelope(success = true, code = 201, message = "Created", data = dto))
        }

        override suspend fun updateServiceReview(
            reviewId: String,
            request: UpdateReviewRequest
        ): Response<ApiEnvelope<ReviewDto>> {
            updatedRequest = request
            val dto = ReviewDto(
                id = reviewId,
                authorName = "Nguyen Van A",
                rating = request.rating ?: 5,
                comment = request.comment ?: "",
                status = "PUBLISHED"
            )
            existing = dto
            return Response.success(ApiEnvelope(success = true, code = 200, message = "Updated", data = dto))
        }

        override suspend fun getServiceReviewByBooking(bookingId: String): Response<ApiEnvelope<ReviewDto>> {
            val current = existing
            return if (current == null) {
                Response.error(404, """{"success":false,"code":404,"message":"Not found"}""".toResponseBody("application/json".toMediaType()))
            } else {
                Response.success(ApiEnvelope(success = true, code = 200, message = "Retrieved", data = current))
            }
        }

        override suspend fun deleteServiceReview(reviewId: String): Response<Unit> {
            deletedId = reviewId
            existing = null
            return Response.success(204, Unit)
        }

        override suspend fun listProviderReviews(providerId: String, page: Int, size: Int): Response<ApiEnvelope<PageResponse<ReviewDto>>> =
            error("unused")

        override suspend fun createProductReview(productId: String, request: CreateProductReviewRequest): Response<ApiEnvelope<ReviewDto>> =
            error("unused")

        override suspend fun listProductReviews(productId: String, page: Int, size: Int): Response<ApiEnvelope<PageResponse<ReviewDto>>> =
            error("unused")

        override suspend fun updateProductReview(reviewId: String, request: UpdateReviewRequest): Response<ApiEnvelope<ReviewDto>> =
            error("unused")

        override suspend fun deleteProductReview(reviewId: String): Response<Unit> =
            error("unused")
    }

    @Test
    fun `getServiceReviewByBooking returns null on 404 and dto when present`() = runTest {
        val fake = FakeReviewApiService()
        val repo = ReviewRepository(fake)

        val empty = repo.getServiceReviewByBooking("booking-1")
        assertTrue(empty.isSuccess)
        assertNull(empty.getOrNull())

        val created = repo.createServiceReview("booking-1", 5, "Tốt")
        assertTrue(created.isSuccess)
        assertEquals("Nguyen Van A", created.getOrNull()?.authorName)

        val fetched = repo.getServiceReviewByBooking("booking-1")
        assertTrue(fetched.isSuccess)
        assertEquals("rev-1", fetched.getOrNull()?.id)
    }

    @Test
    fun `update and delete service review succeed`() = runTest {
        val fake = FakeReviewApiService()
        val repo = ReviewRepository(fake)
        repo.createServiceReview("booking-1", 4, "Ổn")

        val updated = repo.updateServiceReview("rev-1", 5, "Rất tốt")
        assertTrue(updated.isSuccess)
        assertEquals(5, updated.getOrNull()?.rating)
        assertEquals("Rất tốt", fake.updatedRequest?.comment)

        val deleted = repo.deleteServiceReview("rev-1")
        assertTrue(deleted.isSuccess)
        assertEquals("rev-1", fake.deletedId)
        assertNull(repo.getServiceReviewByBooking("booking-1").getOrNull())
    }
}
