package com.tanh.homecare_mobile.feature.customer.review

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ReviewRepositoryTest {

    private class FakeReviewApiService : ReviewApiService {
        var existing: ReviewDto? = null
        var deletedId: String? = null
        var updatedRequest: UpdateReviewRequest? = null
        var lastIfMatch: String? = null
        var eligibilityDto = ServiceReviewEligibilityDto(
            eligible = true,
            reasonCode = "ELIGIBLE"
        )

        override suspend fun getServiceReviewEligibility(bookingId: String): Response<ApiEnvelope<ServiceReviewEligibilityDto>> =
            Response.success(ApiEnvelope(success = true, code = 200, message = "OK", data = eligibilityDto))

        override suspend fun createServiceReview(request: CreateServiceReviewRequest): Response<ApiEnvelope<ReviewDto>> {
            val dto = ReviewDto(
                id = "rev-1",
                authorName = "Nguyen Van A",
                rating = request.rating,
                comment = request.comment,
                status = "PUBLISHED",
                editCount = 0,
                version = 3L
            )
            existing = dto
            return Response.success(ApiEnvelope(success = true, code = 201, message = "Created", data = dto))
        }

        override suspend fun updateServiceReview(
            reviewId: String,
            request: UpdateReviewRequest,
            ifMatch: String?
        ): Response<ApiEnvelope<ReviewDto>> {
            updatedRequest = request
            lastIfMatch = ifMatch
            val dto = ReviewDto(
                id = reviewId,
                authorName = "Nguyen Van A",
                rating = request.rating ?: 5,
                comment = request.comment ?: "",
                status = "PUBLISHED",
                editCount = 1,
                version = 4L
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

        override suspend fun deleteServiceReview(reviewId: String, ifMatch: String?): Response<Unit> {
            deletedId = reviewId
            lastIfMatch = ifMatch
            existing = null
            return Response.success(204, Unit)
        }

        override suspend fun listProviderReviews(providerId: String, rating: Int?, page: Int, size: Int): Response<ApiEnvelope<PageResponse<ReviewDto>>> =
            error("unused")

        override suspend fun getProviderReviewSummary(providerId: String): Response<ApiEnvelope<RatingSummaryDto>> =
            error("unused")

        override suspend fun createProductReview(productId: String, request: CreateProductReviewRequest): Response<ApiEnvelope<ReviewDto>> =
            error("unused")

        override suspend fun listProductReviews(productId: String, rating: Int?, page: Int, size: Int): Response<ApiEnvelope<PageResponse<ReviewDto>>> =
            error("unused")

        override suspend fun getProductReviewSummary(productId: String): Response<ApiEnvelope<RatingSummaryDto>> =
            error("unused")

        override suspend fun updateProductReview(productId: String, reviewId: String, request: UpdateReviewRequest): Response<ApiEnvelope<ReviewDto>> =
            error("unused")

        override suspend fun deleteProductReview(productId: String, reviewId: String): Response<Unit> =
            error("unused")
    }

    @Test
    fun `getServiceReviewEligibility returns D-31 eligibility state and existing review`() = runTest {
        val fake = FakeReviewApiService()
        val repo = ReviewRepository(fake)

        val eligible = repo.getServiceReviewEligibility("booking-1")
        assertTrue(eligible.isSuccess)
        assertTrue(eligible.getOrNull()?.eligible == true)
        assertEquals("ELIGIBLE", eligible.getOrNull()?.reasonCode)

        fake.eligibilityDto = ServiceReviewEligibilityDto(
            eligible = false,
            reasonCode = "PERMANENTLY_DELETED"
        )
        val deleted = repo.getServiceReviewEligibility("booking-1")
        assertTrue(deleted.isSuccess)
        assertFalse(deleted.getOrNull()?.eligible == true)
        assertEquals("PERMANENTLY_DELETED", deleted.getOrNull()?.reasonCode)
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
    fun `update sends If-Match ETag and delete service review succeeds`() = runTest {
        val fake = FakeReviewApiService()
        val repo = ReviewRepository(fake)
        val created = repo.createServiceReview("booking-1", 4, "Ổn").getOrThrow()

        val updated = repo.updateServiceReview("rev-1", 5, "Rất tốt", created.version)
        assertTrue(updated.isSuccess)
        assertEquals(5, updated.getOrNull()?.rating)
        assertEquals(1, updated.getOrNull()?.editCount)
        assertEquals("Rất tốt", fake.updatedRequest?.comment)
        assertEquals("\"v3\"", fake.lastIfMatch)

        val deleted = repo.deleteServiceReview("rev-1", updated.getOrNull()?.version)
        assertTrue(deleted.isSuccess)
        assertEquals("rev-1", fake.deletedId)
        assertEquals("\"v4\"", fake.lastIfMatch)
        assertNull(repo.getServiceReviewByBooking("booking-1").getOrNull())
    }
}
