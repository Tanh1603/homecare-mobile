package com.tanh.homecare_mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tanh.homecare_mobile.feature.customer.CustomerMainScaffold
import com.tanh.homecare_mobile.feature.customer.CustomerTab
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineRequest
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import com.tanh.homecare_mobile.feature.customer.commerce.PaymentAttemptResponse
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeScreen
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogPageResult
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogPresentation
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogSearchFilter
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto
import com.tanh.homecare_mobile.feature.customer.service_booking.RecentServiceSearchStore
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCatalogScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryFieldDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto
import com.tanh.homecare_mobile.ui.theme.HomecaremobileTheme
import java.io.File
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomerServiceSearchUiTest {

    @get:Rule
    val composeRule = createComposeRule()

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

        override suspend fun getFeaturedServices() = Result.success(
            listOf(
                ServiceOfferingItemDto(
                    id = "srv-1",
                    providerId = "prv-1",
                    name = "Vệ sinh máy lạnh",
                    category = "AC",
                    providerName = "Điện lạnh Minh Tâm",
                    referencePrice = 150_000.0
                )
            )
        )

        override suspend fun getProductDetail(productId: String) =
            Result.failure<ProductDto>(NotImplementedError())

        override suspend fun createOrder(
            items: List<OrderLineRequest>,
            shippingAddress: String
        ) = Result.failure<OrderResponse>(NotImplementedError())

        override suspend fun listOrders(page: Int, size: Int) =
            Result.success(emptyList<OrderResponse>())

        override suspend fun getOrder(orderId: String) =
            Result.failure<OrderResponse>(NotImplementedError())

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

    private fun fakeBookingRepo(): BookingRepository = object : BookingRepository {
        override suspend fun listServices(category: String?) = Result.success(emptyList<ServiceOfferingDto>())
        override suspend fun listServiceCategories() = Result.success(
            listOf(ServiceCategoryDto(id = "c1", code = "AC", name = "Máy lạnh"))
        )
        override suspend fun listCategoryFields(categoryCode: String) = Result.success(emptyList<ServiceCategoryFieldDto>())
        override suspend fun searchServices(filter: CatalogSearchFilter) = Result.success(
            CatalogPageResult(
                items = listOf(
                    ServiceOfferingDto(
                        id = "srv-1",
                        providerId = "prv-1",
                        providerName = "Điện lạnh Minh Tâm",
                        name = if (filter.q.isNullOrBlank()) "Vệ sinh máy lạnh" else "Kết quả: ${filter.q}",
                        category = "AC",
                        basePrice = 150_000L
                    )
                ),
                totalElements = 1L,
                hasMore = false
            )
        )
        override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(UnsupportedOperationException())
        override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(UnsupportedOperationException())
        override suspend fun listBookings(status: String?) = Result.success(emptyList<BookingDto>())
        override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(UnsupportedOperationException())
    }

    @Test
    fun homeSearchOpensFullScreenSearchIsolatesTabAndPreservesQueryAcrossDetail() {
        val bookingRepo = fakeBookingRepo()
        val homeVm = SuperAppHomeViewModel(fakeCommerceRepo(), bookingRepo)
        val tabBookingVm = BookingViewModel(bookingRepo)

        composeRule.setContent {
            HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                val navController = rememberNavController()
                val homeListState = rememberLazyListState()
                val servicesListState = rememberLazyListState()

                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        CustomerMainScaffold(
                            currentTab = CustomerTab.HOME,
                            onTabSelected = {}
                        ) {
                            SuperAppHomeScreen(
                                viewModel = homeVm,
                                listState = homeListState,
                                onNavigateToServiceSearch = { navController.navigate("search") }
                            )
                        }
                    }
                    composable("search") { backStackEntry ->
                        val searchVm = viewModel<BookingViewModel>(
                            viewModelStoreOwner = backStackEntry,
                            factory = object : ViewModelProvider.Factory {
                                @Suppress("UNCHECKED_CAST")
                                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                    BookingViewModel(bookingRepo) as T
                            }
                        )
                        val searchListState = rememberLazyListState()
                        ServiceCatalogScreen(
                            viewModel = searchVm,
                            presentation = CatalogPresentation.Search,
                            listState = searchListState,
                            onBackClick = { navController.popBackStack() },
                            onServiceSelected = { _, _ -> },
                            onServiceDetailClick = { navController.navigate("detail") },
                            onProviderClick = {}
                        )
                    }
                    composable("detail") {
                        Box(
                            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                            contentAlignment = Alignment.Center
                        ) {
                            Button(onClick = { navController.popBackStack() }) {
                                Text("Chi tiết mẫu")
                            }
                        }
                    }
                    composable("tab_services") {
                        ServiceCatalogScreen(
                            viewModel = tabBookingVm,
                            presentation = CatalogPresentation.Tab,
                            listState = servicesListState,
                            onBackClick = {},
                            onServiceSelected = { _, _ -> },
                            onProviderClick = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Bạn cần dịch vụ gì?").performClick()
        composeRule.onNodeWithContentDescription("Quay lại").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput("máy lạnh")
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Kết quả: máy lạnh").fetchSemanticsNodes().isNotEmpty()
        }
        Assert.assertEquals("", tabBookingVm.catalogState.value.searchQuery)
        composeRule.onNodeWithText("Kết quả: máy lạnh", useUnmergedTree = true).performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Chi tiết mẫu").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Chi tiết mẫu").assertIsDisplayed().performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("máy lạnh").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("máy lạnh").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()
        composeRule.onNodeWithText("HomeCare").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription("Quay lại").assertCountEquals(0)
    }

    @Test
    fun searchInitialSuggestionsShowCategoriesRecordSubmitAndDeleteRecents() {
        val bookingRepo = fakeBookingRepo()
        val searchVm = BookingViewModel(bookingRepo, loadInitialServices = false)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tempFile = File(context.cacheDir, "search_ui_recents_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { tempFile })
        val store = RecentServiceSearchStore(dataStore)

        composeRule.setContent {
            HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                val listState = rememberLazyListState()
                ServiceCatalogScreen(
                    viewModel = searchVm,
                    presentation = CatalogPresentation.Search,
                    listState = listState,
                    recentSearchStore = store,
                    recentSearchSubject = "user-1",
                    onBackClick = {},
                    onServiceSelected = { _, _ -> },
                    onProviderClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Tìm kiếm gần đây").assertIsDisplayed()
        composeRule.onNodeWithText("Khám phá dịch vụ").assertIsDisplayed()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Máy lạnh").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Máy lạnh").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Vệ sinh máy lạnh").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(hasSetTextAction()).performTextInput("bơm gas")
        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Kết quả: bơm gas").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithContentDescription("Xóa từ khóa").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Tất cả").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Tất cả").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("bơm gas").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("bơm gas").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Xóa bơm gas").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Chưa có từ khóa tìm kiếm gần đây.").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
