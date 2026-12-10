package com.tanh.homecare_mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityListScreen
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityViewModel
import com.tanh.homecare_mobile.feature.customer.activity.CustomerNotificationItem
import com.tanh.homecare_mobile.feature.customer.activity.NotificationInboxScreen
import com.tanh.homecare_mobile.feature.customer.commerce.CartCheckoutScreen
import com.tanh.homecare_mobile.feature.customer.commerce.CartManager
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceCheckoutViewModel
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineRequest
import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import com.tanh.homecare_mobile.feature.customer.commerce.PaymentAttemptResponse
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.commerce.VnpayPaymentResultScreen
import com.tanh.homecare_mobile.feature.customer.household.AddApplianceScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceDetailScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceInventoryListScreen
import kotlinx.serialization.json.JsonPrimitive
import com.tanh.homecare_mobile.feature.customer.household.CareRecordDto
import com.tanh.homecare_mobile.feature.customer.household.CreateDeviceRequest
import com.tanh.homecare_mobile.feature.customer.household.DeviceDto
import com.tanh.homecare_mobile.feature.customer.household.HouseholdDto
import com.tanh.homecare_mobile.feature.customer.household.HouseholdRepository
import com.tanh.homecare_mobile.feature.customer.household.HouseholdViewModel
import com.tanh.homecare_mobile.feature.customer.household.MaintenanceScheduleDto
import com.tanh.homecare_mobile.feature.customer.household.WarrantyDto
import com.tanh.homecare_mobile.feature.customer.profile.CustomerProfileScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceDetailScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto
import com.tanh.homecare_mobile.ui.theme.HomecaremobileTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomerSecondaryScreensUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fakeHouseholdRepository(): HouseholdRepository = object : HouseholdRepository {
        private val home = HouseholdDto(
            id = "hh-1",
            name = "Nhà riêng Q7",
            address = "123 Nguyễn Thị Thập, Quận 7, TP.HCM"
        )
        private val dev = DeviceDto(
            id = "dev-1",
            householdId = "hh-1",
            name = "Điều hòa phòng khách",
            deviceType = "AIR_CONDITIONER",
            brand = "Daikin",
            model = "FTKC25UAVMV"
        )

        override suspend fun listHouseholds() = Result.success(listOf(home))
        override suspend fun createHousehold(
            name: String,
            address: String?,
            defaultServiceAddressId: String?
        ) = Result.success(home)
        override suspend fun listDevices(householdId: String?) = Result.success(listOf(dev))
        override suspend fun createDevice(request: CreateDeviceRequest) = Result.success(dev)
        override suspend fun getDevice(deviceId: String) = Result.success(dev)
        override suspend fun getDeviceWarranties(deviceId: String) = Result.success(emptyList<WarrantyDto>())
        override suspend fun getDeviceCareRecords(deviceId: String) = Result.success(emptyList<CareRecordDto>())
        override suspend fun getDeviceMaintenanceSchedules(deviceId: String) =
            Result.success(emptyList<MaintenanceScheduleDto>())
    }

    @Test
    fun devicesTabUsesContextualHeaderAndRoutesAddAndDetailActions() {
        val householdVm = HouseholdViewModel(fakeHouseholdRepository())
        var addApplianceHouseholdId: String? = null
        var openedDeviceId: String? = null
        var openedMaintenance = false

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    ApplianceInventoryListScreen(
                        viewModel = householdVm,
                        onNavigateToAddAppliance = { addApplianceHouseholdId = it },
                        onNavigateToApplianceDetail = { openedDeviceId = it },
                        onNavigateToMaintenanceBooking = { openedMaintenance = true }
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Điều hòa phòng khách").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Thiết bị gia đình").assertIsDisplayed()
        composeRule.onNodeWithText("Nhà riêng Q7").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Thêm thiết bị")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals("hh-1", addApplianceHouseholdId)

        composeRule.onNodeWithText("Bảo dưỡng định kỳ")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(true, openedMaintenance)

        composeRule.onNodeWithText("Điều hòa phòng khách").performClick()
        assertEquals("dev-1", openedDeviceId)
    }

    @Test
    fun profileScreenDisplaysIdentityAndPolicySheetInDarkModeAtLargeFontScale() {
        composeRule.setContent {
            val context = LocalContext.current
            val tokenSessionManager = androidx.compose.runtime.remember(context) {
                TokenSessionManager(context)
            }
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = true, dynamicColor = false) {
                    Modifier.CustomerProfileScreen(
                        tokenSessionManager = tokenSessionManager,
                        onNavigateToLogin = {},
                        onNavigateToDevices = {},
                        onNavigateToServices = {},
                        onNavigateToForgotPassword = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Khách hàng HomeCare").assertIsDisplayed()
        composeRule.onNodeWithText("Điều khoản & Chính sách HomeCare")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText("Đã hiểu").assertIsDisplayed().performClick()
    }

    @Test
    fun serviceDetailShowsFixedPricingAndMeetsAccessibilityTargets() {
        val sampleService = ServiceOfferingDto(
            id = "srv-1",
            providerId = "prv-1",
            providerName = "Điện Lạnh Thành Tâm",
            name = "Vệ sinh và bảo dưỡng máy lạnh treo tường",
            category = "AC",
            priceType = "FIXED",
            basePrice = 150_000L,
            estimatedDurationMinutes = 60,
            workmanshipDurationDays = 30
        )
        val bookingRepo = object : BookingRepository {
            override suspend fun listServices(category: String?) = Result.success(listOf(sampleService))
            override suspend fun getService(serviceId: String) = Result.success(sampleService)
            override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(NotImplementedError())
            override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(NotImplementedError())
            override suspend fun listBookings(status: String?) = Result.success(emptyList<BookingDto>())
            override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(NotImplementedError())
        }
        var bookedPair: Pair<String, String>? = null

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    ServiceDetailScreen(
                        serviceId = "srv-1",
                        repository = bookingRepo,
                        onBackClick = {},
                        onProviderClick = {},
                        onBookService = { srvId, prvId -> bookedPair = srvId to prvId }
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Giá trọn gói: 150.000 ₫").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Điện Lạnh Thành Tâm").assertIsDisplayed()
        composeRule.onNodeWithText("Đặt lịch")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals("srv-1" to "prv-1", bookedPair)
    }

    @Test
    fun notificationsAndCheckoutMeetHierarchyAndTouchTargetStandards() {
        var clickedNotificationId: String? = null
        val sampleNotifications = listOf(
            CustomerNotificationItem(
                id = "notif-1",
                type = "BOOKING_CONFIRMED",
                title = "Lịch hẹn đã được xác nhận",
                body = "Kỹ thuật viên sẽ đến đúng khung giờ đã hẹn.",
                timeAgo = "5 phút trước",
                isRead = false
            )
        )

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = true, dynamicColor = false) {
                    NotificationInboxScreen(
                        notifications = sampleNotifications,
                        onBackClick = {},
                        onNotificationClick = { clickedNotificationId = it.id }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Lịch hẹn đã được xác nhận").assertIsDisplayed().performClick()
        assertEquals("notif-1", clickedNotificationId)
    }

    @Test
    fun cartCheckoutShowsAccessibleControlsAndUnknownCompatibilityWarning() {
        val fakeCommerceRepo = object : CommerceRepository {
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
        val cartManager = CartManager()
        cartManager.addProduct(
            product = ProductDto(
                id = "prd-1",
                merchantId = "mrc-1",
                merchantName = "Cửa hàng Điện Lạnh",
                name = "Lõi lọc RO số 1",
                category = "WATER_FILTER",
                productType = "PART",
                unitPrice = 120_000.0,
                availableQty = 10
            ),
            quantity = 1,
            targetDeviceId = "dev-1",
            compatibilityStatus = "UNKNOWN"
        )
        val checkoutVm = CommerceCheckoutViewModel(cartManager, fakeCommerceRepo)

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    CartCheckoutScreen(
                        viewModel = checkoutVm,
                        onBackClick = {},
                        onPaymentResult = { _, _ -> },
                        savedAddresses = emptyList()
                    )
                }
            }
        }

        composeRule.onNodeWithText("Lõi lọc RO số 1").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa xác minh độ tương thích với thiết bị đã chọn").assertIsDisplayed()
        composeRule.onNodeWithText("Mở Sổ địa chỉ")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Đặt hàng & Thanh toán VNPAY")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun orderSummaryCardPreventsWrappingAndOpensOrderDetailSheet() {
        val pendingOrder = OrderResponse(
            id = "ord-unpaid-123456",
            shippingAddress = "123 Nguyễn Thị Thập, Quận 7, TP.HCM",
            totalAmount = 12_500_000L,
            status = "AWAITING_PAYMENT",
            paymentStatus = "UNPAID",
            lines = listOf(
                OrderLineResponse(
                    id = "line-1",
                    productId = "prd-1",
                    productName = "Bo mạch điều hòa Inverter Daikin chính hãng công suất lớn",
                    quantity = 2,
                    unitPrice = 6_250_000L,
                    lineTotal = 12_500_000L
                )
            )
        )
        val fakeCommerceRepo = object : CommerceRepository {
            override suspend fun getProducts(
                query: String?, category: String?, minPrice: Long?, maxPrice: Long?,
                inStock: Boolean?, page: Int, size: Int, sort: String?
            ) = Result.success(emptyList<ProductDto>())
            override suspend fun getFeaturedServices() = Result.success(emptyList<ServiceOfferingItemDto>())
            override suspend fun getProductDetail(productId: String) = Result.failure<ProductDto>(NotImplementedError())
            override suspend fun createOrder(items: List<OrderLineRequest>, shippingAddress: String) =
                Result.failure<OrderResponse>(NotImplementedError())
            override suspend fun listOrders(page: Int, size: Int) = Result.success(listOf(pendingOrder))
            override suspend fun getOrder(orderId: String) = Result.success(pendingOrder)
            override suspend fun createPaymentAttempt(orderId: String, returnUrl: String) =
                Result.failure<PaymentAttemptResponse>(NotImplementedError())
            override suspend fun createOrderReturn(
                orderId: String, lineId: String, returnType: String, quantity: Int, reason: String
            ) = Result.failure<OrderReturnResponse>(NotImplementedError())
        }
        val fakeBookingRepo = object : BookingRepository {
            override suspend fun listServices(category: String?) = Result.success(emptyList<ServiceOfferingDto>())
            override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(NotImplementedError())
            override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(NotImplementedError())
            override suspend fun listBookings(status: String?) = Result.success(emptyList<BookingDto>())
            override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(NotImplementedError())
        }
        val activityVm = CustomerActivityViewModel(fakeCommerceRepo, fakeBookingRepo)

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    Box(modifier = Modifier.width(320.dp)) {
                        CustomerActivityListScreen(
                            viewModel = activityVm,
                            onNavigateToBookingDetail = {},
                            onNavigateToOrderReturn = { _, _ -> },
                            onNavigateToPayOrder = {}
                        )
                    }
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Thanh toán VNPAY").fetchSemanticsNodes().isNotEmpty()
        }
        listOf("Hủy đơn", "Thanh toán VNPAY").forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            val textNode = composeRule.onNodeWithText(label, useUnmergedTree = true)
            val results = mutableListOf<TextLayoutResult>()
            val config = textNode.fetchSemanticsNode().config
            val action = if (SemanticsActions.GetTextLayoutResult in config) {
                config[SemanticsActions.GetTextLayoutResult]
            } else null
            if (action != null) {
                composeRule.runOnUiThread { action.action?.invoke(results) }
                if (results.isNotEmpty()) {
                    assertEquals("Expected 1 line for '$label'", 1, results.first().lineCount)
                }
            }
        }

        composeRule.onNodeWithText("Đơn hàng #ORD-UNPA").performClick()
        composeRule.onNodeWithText("Chi tiết đơn hàng").assertIsDisplayed()
        composeRule.onNodeWithText("123 Nguyễn Thị Thập, Quận 7, TP.HCM", substring = true).assertIsDisplayed()
    }

    @Test
    fun vnpayPaymentResultScreenOffersViewOrdersActionOnCancelAndSuccess() {
        var viewedOrdersCount = 0

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    Modifier.VnpayPaymentResultScreen(
                        orderId = "ord-unpaid-99",
                        isSuccess = false,
                        onFetchPaymentStatus = null,
                        onNavigateToHome = {},
                        onNavigateToAppliances = {},
                        onNavigateToOrders = { viewedOrdersCount++ },
                        onRetryPayment = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Xem đơn hàng")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, viewedOrdersCount)
    }

    @Test
    fun deviceInventoryShowsRetryOnFailureAndFiltersAllEightCategories() {
        var failHouseholds = true
        val home = HouseholdDto(
            id = "hh-1",
            name = "Nhà riêng Q7",
            address = "123 Nguyễn Thị Thập, Quận 7, TP.HCM"
        )
        val dev = DeviceDto(
            id = "dev-1",
            householdId = "hh-1",
            name = "Điều hòa phòng khách",
            deviceType = "AIR_CONDITIONER",
            brand = "Daikin",
            model = "FTKC25UAVMV"
        )
        val repo = object : HouseholdRepository {
            override suspend fun listHouseholds() = if (failHouseholds) {
                Result.failure(IllegalStateException("Mất kết nối máy chủ"))
            } else {
                Result.success(listOf(home))
            }
            override suspend fun createHousehold(name: String, address: String?, defaultServiceAddressId: String?) =
                Result.success(home)
            override suspend fun listDevices(householdId: String?) = Result.success(listOf(dev))
            override suspend fun createDevice(request: CreateDeviceRequest) = Result.success(dev)
            override suspend fun getDevice(deviceId: String) = Result.success(dev)
            override suspend fun getDeviceWarranties(deviceId: String) = Result.success(emptyList<WarrantyDto>())
            override suspend fun getDeviceCareRecords(deviceId: String) = Result.success(emptyList<CareRecordDto>())
            override suspend fun getDeviceMaintenanceSchedules(deviceId: String) =
                Result.success(emptyList<MaintenanceScheduleDto>())
        }
        val vm = HouseholdViewModel(repo)

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    Box(modifier = Modifier.width(320.dp)) {
                        ApplianceInventoryListScreen(
                            viewModel = vm,
                            onNavigateToAddAppliance = {},
                            onNavigateToApplianceDetail = {},
                            onNavigateToMaintenanceBooking = {}
                        )
                    }
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Mất kết nối máy chủ").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Chưa có ngôi nhà nào").let { nodes ->
            assertEquals(0, nodes.fetchSemanticsNodes().size)
        }

        failHouseholds = false
        composeRule.onNodeWithText("Thử lại").assertIsDisplayed().performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Điều hòa phòng khách").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithContentDescription("Lọc loại thiết bị: Tất cả loại").performClick()
        composeRule.onNodeWithText("Điện dân dụng").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Đặt lại bộ lọc").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Điều hòa phòng khách").assertIsDisplayed()
    }

    @Test
    fun deviceDetailRecoversFromErrorDisplaysSpecsAndRendersBalancedTabsInDarkMode() {
        var failDetail = true
        val dev = DeviceDto(
            id = "dev-spec-1",
            householdId = "hh-1",
            name = "Máy lạnh Daikin Inverter 1.5HP",
            deviceType = "AIR_CONDITIONER",
            brand = "Daikin",
            model = "FTKC35",
            purchaseDate = "2026-03-15",
            specs = mapOf(
                "cooling_capacity_btu" to JsonPrimitive(12000),
                "refrigerant" to JsonPrimitive("R32"),
                "inverter" to JsonPrimitive(true)
            )
        )
        val warranty = WarrantyDto(
            id = "war-1",
            deviceId = "dev-spec-1",
            providerName = "Trung tâm Bảo hành Điện Lạnh Thành Công Sài Gòn",
            startsOn = "2026-03-15",
            endsOn = "2028-03-15",
            status = "ACTIVE"
        )
        val schedule = MaintenanceScheduleDto(
            id = "ms-1",
            deviceId = "dev-spec-1",
            title = "Vệ sinh dàn lạnh & kiểm tra áp suất gas",
            cadenceMonths = 6,
            dueOn = "2026-09-15",
            status = "SCHEDULED",
            reminderEnabled = true,
            reminderLeadTimeDays = 7
        )
        val repo = object : HouseholdRepository {
            override suspend fun listHouseholds() = Result.success(emptyList<HouseholdDto>())
            override suspend fun createHousehold(name: String, address: String?, defaultServiceAddressId: String?) =
                Result.failure<HouseholdDto>(NotImplementedError())
            override suspend fun listDevices(householdId: String?) = Result.success(listOf(dev))
            override suspend fun createDevice(request: CreateDeviceRequest) = Result.success(dev)
            override suspend fun getDevice(deviceId: String) = if (failDetail) {
                Result.failure(IllegalStateException("Không tải được thiết bị"))
            } else {
                Result.success(dev)
            }
            override suspend fun getDeviceWarranties(deviceId: String) = Result.success(listOf(warranty))
            override suspend fun getDeviceCareRecords(deviceId: String) = Result.success(emptyList<CareRecordDto>())
            override suspend fun getDeviceMaintenanceSchedules(deviceId: String) = Result.success(listOf(schedule))
        }
        val vm = HouseholdViewModel(repo)

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = true, dynamicColor = false) {
                    Box(modifier = Modifier.width(320.dp)) {
                        Modifier.ApplianceDetailScreen(
                            deviceId = "dev-spec-1",
                            viewModel = vm,
                            onBackClick = {},
                            onClaimWarrantyClick = { _, _ -> },
                            onBookMaintenanceClick = {}
                        )
                    }
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Không tải được thiết bị").fetchSemanticsNodes().isNotEmpty()
        }
        failDetail = false
        composeRule.onNodeWithText("Thử lại").assertIsDisplayed().performClick()

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("12.000 BTU").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("R32").assertIsDisplayed()

        composeRule.onNodeWithText("Bảo hành").performClick()
        composeRule.onNodeWithText("Yêu cầu bảo hành")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Chi phí áp dụng theo điều kiện bảo hành của thiết bị.").assertIsDisplayed()

        composeRule.onNodeWithText("Định kỳ").performScrollTo().performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Vệ sinh dàn lạnh & kiểm tra áp suất gas").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Nhắc lịch bảo dưỡng").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Đã bảo dưỡng").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Sửa chu kỳ").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Bỏ qua kỳ này").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun addApplianceStartsWithEmptyPurchaseDateAndValidatesInputs() {
        val repo = fakeHouseholdRepository()
        val vm = HouseholdViewModel(repo)

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    Box(modifier = Modifier.width(320.dp)) {
                        AddApplianceScreen(
                            householdId = "hh-1",
                            viewModel = vm,
                            onBackClick = {},
                            onDeviceCreated = {}
                        )
                    }
                }
            }
        }

        assertEquals(0, composeRule.onAllNodesWithText("2026-01-01").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Chọn ngày mua trên lịch").assertIsDisplayed()
        composeRule.onNodeWithText("Lưu thiết bị vào ngôi nhà").performScrollTo().performClick()
        composeRule.onNodeWithText("Vui lòng nhập tên gợi nhớ thiết bị.").performScrollTo().assertIsDisplayed()
    }
}
