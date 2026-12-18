package com.tanh.homecare_mobile

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.tanh.homecare_mobile.feature.customer.commerce.*
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProductSearchUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun typingWaitsForSubmitAndRepeatedSubmitDoesNotFetchAgain() {
        val repo = SearchRepository()
        compose.setContent {
            MaterialTheme {
                ProductSearchCatalogScreen(repo, onNavigateBack = {}, onNavigateToProductDetail = {}, onAddToCart = {})
            }
        }
        compose.waitUntil { repo.queries.size == 1 }

        compose.onNode(hasSetTextAction()).performTextInput("may")
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals(listOf<String?>(null), repo.queries.toList())

        compose.onNodeWithContentDescription("Tìm kiếm").performClick()
        compose.waitUntil { repo.queries.size == 2 }
        compose.onNodeWithContentDescription("Tìm kiếm").performClick()
        compose.waitForIdle()
        assertEquals(listOf(null, "may"), repo.queries.toList())
    }

    private class SearchRepository : CommerceRepository {
        val queries = CopyOnWriteArrayList<String?>()

        override suspend fun getProducts(
            query: String?, category: String?, minPrice: Long?, maxPrice: Long?,
            inStock: Boolean?, page: Int, size: Int, sort: String?
        ): Result<List<ProductDto>> {
            queries.add(query)
            return Result.success(emptyList())
        }

        override suspend fun getFeaturedServices(): Result<List<ServiceOfferingItemDto>> = error("Unexpected call")
        override suspend fun getProductDetail(productId: String): Result<ProductDto> = error("Unexpected call")
        override suspend fun createOrder(items: List<OrderLineRequest>, shippingAddress: String): Result<OrderResponse> =
            error("Unexpected call")
        override suspend fun listOrders(page: Int, size: Int): Result<List<OrderResponse>> = error("Unexpected call")
        override suspend fun getOrder(orderId: String): Result<OrderResponse> = error("Unexpected call")
        override suspend fun createPaymentAttempt(orderId: String, returnUrl: String): Result<PaymentAttemptResponse> =
            error("Unexpected call")
        override suspend fun createOrderReturn(
            orderId: String, lineId: String, returnType: String, quantity: Int, reason: String
        ): Result<OrderReturnResponse> = error("Unexpected call")
    }
}
