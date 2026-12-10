package com.tanh.homecare_mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tanh.homecare_mobile.feature.customer.CustomerMainScaffold
import com.tanh.homecare_mobile.feature.customer.CustomerTab
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityListScreen
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityViewModel
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineRequest
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import com.tanh.homecare_mobile.feature.customer.commerce.PaymentAttemptResponse
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogPageResult
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogPresentation
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogSearchFilter
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCatalogScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto
import com.tanh.homecare_mobile.ui.theme.HomecaremobileTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomerPrimaryTabsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fakeBookingRepo(): BookingRepository = object : BookingRepository {
        override suspend fun listServices(category: String?) = Result.success(emptyList<ServiceOfferingDto>())
        override suspend fun listServiceCategories() = Result.success(
            listOf(ServiceCategoryDto(id = "c1", code = "AC", name = "Điện lạnh"))
        )
        override suspend fun searchServices(filter: CatalogSearchFilter) = Result.success(
            CatalogPageResult(
                items = listOf(
                    ServiceOfferingDto(
                        id = "srv-fixed",
                        providerId = "prv-1",
                        providerName = "Công ty Bảo Trì Điều Hòa Gia Đình Miền Nam Rất Dài",
                        name = "Vệ sinh và bảo dưỡng máy lạnh toàn phần tại nhà",
                        category = "AC",
                        priceType = "FIXED",
                        basePrice = 150_000L,
                        estimatedDurationMinutes = 60
                    ),
                    ServiceOfferingDto(
                        id = "srv-quote",
                        providerId = "prv-2",
                        providerName = "Thợ Điện Nước Uy Tín",
                        name = "Khảo sát sửa chữa sự cố điện âm tường",
                        category = "ELECTRICAL",
                        priceType = "QUOTE_REQUIRED",
                        estimatedDurationMinutes = 45
                    )
                ),
                totalElements = 2L,
                hasMore = false
            )
        )
        override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(NotImplementedError())
        override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(NotImplementedError())
        override suspend fun listBookings(status: String?) = Result.success(
            listOf(
                BookingDto(
                    id = "bk-active",
                    serviceId = "srv-fixed",
                    serviceName = "Vệ sinh máy lạnh",
                    status = "CONFIRMED",
                    address = "12 Nguyễn Huệ, Q.1"
                ),
                BookingDto(
                    id = "bk-history",
                    serviceId = "srv-fixed",
                    serviceName = "Bảo dưỡng máy giặt",
                    status = "COMPLETED",
                    address = "45 Lê Lợi, Q.1"
                )
            )
        )
        override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(NotImplementedError())
    }

    private fun fakeCommerceRepo(): CommerceRepository = object : CommerceRepository {
        override suspend fun getProducts(
            query: String?,
            category: String?,
            minPrice: Long?,
            maxPrice: Long?,
            inStock: Boolean?,
            page: Int,
            size: Int,
            sort: String?
        ) = Result.success(emptyList<ProductDto>())
        override suspend fun getFeaturedServices() = Result.success(emptyList<ServiceOfferingItemDto>())
        override suspend fun getProductDetail(productId: String) = Result.failure<ProductDto>(NotImplementedError())
        override suspend fun createOrder(items: List<OrderLineRequest>, shippingAddress: String) =
            Result.failure<OrderResponse>(NotImplementedError())
        override suspend fun listOrders(page: Int, size: Int) = Result.success(
            listOf(
                OrderResponse(
                    id = "ord-active",
                    shippingAddress = "12 Nguyễn Huệ, Q.1",
                    totalAmount = 180_000L,
                    status = "AWAITING_PAYMENT",
                    paymentStatus = "UNPAID"
                ),
                OrderResponse(
                    id = "ord-history",
                    shippingAddress = "45 Lê Lợi, Q.1",
                    totalAmount = 250_000L,
                    status = "DELIVERED",
                    paymentStatus = "PAID"
                )
            )
        )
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

    @Test
    fun servicesTabOmitsRedundantTitleAndBackPreservesStandaloneAndRoutesCtas() {
        val bookingVm = BookingViewModel(fakeBookingRepo())
        var detailClickedId: String? = null
        var bookedPair: Pair<String, String?>? = null

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    ServiceCatalogScreen(
                        viewModel = bookingVm,
                        presentation = CatalogPresentation.Tab,
                        listState = rememberLazyListState(),
                        onBackClick = {},
                        onServiceSelected = { srvId, prvId -> bookedPair = srvId to prvId },
                        onServiceDetailClick = { srvId -> detailClickedId = srvId },
                        onProviderClick = {}
                    )
                }
            }
        }

        composeRule.onAllNodesWithText("Dịch vụ sửa chữa & Bảo dưỡng").assertCountEquals(0)
        composeRule.onAllNodesWithContentDescription("Quay lại").assertCountEquals(0)
        composeRule.onNodeWithText("Lọc").assertIsDisplayed()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Cần báo giá").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cần báo giá").assertIsDisplayed()

        composeRule.onNodeWithText("Vệ sinh và bảo dưỡng máy lạnh toàn phần tại nhà", useUnmergedTree = true).performClick()
        assertEquals("srv-fixed", detailClickedId)

        val bookButtons = composeRule.onAllNodesWithText("Đặt lịch")
        bookButtons.assertCountEquals(2)
        bookButtons[0].performClick()
        assertEquals("srv-fixed" to "prv-1", bookedPair)
    }

    @Test
    fun customerBottomNavAndActivityCapsulesStaySingleLineAt320dpLargeFontScale() {
        val activityVm = CustomerActivityViewModel(fakeCommerceRepo(), fakeBookingRepo())

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    Box(modifier = Modifier.width(320.dp)) {
                        CustomerMainScaffold(
                            currentTab = CustomerTab.ACTIVITY,
                            onTabSelected = {}
                        ) {
                            CustomerActivityListScreen(
                                viewModel = activityVm,
                                onNavigateToBookingDetail = {},
                                onNavigateToOrderReturn = { _, _ -> },
                                onNavigateToPayOrder = {},
                                onNavigateToQuotationReview = {}
                            )
                        }
                    }
                }
            }
        }

        fun assertSingleLineText(text: String) {
            val interaction = composeRule.onNode(
                hasText(text) and isSelectable()
            )
            interaction.assertIsDisplayed()
            val results = mutableListOf<TextLayoutResult>()
            val config = interaction.fetchSemanticsNode().config
            val action = if (SemanticsActions.GetTextLayoutResult in config) {
                config[SemanticsActions.GetTextLayoutResult]
            } else null
            if (action != null) {
                composeRule.runOnUiThread {
                    action.action?.invoke(results)
                }
                if (results.isNotEmpty()) {
                    assertEquals("Expected 1 line for '$text'", 1, results.first().lineCount)
                }
            }
        }

        listOf("Trang chủ", "Dịch vụ", "Hoạt động", "Thiết bị", "Tài khoản").forEach { label ->
            composeRule.onAllNodesWithText(label, useUnmergedTree = true).let { nodes ->
                val target = nodes[0]
                target.assertIsDisplayed()
                val results = mutableListOf<TextLayoutResult>()
                val node = target.fetchSemanticsNode()
                val action = if (SemanticsActions.GetTextLayoutResult in node.config) {
                    node.config[SemanticsActions.GetTextLayoutResult]
                } else null
                if (action != null) {
                    composeRule.runOnUiThread { action.action?.invoke(results) }
                    if (results.isNotEmpty()) {
                        assertEquals("Expected 1 line for bottom nav '$label'", 1, results.first().lineCount)
                    }
                }
            }
        }

        assertSingleLineText("Đang xử lý")
        assertSingleLineText("Lịch sử")
    }

    @Test
    fun activityTabUsesSegmentedControlAndFiltersAllSixCombinations() {
        val activityVm = CustomerActivityViewModel(fakeCommerceRepo(), fakeBookingRepo())

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    CustomerActivityListScreen(
                        viewModel = activityVm,
                        onNavigateToBookingDetail = {},
                        onNavigateToOrderReturn = { _, _ -> },
                        onNavigateToPayOrder = {},
                        onNavigateToQuotationReview = {}
                    )
                }
            }
        }

        composeRule.onAllNodesWithText("Hoạt động & Lịch sử").assertCountEquals(0)
        val activeSegment = composeRule.onNode(hasText("Đang xử lý") and isSelectable())
        val historySegment = composeRule.onNode(hasText("Lịch sử") and isSelectable())
        activeSegment.assertIsDisplayed().assertIsSelected()
        historySegment.assertIsDisplayed().assertIsNotSelected()

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Vệ sinh máy lạnh").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Chờ thanh toán").assertIsDisplayed()

        composeRule.onNodeWithText("Dịch vụ").performClick()
        composeRule.onNodeWithText("Vệ sinh máy lạnh").assertIsDisplayed()
        composeRule.onAllNodesWithText("Chờ thanh toán").assertCountEquals(0)

        composeRule.onNodeWithText("Đơn hàng").performClick()
        composeRule.onAllNodesWithText("Vệ sinh máy lạnh").assertCountEquals(0)
        composeRule.onNodeWithText("Chờ thanh toán").assertIsDisplayed()

        historySegment.performClick()
        historySegment.assertIsSelected()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Đã giao hàng").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Bảo dưỡng máy giặt").assertCountEquals(0)

        composeRule.onNodeWithText("Dịch vụ").performClick()
        composeRule.onNodeWithText("Bảo dưỡng máy giặt").assertIsDisplayed()

        composeRule.onNodeWithText("Tất cả").performClick()
        composeRule.onNodeWithText("Bảo dưỡng máy giặt").assertIsDisplayed()
        composeRule.onNodeWithText("Đã giao hàng").assertIsDisplayed()
    }
}
