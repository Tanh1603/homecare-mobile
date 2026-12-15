package com.tanh.homecare_mobile

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineRequest
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import com.tanh.homecare_mobile.feature.customer.commerce.PaymentAttemptResponse
import com.tanh.homecare_mobile.feature.customer.commerce.PriceDto
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeScreen
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogPageResult
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogSearchFilter
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto
import com.tanh.homecare_mobile.ui.theme.HomecaremobileTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomerHomeHeaderUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fakeCommerceRepo(): CommerceRepository {
        val services = (1..6).map { i ->
            ServiceOfferingItemDto(
                id = "srv-$i",
                providerId = "prv-1",
                providerName = "Điện lạnh HomeCare $i",
                name = "Dịch vụ bảo dưỡng thiết bị gia đình số $i",
                category = "AC",
                referencePrice = 150_000.0 * i
            )
        }
        val products = (1..4).map { i ->
            ProductDto(
                id = "prd-$i",
                merchantId = "m-1",
                merchantName = "Kho Linh Kiện",
                name = "Vật tư chính hãng $i",
                category = "SUPPLY",
                unit = "Cái",
                price = PriceDto("${50_000 * i}", "VND"),
                availableQty = 10,
                inStock = true
            )
        }
        return object : CommerceRepository {
            override suspend fun getProducts(
                query: String?,
                category: String?,
                minPrice: Long?,
                maxPrice: Long?,
                inStock: Boolean?,
                page: Int,
                size: Int,
                sort: String?
            ) = Result.success(products)

            override suspend fun getFeaturedServices() = Result.success(services)
            override suspend fun getProductDetail(productId: String) = Result.failure<ProductDto>(NotImplementedError())
            override suspend fun createOrder(items: List<OrderLineRequest>, shippingAddress: String) =
                Result.failure<OrderResponse>(NotImplementedError())
            override suspend fun listOrders(page: Int, size: Int) = Result.success(emptyList<OrderResponse>())
            override suspend fun getOrder(orderId: String) = Result.failure<OrderResponse>(NotImplementedError())
            override suspend fun createPaymentAttempt(orderId: String, returnUrl: String) =
                Result.failure<PaymentAttemptResponse>(NotImplementedError())
            override suspend fun createOrderReturn(
                orderId: String,
                lineId: String,
                returnType: String,
                quantity: Int,
                reason: String
            ) = Result.failure<OrderReturnResponse>(NotImplementedError())
        }
    }

    private fun fakeBookingRepo(): BookingRepository = object : BookingRepository {
        override suspend fun listServices(category: String?) = Result.success(emptyList<ServiceOfferingDto>())
        override suspend fun listServiceCategories() = Result.success(emptyList<ServiceCategoryDto>())
        override suspend fun searchServices(filter: CatalogSearchFilter) =
            Result.success(CatalogPageResult(emptyList(), 0L, false))
        override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(NotImplementedError())
        override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(NotImplementedError())
        override suspend fun listBookings(status: String?) = Result.success(
            listOf(
                BookingDto(
                    id = "bk-1",
                    serviceId = "srv-1",
                    serviceName = "Vệ sinh máy lạnh",
                    status = "CONFIRMED",
                    address = "12 Nguyễn Huệ, Q.1"
                )
            )
        )
        override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(NotImplementedError())
    }

    @Test
    fun homeHeaderExpandsAtTopCollapsesOnScrollDownAndReExpandsOnScrollUp() {
        val vm = SuperAppHomeViewModel(fakeCommerceRepo(), fakeBookingRepo())

        val listState = androidx.compose.foundation.lazy.LazyListState()
        val scopeHolder = arrayOfNulls<kotlinx.coroutines.CoroutineScope>(1)

        composeRule.setContent {
            scopeHolder[0] = androidx.compose.runtime.rememberCoroutineScope()
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    SuperAppHomeScreen(
                        viewModel = vm,
                        cartItemCount = 2,
                        notificationCount = 3,
                        listState = listState
                    )
                }
            }
        }

        composeRule.onNodeWithText("HomeCare").assertIsDisplayed()
        composeRule.onNodeWithText("Bạn cần dịch vụ gì?").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Thông báo, 3 chưa đọc").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Giỏ hàng, 2 sản phẩm").assertIsDisplayed().assertHeightIsAtLeast(48.dp)

        // Scroll down collapses HomeCare branding into single-row pinned search + icons
        composeRule.runOnIdle {
            scopeHolder[0]!!.launch { listState.scrollToItem(3) }
        }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("HomeCare").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Bạn cần dịch vụ gì?").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription("Thông báo, 3 chưa đọc").assertCountEquals(1)
        composeRule.onAllNodesWithContentDescription("Giỏ hàng, 2 sản phẩm").assertCountEquals(1)

        // Scroll back up re-expands header
        composeRule.runOnIdle {
            scopeHolder[0]!!.launch { listState.scrollToItem(0) }
        }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("HomeCare").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("HomeCare").assertIsDisplayed()
    }
}
