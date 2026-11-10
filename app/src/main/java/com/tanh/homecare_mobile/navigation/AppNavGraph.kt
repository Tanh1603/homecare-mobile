package com.tanh.homecare_mobile.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.RoleDestination
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.feature.auth.AuthNavEvent
import com.tanh.homecare_mobile.feature.auth.AuthViewModel
import com.tanh.homecare_mobile.feature.auth.CustomerRoleGateScreen
import com.tanh.homecare_mobile.feature.auth.LoginScreen
import com.tanh.homecare_mobile.feature.auth.RegisterScreen
import com.tanh.homecare_mobile.feature.auth.VerifyAndForgotScreen
import com.tanh.homecare_mobile.feature.auth.VerifyMode
import com.tanh.homecare_mobile.feature.auth.WebOnlyRoleGateScreen
import com.tanh.homecare_mobile.feature.customer.CustomerDependencies
import com.tanh.homecare_mobile.feature.customer.CustomerMainScaffold
import com.tanh.homecare_mobile.feature.customer.CustomerTab
import com.tanh.homecare_mobile.feature.customer.activity.BookingDetailScreen
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityListScreen
import com.tanh.homecare_mobile.feature.customer.activity.NotificationInboxScreen
import com.tanh.homecare_mobile.feature.customer.activity.OrderReturnRequestScreen
import com.tanh.homecare_mobile.feature.customer.activity.ReviewSubmitScreen
import com.tanh.homecare_mobile.feature.customer.commerce.CartCheckoutScreen
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDetailScreen
import com.tanh.homecare_mobile.feature.customer.commerce.ProductSearchCatalogScreen
import com.tanh.homecare_mobile.feature.customer.commerce.VnpayPaymentResultScreen
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeScreen
import com.tanh.homecare_mobile.feature.customer.household.AddApplianceScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceDetailScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceInventoryListScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingCreateAutoDispatchScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDetailScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCatalogScreen
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.feature.technician.TechnicianDependencies
import com.tanh.homecare_mobile.feature.technician.TechnicianMainScaffold
import com.tanh.homecare_mobile.feature.technician.ScheduleWindowDto
import com.tanh.homecare_mobile.feature.technician.auth.TechLoginScreen
import com.tanh.homecare_mobile.feature.technician.auth.TechForgotPasswordScreen
import com.tanh.homecare_mobile.feature.technician.auth.TechRoleGateScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobDashboardScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobDetailScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobTimelineScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechWorkExecutionSheet
import com.tanh.homecare_mobile.feature.technician.schedule.TechScheduleCalendarScreen
import com.tanh.homecare_mobile.feature.technician.schedule.TechScheduleEditorSheet
import com.tanh.homecare_mobile.feature.technician.history.TechServiceHistoryScreen
import com.tanh.homecare_mobile.feature.technician.profile.TechNotificationInboxScreen
import com.tanh.homecare_mobile.feature.technician.profile.TechProfileScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.runBlocking

object AppRoutes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val VERIFY_EMAIL = "verify_email"
    const val FORGOT_PASSWORD = "forgot_password"
    const val WEB_ONLY_GATE = "web_only_gate"
    const val CUSTOMER_ROLE_GATE = "customer_role_gate"
    const val CUSTOMER_HOME = "customer_home"
    const val CUSTOMER_PRODUCT_DETAIL = "customer_product_detail"
    const val CUSTOMER_PRODUCT_SEARCH = "customer_product_search"
    const val CUSTOMER_CART_CHECKOUT = "customer_cart_checkout"
    const val CUSTOMER_VNPAY_RESULT = "customer_vnpay_result"
    const val CUSTOMER_ADD_APPLIANCE = "customer_add_appliance"
    const val CUSTOMER_APPLIANCE_DETAIL = "customer_appliance_detail"
    const val CUSTOMER_SERVICE_CATALOG = "customer_service_catalog"
    const val CUSTOMER_PROVIDER_DETAIL = "customer_provider_detail"
    const val CUSTOMER_BOOKING_CREATE = "customer_booking_create"
    const val CUSTOMER_BOOKING_DETAIL = "customer_booking_detail"
    const val CUSTOMER_ORDER_RETURN = "customer_order_return"
    const val CUSTOMER_REVIEW = "customer_review"
    const val CUSTOMER_NOTIFICATIONS = "customer_notifications"
    const val TECHNICIAN_HOME = "technician_home"
    const val TECHNICIAN_JOB_DETAIL = "technician_job_detail"
    const val TECHNICIAN_TIMELINE = "technician_timeline"
    const val TECHNICIAN_NOTIFICATIONS = "technician_notifications"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    tokenSessionManager: TokenSessionManager,
    startDestination: String = AppRoutes.LOGIN
) {
    val homeViewModel = remember { CustomerDependencies.provideHomeViewModel() }
    val checkoutViewModel = remember { CustomerDependencies.provideCheckoutViewModel() }
    val householdViewModel = remember { CustomerDependencies.provideHouseholdViewModel() }
    val bookingViewModel = remember { CustomerDependencies.provideBookingViewModel() }
    val activityViewModel = remember { CustomerDependencies.provideActivityViewModel() }
    val cartManager = CustomerDependencies.cartManager

    val techJobViewModel = remember { TechnicianDependencies.provideJobViewModel() }
    val techScheduleViewModel = remember { TechnicianDependencies.provideScheduleViewModel() }

    val cartItems by cartManager.items.collectAsState()

    LaunchedEffect(Unit) {
        authViewModel.navEvents.collectLatest { event ->
            when (event) {
                is AuthNavEvent.NavigateToHome -> {
                    if (BuildConfig.APP_FLAVOR == "TECHNICIAN" && event.destination != RoleDestination.TECHNICIAN_APP) {
                        navController.navigate(AppRoutes.WEB_ONLY_GATE) {
                            popUpTo(0) { inclusive = true }
                        }
                    } else if (BuildConfig.APP_FLAVOR == "CUSTOMER" && event.destination != RoleDestination.CUSTOMER_APP) {
                        navController.navigate(AppRoutes.CUSTOMER_ROLE_GATE) {
                            popUpTo(0) { inclusive = true }
                        }
                    } else {
                        when (event.destination) {
                            RoleDestination.CUSTOMER_APP -> {
                                navController.navigate(AppRoutes.CUSTOMER_HOME) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                            RoleDestination.TECHNICIAN_APP -> {
                                navController.navigate(AppRoutes.TECHNICIAN_HOME) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                            RoleDestination.WEB_ONLY_GATE -> {
                                navController.navigate(AppRoutes.WEB_ONLY_GATE) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                            RoleDestination.UNAUTHENTICATED -> {
                                navController.navigate(AppRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    }
                }
                is AuthNavEvent.NavigateToVerifyEmail -> {
                    navController.navigate("${AppRoutes.VERIFY_EMAIL}?email=${event.email}")
                }
                is AuthNavEvent.NavigateToLogin -> {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(AppRoutes.LOGIN) {
            if (BuildConfig.APP_FLAVOR == "TECHNICIAN") {
                TechLoginScreen(
                    viewModel = authViewModel,
                    onNavigateToForgotPassword = { navController.navigate(AppRoutes.FORGOT_PASSWORD) }
                )
            } else {
                LoginScreen(
                    viewModel = authViewModel,
                    onNavigateToRegister = { navController.navigate(AppRoutes.REGISTER) },
                    onNavigateToForgotPassword = { navController.navigate(AppRoutes.FORGOT_PASSWORD) }
                )
            }
        }

        composable(AppRoutes.REGISTER) {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable(
            route = "${AppRoutes.VERIFY_EMAIL}?email={email}",
            arguments = listOf(
                navArgument("email") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            VerifyAndForgotScreen(
                initialMode = VerifyMode.VERIFY_EMAIL,
                initialEmail = email,
                viewModel = authViewModel,
                onNavigateToLogin = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoutes.FORGOT_PASSWORD) {
            if (BuildConfig.APP_FLAVOR == "TECHNICIAN") {
                TechForgotPasswordScreen(
                    viewModel = authViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            } else {
                VerifyAndForgotScreen(
                    initialMode = VerifyMode.FORGOT_PASSWORD,
                    viewModel = authViewModel,
                    onNavigateToLogin = { navController.popBackStack() }
                )
            }
        }

        composable(AppRoutes.WEB_ONLY_GATE) {
            if (BuildConfig.APP_FLAVOR == "TECHNICIAN") {
                TechRoleGateScreen(
                    onLogout = {
                        runBlocking { tokenSessionManager.clearSession() }
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            } else {
                WebOnlyRoleGateScreen(
                    onLogout = {
                        runBlocking { tokenSessionManager.clearSession() }
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }

        composable(AppRoutes.CUSTOMER_ROLE_GATE) {
            val roles = JwtRoleParser.extractRoles(tokenSessionManager.getAccessToken())
            CustomerRoleGateScreen(
                roles = roles,
                onLogout = {
                    runBlocking { tokenSessionManager.clearSession() }
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // ==========================================
        // CUSTOMER SUPER-APP MAIN SCAFFOLD (5 TABS)
        // ==========================================
        composable(AppRoutes.CUSTOMER_HOME) {
            var currentTab by remember { mutableStateOf(CustomerTab.HOME) }

            CustomerMainScaffold(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                cartBadgeCount = cartItems.sumOf { it.quantity },
                notificationBadgeCount = 2
            ) {
                when (currentTab) {
                    CustomerTab.HOME -> {
                        SuperAppHomeScreen(
                            viewModel = homeViewModel,
                            cartItemCount = cartItems.sumOf { it.quantity },
                            notificationCount = 2,
                            onNavigateToSearch = { navController.navigate(AppRoutes.CUSTOMER_PRODUCT_SEARCH) },
                            onNavigateToCart = { navController.navigate(AppRoutes.CUSTOMER_CART_CHECKOUT) },
                            onNavigateToNotifications = { navController.navigate(AppRoutes.CUSTOMER_NOTIFICATIONS) },
                            onNavigateToProductDetail = { productId ->
                                navController.navigate("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/$productId")
                            },
                            onNavigateToServiceDetail = { serviceId ->
                                navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$serviceId")
                            },
                            onQuickActionClick = { action ->
                                when (action) {
                                    "BOOK_REPAIR" -> currentTab = CustomerTab.SERVICES
                                    "BUY_PARTS" -> navController.navigate(AppRoutes.CUSTOMER_PRODUCT_SEARCH)
                                    "MY_DEVICES" -> currentTab = CustomerTab.DEVICES
                                    "PROMOTIONS" -> navController.navigate(AppRoutes.CUSTOMER_NOTIFICATIONS)
                                }
                            },
                            onAddToCartClick = { product ->
                                cartManager.addProduct(product, 1)
                            }
                        )
                    }
                    CustomerTab.DEVICES -> {
                        ApplianceInventoryListScreen(
                            viewModel = householdViewModel,
                            onNavigateToAddAppliance = { householdId ->
                                navController.navigate("${AppRoutes.CUSTOMER_ADD_APPLIANCE}/$householdId")
                            },
                            onNavigateToApplianceDetail = { deviceId ->
                                navController.navigate("${AppRoutes.CUSTOMER_APPLIANCE_DETAIL}/$deviceId")
                            },
                            onNavigateToMaintenanceBooking = { devId ->
                                navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?deviceId=${devId ?: ""}")
                            }
                        )
                    }
                    CustomerTab.SERVICES -> {
                        ServiceCatalogScreen(
                            viewModel = bookingViewModel,
                            onBackClick = { currentTab = CustomerTab.HOME },
                            onServiceSelected = { serviceId, providerId ->
                                navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$serviceId&preferredProviderId=${providerId ?: ""}")
                            },
                            onProviderClick = { providerId ->
                                navController.navigate("${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/$providerId")
                            }
                        )
                    }
                    CustomerTab.ACTIVITY -> {
                        CustomerActivityListScreen(
                            viewModel = activityViewModel,
                            onNavigateToBookingDetail = { bookingId ->
                                navController.navigate("${AppRoutes.CUSTOMER_BOOKING_DETAIL}/$bookingId")
                            },
                            onNavigateToOrderReturn = { orderId, lineId ->
                                navController.navigate("${AppRoutes.CUSTOMER_ORDER_RETURN}/$orderId/$lineId")
                            },
                            onNavigateToPayOrder = { orderId ->
                                checkoutViewModel.checkout("Địa chỉ khách hàng")
                            }
                        )
                    }
                    CustomerTab.PROFILE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Tài khoản khách hàng", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Spacer(Modifier.height(8.dp))
                                Text("Phiên bản HomeCare Super-App v1.0.0", color = Color.Gray, fontSize = 13.sp)
                                Spacer(Modifier.height(24.dp))
                                Button(
                                    onClick = {
                                        runBlocking { tokenSessionManager.clearSession() }
                                        navController.navigate(AppRoutes.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Đăng xuất tài khoản")
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // CHI TIẾT SẢN PHẨM & TÌM KIẾM
        // ==========================================
        composable(
            route = "${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.StringType })
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId") ?: ""
            ProductDetailScreen(
                productId = productId,
                repository = CustomerDependencies.commerceRepository,
                cartManager = cartManager,
                onBackClick = { navController.popBackStack() },
                onNavigateToCart = { navController.navigate(AppRoutes.CUSTOMER_CART_CHECKOUT) }
            )
        }

        composable(AppRoutes.CUSTOMER_PRODUCT_SEARCH) {
            ProductSearchCatalogScreen(
                repository = CustomerDependencies.commerceRepository,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToProductDetail = { productId ->
                    navController.navigate("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/$productId")
                },
                onAddToCart = { product ->
                    cartManager.addProduct(product, 1)
                }
            )
        }

        composable(AppRoutes.CUSTOMER_CART_CHECKOUT) {
            CartCheckoutScreen(
                viewModel = checkoutViewModel,
                onBackClick = { navController.popBackStack() },
                onPaymentSuccess = { orderId ->
                    navController.navigate("${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=$orderId&status=00")
                }
            )
        }

        // ==========================================
        // VNPAY RESULT DEEP LINK (homecare://payment-result)
        // ==========================================
        composable(
            route = "${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId={orderId}&status={status}",
            arguments = listOf(
                navArgument("orderId") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("status") {
                    type = NavType.StringType
                    defaultValue = "00"
                }
            ),
            deepLinks = listOf(
                navDeepLink { uriPattern = "homecare://payment-result?orderId={orderId}&status={status}" },
                navDeepLink { uriPattern = "homecare://payment-result" }
            )
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: "ord-current"
            val status = backStackEntry.arguments?.getString("status") ?: "00"
            val isSuccess = status == "00" || status.equals("PAID", ignoreCase = true)

            VnpayPaymentResultScreen(
                orderId = orderId,
                isSuccess = isSuccess,
                onNavigateToHome = {
                    navController.navigate(AppRoutes.CUSTOMER_HOME) {
                        popUpTo(AppRoutes.CUSTOMER_HOME) { inclusive = true }
                    }
                },
                onNavigateToAppliances = {
                    navController.navigate(AppRoutes.CUSTOMER_HOME) {
                        popUpTo(AppRoutes.CUSTOMER_HOME) { inclusive = true }
                    }
                },
                onRetryPayment = {
                    navController.popBackStack()
                }
            )
        }

        // ==========================================
        // THIẾT BỊ & HỘ GIA ĐÌNH
        // ==========================================
        composable(
            route = "${AppRoutes.CUSTOMER_ADD_APPLIANCE}/{householdId}",
            arguments = listOf(navArgument("householdId") { type = NavType.StringType })
        ) { backStackEntry ->
            val householdId = backStackEntry.arguments?.getString("householdId") ?: ""
            AddApplianceScreen(
                householdId = householdId,
                viewModel = householdViewModel,
                onBackClick = { navController.popBackStack() },
                onDeviceCreated = { deviceId ->
                    navController.popBackStack()
                    navController.navigate("${AppRoutes.CUSTOMER_APPLIANCE_DETAIL}/$deviceId")
                }
            )
        }

        composable(
            route = "${AppRoutes.CUSTOMER_APPLIANCE_DETAIL}/{deviceId}",
            arguments = listOf(navArgument("deviceId") { type = NavType.StringType })
        ) { backStackEntry ->
            val deviceId = backStackEntry.arguments?.getString("deviceId") ?: ""
            ApplianceDetailScreen(
                deviceId = deviceId,
                viewModel = householdViewModel,
                onBackClick = { navController.popBackStack() },
                onClaimWarrantyClick = { devId, warId ->
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=srv-warranty&deviceId=$devId&warrantyId=$warId")
                },
                onBookMaintenanceClick = { devId ->
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?deviceId=$devId")
                }
            )
        }

        // ==========================================
        // DỊCH VỤ & ĐẶT LỊCH AI AUTO-DISPATCH
        // ==========================================
        composable(AppRoutes.CUSTOMER_SERVICE_CATALOG) {
            ServiceCatalogScreen(
                viewModel = bookingViewModel,
                onBackClick = { navController.popBackStack() },
                onServiceSelected = { serviceId, providerId ->
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$serviceId&preferredProviderId=${providerId ?: ""}")
                },
                onProviderClick = { providerId ->
                    navController.navigate("${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/$providerId")
                }
            )
        }

        composable(
            route = "${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/{providerId}",
            arguments = listOf(navArgument("providerId") { type = NavType.StringType })
        ) { backStackEntry ->
            val providerId = backStackEntry.arguments?.getString("providerId") ?: ""
            ProviderDetailScreen(
                providerId = providerId,
                repository = CustomerDependencies.bookingRepository,
                onBackClick = { navController.popBackStack() },
                onServiceSelected = { serviceId, prvId ->
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$serviceId&preferredProviderId=$prvId")
                }
            )
        }

        composable(
            route = "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId={serviceId}&deviceId={deviceId}&warrantyId={warrantyId}&preferredProviderId={preferredProviderId}",
            arguments = listOf(
                navArgument("serviceId") {
                    type = NavType.StringType
                    defaultValue = "srv-01"
                },
                navArgument("deviceId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("warrantyId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("preferredProviderId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val serviceId = backStackEntry.arguments?.getString("serviceId") ?: "srv-01"
            val deviceId = backStackEntry.arguments?.getString("deviceId")
            val warrantyId = backStackEntry.arguments?.getString("warrantyId")
            val preferredProviderId = backStackEntry.arguments?.getString("preferredProviderId")

            BookingCreateAutoDispatchScreen(
                serviceId = serviceId,
                deviceId = deviceId,
                warrantyId = warrantyId,
                preferredProviderId = preferredProviderId,
                viewModel = bookingViewModel,
                onBackClick = { navController.popBackStack() },
                onBookingCreated = { bookingId ->
                    navController.popBackStack()
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_DETAIL}/$bookingId")
                }
            )
        }

        composable(
            route = "${AppRoutes.CUSTOMER_BOOKING_DETAIL}/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            BookingDetailScreen(
                bookingId = bookingId,
                viewModel = activityViewModel,
                onBackClick = { navController.popBackStack() },
                onNavigateToReview = { bId ->
                    navController.navigate("${AppRoutes.CUSTOMER_REVIEW}/$bId")
                }
            )
        }

        composable(
            route = "${AppRoutes.CUSTOMER_ORDER_RETURN}/{orderId}/{lineId}",
            arguments = listOf(
                navArgument("orderId") { type = NavType.StringType },
                navArgument("lineId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
            val lineId = backStackEntry.arguments?.getString("lineId") ?: ""
            OrderReturnRequestScreen(
                orderId = orderId,
                lineId = lineId,
                commerceRepository = CustomerDependencies.commerceRepository,
                onBackClick = { navController.popBackStack() },
                onReturnSubmitted = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "${AppRoutes.CUSTOMER_REVIEW}/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            ReviewSubmitScreen(
                bookingId = bookingId,
                onBackClick = { navController.popBackStack() },
                onReviewSubmitted = {
                    navController.popBackStack()
                }
            )
        }

        composable(AppRoutes.CUSTOMER_NOTIFICATIONS) {
            NotificationInboxScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.TECHNICIAN_HOME) {
            var activeExecutionBookingId by remember { mutableStateOf<String?>(null) }
            var activeExecutionKind by remember { mutableStateOf("ARRIVED") }
            var activeEditScheduleWindow by remember { mutableStateOf<ScheduleWindowDto?>(null) }
            var isScheduleEditorOpen by remember { mutableStateOf(false) }

            val executionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val scheduleSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val techUiState by techJobViewModel.uiState.collectAsState()
            val schedUiState by techScheduleViewModel.uiState.collectAsState()

            TechnicianMainScaffold(
                isShiftOnline = techUiState.isShiftOnline,
                onToggleShiftOnline = { techJobViewModel.toggleShiftOnline() },
                unreadNotificationCount = 1,
                onNavigateToNotifications = {
                    navController.navigate(AppRoutes.TECHNICIAN_NOTIFICATIONS)
                }
            ) { selectedTab ->
                when (selectedTab) {
                    0 -> TechJobDashboardScreen(
                        viewModel = techJobViewModel,
                        onNavigateToJobDetail = { bookingId ->
                            navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
                        },
                        onStartJobDirectly = { bookingId ->
                            activeExecutionBookingId = bookingId
                            activeExecutionKind = "ARRIVED"
                        }
                    )
                    1 -> TechScheduleCalendarScreen(
                        viewModel = techScheduleViewModel,
                        onOpenScheduleEditor = { window ->
                            activeEditScheduleWindow = window
                            isScheduleEditorOpen = true
                        }
                    )
                    2 -> TechServiceHistoryScreen(
                        viewModel = techJobViewModel,
                        onNavigateToJobDetail = { bookingId ->
                            navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
                        },
                        onNavigateToTimeline = { bookingId ->
                            navController.navigate("${AppRoutes.TECHNICIAN_TIMELINE}/$bookingId")
                        }
                    )
                    3 -> TechProfileScreen(
                        onLogout = {
                            runBlocking { tokenSessionManager.clearSession() }
                            navController.navigate(AppRoutes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                if (activeExecutionBookingId != null) {
                    TechWorkExecutionSheet(
                        sheetState = executionSheetState,
                        bookingId = activeExecutionBookingId!!,
                        actionKind = activeExecutionKind,
                        isLoading = techUiState.isLoading,
                        onDismiss = { activeExecutionBookingId = null },
                        onSubmit = { kind, note, extraCost ->
                            techJobViewModel.updateProgress(activeExecutionBookingId!!, kind, note, extraCost) {
                                activeExecutionBookingId = null
                            }
                        }
                    )
                }

                if (isScheduleEditorOpen) {
                    TechScheduleEditorSheet(
                        sheetState = scheduleSheetState,
                        initialWindow = activeEditScheduleWindow,
                        isLoading = schedUiState.isLoading,
                        onDismiss = { isScheduleEditorOpen = false },
                        onSave = { window ->
                            techScheduleViewModel.addOrUpdateSchedule(window) {
                                isScheduleEditorOpen = false
                            }
                        }
                    )
                }
            }
        }

        composable(
            route = "${AppRoutes.TECHNICIAN_JOB_DETAIL}/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            var activeSheetKind by remember { mutableStateOf<String?>(null) }
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val techUiState by techJobViewModel.uiState.collectAsState()

            TechJobDetailScreen(
                bookingId = bookingId,
                viewModel = techJobViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenExecutionSheet = { kind -> activeSheetKind = kind },
                onNavigateToTimeline = { bId -> navController.navigate("${AppRoutes.TECHNICIAN_TIMELINE}/$bId") }
            )

            if (activeSheetKind != null) {
                TechWorkExecutionSheet(
                    sheetState = sheetState,
                    bookingId = bookingId,
                    actionKind = activeSheetKind!!,
                    isLoading = techUiState.isLoading,
                    onDismiss = { activeSheetKind = null },
                    onSubmit = { kind, note, extraCost ->
                        techJobViewModel.updateProgress(bookingId, kind, note, extraCost) {
                            activeSheetKind = null
                        }
                    }
                )
            }
        }

        composable(
            route = "${AppRoutes.TECHNICIAN_TIMELINE}/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            TechJobTimelineScreen(
                bookingId = bookingId,
                viewModel = techJobViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.TECHNICIAN_NOTIFICATIONS) {
            TechNotificationInboxScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToJobDetail = { bookingId ->
                    navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
                }
            )
        }
    }
}
