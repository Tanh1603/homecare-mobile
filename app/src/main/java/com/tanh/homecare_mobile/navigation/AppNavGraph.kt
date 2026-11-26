package com.tanh.homecare_mobile.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.launch
import com.tanh.homecare_mobile.feature.customer.profile.CustomerProfileScreen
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
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.core.notification.NotificationApiService
import com.tanh.homecare_mobile.core.notification.NotificationRepository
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
import com.tanh.homecare_mobile.feature.customer.household.AddressBookScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceDetailScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceInventoryListScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingCreateAutoDispatchScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDetailScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCatalogScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestQuotationScreen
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
    const val CUSTOMER_ADDRESS_BOOK = "customer_address_book"
    const val CUSTOMER_VNPAY_RESULT = "customer_vnpay_result"
    const val CUSTOMER_ADD_APPLIANCE = "customer_add_appliance"
    const val CUSTOMER_APPLIANCE_DETAIL = "customer_appliance_detail"
    const val CUSTOMER_SERVICE_CATALOG = "customer_service_catalog"
    const val CUSTOMER_PROVIDER_DETAIL = "customer_provider_detail"
    const val CUSTOMER_BOOKING_CREATE = "customer_booking_create"
    const val CUSTOMER_BOOKING_DETAIL = "customer_booking_detail"
    const val CUSTOMER_QUOTATION_REVIEW = "customer_quotation_review"
    const val CUSTOMER_ORDER_RETURN = "customer_order_return"
    const val CUSTOMER_REVIEW = "customer_review"
    const val CUSTOMER_NOTIFICATIONS = "customer_notifications"
    const val TECHNICIAN_HOME = "technician_home"
    const val TECHNICIAN_JOB_DETAIL = "technician_job_detail"
    const val TECHNICIAN_TIMELINE = "technician_timeline"
    const val TECHNICIAN_NOTIFICATIONS = "technician_notifications"
}

/**
 * Pop back stack an toàn trong Jetpack Compose Navigation:
 * - Chặn double-tap khi màn hình hiện tại không còn ở trạng thái RESUMED.
 * - Nếu còn previousBackStackEntry -> popBackStack() bình thường.
 * - Nếu stack rỗng (ví dụ mở trực tiếp từ Deep Link) và có [fallbackRoute] -> điều hướng sạch về [fallbackRoute] để tránh màn hình trắng / kẹt không quay lại được.
 */
private fun NavHostController.safePopBackStack(fallbackRoute: String? = null) {
    val currentState = currentBackStackEntry?.lifecycle?.currentState
    if (currentState != null && !currentState.isAtLeast(Lifecycle.State.RESUMED)) {
        return
    }
    if (previousBackStackEntry != null) {
        popBackStack()
    } else if (!fallbackRoute.isNullOrBlank()) {
        navigate(fallbackRoute) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    tokenSessionManager: TokenSessionManager,
    startDestination: String = AppRoutes.LOGIN,
    modifier: Modifier = Modifier
) {
    val homeViewModel by remember { lazy { CustomerDependencies.provideHomeViewModel() } }
    val checkoutViewModel by remember { lazy { CustomerDependencies.provideCheckoutViewModel() } }
    val householdViewModel by remember { lazy { CustomerDependencies.provideHouseholdViewModel() } }
    val bookingViewModel by remember { lazy { CustomerDependencies.provideBookingViewModel() } }
    val activityViewModel by remember { lazy { CustomerDependencies.provideActivityViewModel() } }
    val cartManager = CustomerDependencies.cartManager

    val techJobViewModel by remember { lazy { TechnicianDependencies.provideJobViewModel() } }
    val techScheduleViewModel by remember { lazy { TechnicianDependencies.provideScheduleViewModel() } }

    val notificationRepository = remember {
        try {
            NotificationRepository(HomeCareApiClient.createService<NotificationApiService>())
        } catch (_: Exception) {
            null
        }
    }
    val unreadNotificationCount = notificationRepository?.unreadCount?.collectAsState()?.value ?: 0

    val coroutineScope = rememberCoroutineScope()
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
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { it / 5 },
                animationSpec = tween(240, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(200))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(160))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { -it / 6 },
                animationSpec = tween(220, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(200))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { it / 5 },
                animationSpec = tween(220, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(180))
        }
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
                onNavigateToLogin = { navController.safePopBackStack(AppRoutes.LOGIN) }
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
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(AppRoutes.FORGOT_PASSWORD) {
            if (BuildConfig.APP_FLAVOR == "TECHNICIAN") {
                TechForgotPasswordScreen(
                    viewModel = authViewModel,
                    onNavigateBack = { navController.safePopBackStack(AppRoutes.LOGIN) }
                )
            } else {
                VerifyAndForgotScreen(
                    initialMode = VerifyMode.FORGOT_PASSWORD,
                    viewModel = authViewModel,
                    onNavigateToLogin = { navController.safePopBackStack(AppRoutes.LOGIN) }
                )
            }
        }

        composable(AppRoutes.WEB_ONLY_GATE) {
            if (BuildConfig.APP_FLAVOR == "TECHNICIAN") {
                TechRoleGateScreen(
                    onLogout = {
                        coroutineScope.launch { tokenSessionManager.clearSession() }
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            } else {
                WebOnlyRoleGateScreen(
                    onLogout = {
                        coroutineScope.launch { tokenSessionManager.clearSession() }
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
                    coroutineScope.launch { tokenSessionManager.clearSession() }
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
            var currentTab by rememberSaveable { mutableStateOf(CustomerTab.HOME) }

            BackHandler(enabled = currentTab != CustomerTab.HOME) {
                currentTab = CustomerTab.HOME
            }

            CustomerMainScaffold(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                cartBadgeCount = cartItems.sumOf { it.quantity },
                notificationBadgeCount = unreadNotificationCount
            ) { tab ->
                when (tab) {
                    CustomerTab.HOME -> {
                        SuperAppHomeScreen(
                            viewModel = homeViewModel,
                            cartItemCount = cartItems.sumOf { it.quantity },
                            notificationCount = unreadNotificationCount,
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
                                    "BOOK_REPAIR", "services" -> currentTab = CustomerTab.SERVICES
                                    "BUY_PARTS", "marketplace" -> navController.navigate(AppRoutes.CUSTOMER_PRODUCT_SEARCH)
                                    "MY_DEVICES", "devices" -> currentTab = CustomerTab.DEVICES
                                    "activity" -> currentTab = CustomerTab.ACTIVITY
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
                            onManageAddressesClick = {
                                navController.navigate(AppRoutes.CUSTOMER_ADDRESS_BOOK)
                            },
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
                                checkoutViewModel.payExistingOrder(orderId)
                            },
                            onNavigateToQuotationReview = { requestId ->
                                navController.navigate("${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/$requestId")
                            }
                        )
                    }
                    CustomerTab.PROFILE -> {
                        CustomerProfileScreen(
                            tokenSessionManager = tokenSessionManager,
                            onNavigateToLogin = {
                                navController.navigate(AppRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToDevices = { currentTab = CustomerTab.DEVICES },
                            onNavigateToServices = { currentTab = CustomerTab.SERVICES },
                            onNavigateToNotifications = { navController.navigate(AppRoutes.CUSTOMER_NOTIFICATIONS) },
                            onNavigateToForgotPassword = { navController.navigate(AppRoutes.FORGOT_PASSWORD) },
                            onNavigateToAddressBook = { navController.navigate(AppRoutes.CUSTOMER_ADDRESS_BOOK) }
                        )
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
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onNavigateToCart = { navController.navigate(AppRoutes.CUSTOMER_CART_CHECKOUT) }
            )
        }

        composable(AppRoutes.CUSTOMER_PRODUCT_SEARCH) {
            ProductSearchCatalogScreen(
                repository = CustomerDependencies.commerceRepository,
                onNavigateBack = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onNavigateToProductDetail = { productId ->
                    navController.navigate("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/$productId")
                },
                onAddToCart = { product ->
                    cartManager.addProduct(product, 1)
                }
            )
        }

        composable(AppRoutes.CUSTOMER_ADDRESS_BOOK) {
            AddressBookScreen(
                viewModel = householdViewModel,
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) }
            )
        }

        composable(AppRoutes.CUSTOMER_CART_CHECKOUT) {
            val hhState by householdViewModel.uiState.collectAsState()
            LaunchedEffect(Unit) { householdViewModel.loadAddresses() }
            CartCheckoutScreen(
                viewModel = checkoutViewModel,
                savedAddresses = hhState.addresses,
                onManageAddressesClick = { navController.navigate(AppRoutes.CUSTOMER_ADDRESS_BOOK) },
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onPaymentResult = { orderId, status ->
                    navController.navigate("${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=$orderId&status=$status") {
                        if (status == "00") {
                            popUpTo(AppRoutes.CUSTOMER_CART_CHECKOUT) { inclusive = true }
                        }
                    }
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
                onFetchPaymentStatus = { id ->
                    CustomerDependencies.commerceRepository.getOrder(id).getOrNull()?.paymentStatus
                },
                onNavigateToHome = {
                    navController.navigate(AppRoutes.CUSTOMER_HOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToAppliances = {
                    navController.navigate(AppRoutes.CUSTOMER_HOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onRetryPayment = {
                    navController.safePopBackStack(AppRoutes.CUSTOMER_HOME)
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
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onDeviceCreated = { deviceId ->
                    navController.navigate("${AppRoutes.CUSTOMER_APPLIANCE_DETAIL}/$deviceId") {
                        popUpTo("${AppRoutes.CUSTOMER_ADD_APPLIANCE}/{householdId}") { inclusive = true }
                        launchSingleTop = true
                    }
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
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onClaimWarrantyClick = { devId, warId ->
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?deviceId=$devId&warrantyId=$warId")
                },
                onBookMaintenanceClick = { devId ->
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?deviceId=$devId")
                },
                onBuyCompatiblePartClick = { product, devId ->
                    checkoutViewModel.cartManager.clearAndAdd(product, 1, targetDeviceId = devId)
                    navController.navigate(AppRoutes.CUSTOMER_CART_CHECKOUT)
                }
            )
        }

        // ==========================================
        // DỊCH VỤ & ĐẶT LỊCH AI AUTO-DISPATCH
        // ==========================================
        composable(AppRoutes.CUSTOMER_SERVICE_CATALOG) {
            ServiceCatalogScreen(
                viewModel = bookingViewModel,
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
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
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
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
                    defaultValue = ""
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
            val serviceId = backStackEntry.arguments?.getString("serviceId").orEmpty()
            val deviceId = backStackEntry.arguments?.getString("deviceId")?.takeIf { it.isNotBlank() }
            val warrantyId = backStackEntry.arguments?.getString("warrantyId")?.takeIf { it.isNotBlank() }
            val preferredProviderId = backStackEntry.arguments?.getString("preferredProviderId")?.takeIf { it.isNotBlank() }

            val hhState by householdViewModel.uiState.collectAsState()
            LaunchedEffect(Unit) { householdViewModel.loadAddresses() }

            BookingCreateAutoDispatchScreen(
                serviceId = serviceId,
                deviceId = deviceId,
                warrantyId = warrantyId,
                preferredProviderId = preferredProviderId,
                viewModel = bookingViewModel,
                savedAddresses = hhState.addresses,
                onManageAddressesClick = { navController.navigate(AppRoutes.CUSTOMER_ADDRESS_BOOK) },
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onBookingCreated = { bookingId ->
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_DETAIL}/$bookingId") {
                        popUpTo(
                            "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId={serviceId}&deviceId={deviceId}&warrantyId={warrantyId}&preferredProviderId={preferredProviderId}"
                        ) { inclusive = true }
                        launchSingleTop = true
                    }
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
                householdViewModel = householdViewModel,
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onNavigateToReview = { bId ->
                    navController.navigate("${AppRoutes.CUSTOMER_REVIEW}/$bId")
                }
            )
        }

        composable(
            route = "${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/{requestId}",
            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
        ) { backStackEntry ->
            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
            ServiceRequestQuotationScreen(
                requestId = requestId,
                viewModel = bookingViewModel,
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onBookingCreated = { bookingId ->
                    navController.navigate("${AppRoutes.CUSTOMER_BOOKING_DETAIL}/$bookingId") {
                        popUpTo("${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/{requestId}") { inclusive = true }
                        launchSingleTop = true
                    }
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
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onReturnSubmitted = {
                    navController.safePopBackStack(AppRoutes.CUSTOMER_HOME)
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
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
                onReviewSubmitted = {
                    navController.safePopBackStack(AppRoutes.CUSTOMER_HOME)
                }
            )
        }

        composable(AppRoutes.CUSTOMER_NOTIFICATIONS) {
            NotificationInboxScreen(
                repository = notificationRepository,
                onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) }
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
                unreadNotificationCount = unreadNotificationCount,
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
                        repository = TechnicianDependencies.technicianRepository,
                        onLogout = {
                            coroutineScope.launch { tokenSessionManager.clearSession() }
                            navController.navigate(AppRoutes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                if (activeExecutionBookingId != null) {
                    val activeExecJob = techUiState.assignedJobs.firstOrNull { it.id == activeExecutionBookingId }
                        ?: techUiState.activeJob
                    TechWorkExecutionSheet(
                        sheetState = executionSheetState,
                        bookingId = activeExecutionBookingId!!,
                        actionKind = activeExecutionKind,
                        isLoading = techUiState.isLoading,
                        hasPendingExtraCostApproval = activeExecJob?.hasPendingExtraCostApproval == true,
                        onUploadEvidence = { fileName, contentType, bytes, onUploaded ->
                            techJobViewModel.uploadEvidence(activeExecutionBookingId!!, fileName, contentType, bytes, onUploaded)
                        },
                        onDismiss = { activeExecutionBookingId = null },
                        onSubmit = { kind, note, extraCost, evidenceIds, partSource, partOrderLineId ->
                            techJobViewModel.updateProgress(activeExecutionBookingId!!, kind, note, extraCost, evidenceIds, partSource, partOrderLineId) {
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
                onNavigateBack = { navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME) },
                onOpenExecutionSheet = { kind -> activeSheetKind = kind },
                onNavigateToTimeline = { bId -> navController.navigate("${AppRoutes.TECHNICIAN_TIMELINE}/$bId") }
            )

            if (activeSheetKind != null) {
                TechWorkExecutionSheet(
                    sheetState = sheetState,
                    bookingId = bookingId,
                    actionKind = activeSheetKind!!,
                    isLoading = techUiState.isLoading,
                    hasPendingExtraCostApproval = techUiState.activeJob?.hasPendingExtraCostApproval == true,
                    onUploadEvidence = { fileName, contentType, bytes, onUploaded ->
                        techJobViewModel.uploadEvidence(bookingId, fileName, contentType, bytes, onUploaded)
                    },
                    onDismiss = { activeSheetKind = null },
                    onSubmit = { kind, note, extraCost, evidenceIds, partSource, partOrderLineId ->
                        techJobViewModel.updateProgress(bookingId, kind, note, extraCost, evidenceIds, partSource, partOrderLineId) {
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
                onNavigateBack = { navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME) }
            )
        }

        composable(AppRoutes.TECHNICIAN_NOTIFICATIONS) {
            TechNotificationInboxScreen(
                repository = notificationRepository,
                onNavigateBack = { navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME) },
                onNavigateToJobDetail = { bookingId ->
                    navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
                }
            )
        }
    }
}
