package com.tanh.homecare_mobile.feature.customer.review

import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto
import org.junit.Assert.assertEquals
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
}
