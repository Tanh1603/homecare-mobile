package com.tanh.homecare_mobile.feature.customer.review

import com.tanh.homecare_mobile.core.network.PageResponse
import com.tanh.homecare_mobile.core.network.Pagination
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto
import com.tanh.homecare_mobile.ui.components.HcReviewSectionState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH

class ReviewApiContractTest {

    @Test
    fun productReviewPatchAndDeleteMatchBackendRoutes() {
        val patchMethod = ReviewApiService::class.java.methods.first { it.name == "updateProductReview" }
        val deleteMethod = ReviewApiService::class.java.methods.first { it.name == "deleteProductReview" }
        val providerSummary = ReviewApiService::class.java.methods.first { it.name == "getProviderReviewSummary" }
        val productSummary = ReviewApiService::class.java.methods.first { it.name == "getProductReviewSummary" }

        assertEquals(
            "products/{productId}/reviews/{reviewId}",
            patchMethod.getAnnotation(PATCH::class.java)?.value
        )
        assertEquals(
            "products/{productId}/reviews/{reviewId}",
            deleteMethod.getAnnotation(DELETE::class.java)?.value
        )
        assertEquals(
            "providers/{providerId}/service-reviews/summary",
            providerSummary.getAnnotation(GET::class.java)?.value
        )
        assertEquals(
            "products/{productId}/reviews/summary",
            productSummary.getAnnotation(GET::class.java)?.value
        )
    }

    @Test
    fun providerAndProductDefaultsNeverFabricatePositiveRatings() {
        val provider = ProviderDto(id = "p-1", name = "Test Provider")
        assertEquals(0.0, provider.ratingAvg, 0.001)
        assertEquals(0, provider.reviewCount)

        val product = ProductDto(id = "prod-1", merchantId = "m-1", name = "Remote", category = "AC")
        assertEquals(0, product.reviewCount)
        assertTrue(product.ratingAvg == null || product.ratingAvg == 0.0)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun reviewSectionStateRetriesFailedLoadMoreWithoutSkippingPageAndSeparatesSummaryError() = runTest {
        var summaryAttempts = 0
        val requestedPages = mutableListOf<Int>()
        var failPageTwoOnce = true

        val state = HcReviewSectionState(
            scope = this,
            fetchSummary = {
                summaryAttempts++
                if (summaryAttempts == 1) Result.failure(IllegalStateException("summary timeout"))
                else Result.success(RatingSummaryDto(ratingAvg = 4.5, reviewCount = 2))
            },
            fetchPage = { page ->
                requestedPages.add(page)
                when {
                    page == 1 -> Result.success(
                        PageResponse(
                            items = listOf(ReviewDto(id = "r1", rating = 5, comment = "Page 1")),
                            pagination = Pagination(page = 1, size = 1, totalItems = 2, totalPages = 2)
                        )
                    )
                    page == 2 && failPageTwoOnce -> {
                        failPageTwoOnce = false
                        Result.failure(IllegalStateException("page 2 network error"))
                    }
                    else -> Result.success(
                        PageResponse(
                            items = listOf(ReviewDto(id = "r2", rating = 4, comment = "Page 2")),
                            pagination = Pagination(page = 2, size = 1, totalItems = 2, totalPages = 2)
                        )
                    )
                }
            }
        )

        state.loadInitial()
        advanceUntilIdle()
        assertNotNull(state.summaryError)
        assertEquals(1, state.reviews.size)
        assertEquals(1, state.lastLoadedPage)
        assertTrue(state.hasMore)

        // Retry summary independently
        state.retrySummary()
        advanceUntilIdle()
        assertNull(state.summaryError)
        assertEquals(2, state.summary?.reviewCount)

        // First loadMore fails on page 2 -> lastLoadedPage stays 1, loadMoreError set
        state.loadMore()
        advanceUntilIdle()
        assertEquals(1, state.lastLoadedPage)
        assertNotNull(state.loadMoreError)

        // Retry loadMore requests page 2 again (NOT page 3)
        state.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(1, 2, 2), requestedPages)
        assertEquals(2, state.lastLoadedPage)
        assertEquals(2, state.reviews.size)
        assertNull(state.loadMoreError)
    }
}
