package com.tanh.homecare_mobile.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.RoleDestination
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.core.notification.NotificationApiService
import com.tanh.homecare_mobile.core.notification.NotificationRepository
import com.tanh.homecare_mobile.feature.auth.AuthNavEvent
import com.tanh.homecare_mobile.feature.auth.AuthViewModel
import com.tanh.homecare_mobile.feature.auth.CustomerRoleGateScreen
import com.tanh.homecare_mobile.feature.auth.LoginScreen
import com.tanh.homecare_mobile.feature.auth.RegisterScreen
import com.tanh.homecare_mobile.feature.auth.VerifyAndForgotScreen
import com.tanh.homecare_mobile.feature.auth.VerifyMode
import com.tanh.homecare_mobile.feature.auth.WebOnlyRoleGateScreen
import com.tanh.homecare_mobile.feature.customer.CustomerDependencies
import com.tanh.homecare_mobile.feature.technician.TechnicianDependencies
import com.tanh.homecare_mobile.feature.technician.auth.TechForgotPasswordScreen
import com.tanh.homecare_mobile.feature.technician.auth.TechLoginScreen
import com.tanh.homecare_mobile.feature.technician.auth.TechRoleGateScreen
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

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
@Suppress("KotlinConstantConditions")
private fun isTechnicianFlavor(): Boolean = BuildConfig.APP_FLAVOR == "TECHNICIAN"

@Suppress("KotlinConstantConditions")
private fun isCustomerFlavor(): Boolean = BuildConfig.APP_FLAVOR == "CUSTOMER"

internal fun NavHostController.safePopBackStack(fallbackRoute: String? = null) {
    val currentState = currentBackStackEntry?.lifecycle?.currentState
    if (currentState != null && !currentState.isAtLeast(Lifecycle.State.RESUMED)) {
        return
    }
    if (previousBackStackEntry != null) {
        popBackStack()
    } else if (!fallbackRoute.isNullOrBlank()) {
        navigate(fallbackRoute) {
            popUpTo(graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
}

@Composable
fun AppNavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    tokenSessionManager: TokenSessionManager,
    startDestination: String = AppRoutes.LOGIN,
    modifier: Modifier = Modifier
) {
    val homeViewModel = remember { CustomerDependencies.provideHomeViewModel() }
    val checkoutViewModel = remember { CustomerDependencies.provideCheckoutViewModel() }
    val householdViewModel = remember { CustomerDependencies.provideHouseholdViewModel() }
    val bookingViewModel = remember { CustomerDependencies.provideBookingViewModel() }
    val activityViewModel = remember { CustomerDependencies.provideActivityViewModel() }
    val cartManager = CustomerDependencies.cartManager

    val techJobViewModel = remember { TechnicianDependencies.provideJobViewModel() }
    val techScheduleViewModel = remember { TechnicianDependencies.provideScheduleViewModel() }

    val notificationRepository = remember {
        try {
            NotificationRepository(HomeCareApiClient.createService<NotificationApiService>())
        } catch (_: Exception) {
            null
        }
    }
    val unreadNotificationCount = if (notificationRepository != null) {
        notificationRepository.unreadCount.collectAsState().value
    } else {
        0
    }

    val coroutineScope = rememberCoroutineScope()
    val cartItems by cartManager.items.collectAsState()

    LaunchedEffect(Unit) {
        authViewModel.navEvents.collectLatest { event ->
            when (event) {
                is AuthNavEvent.NavigateToHome -> {
                    if (isTechnicianFlavor() && event.destination != RoleDestination.TECHNICIAN_APP) {
                        navController.navigate(AppRoutes.WEB_ONLY_GATE) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    } else if (isCustomerFlavor() && event.destination != RoleDestination.CUSTOMER_APP) {
                        navController.navigate(AppRoutes.CUSTOMER_ROLE_GATE) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    } else {
                        val targetRoute = when (event.destination) {
                            RoleDestination.CUSTOMER_APP -> AppRoutes.CUSTOMER_HOME
                            RoleDestination.TECHNICIAN_APP -> AppRoutes.TECHNICIAN_HOME
                            RoleDestination.WEB_ONLY_GATE -> AppRoutes.WEB_ONLY_GATE
                            RoleDestination.UNAUTHENTICATED -> AppRoutes.LOGIN
                        }
                        navController.navigate(targetRoute) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                }
                is AuthNavEvent.NavigateToVerifyEmail -> {
                    navController.navigate("${AppRoutes.VERIFY_EMAIL}?email=${event.email}")
                }
                is AuthNavEvent.NavigateToLogin -> {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(navController.graph.id) { inclusive = true }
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
            if (isTechnicianFlavor()) {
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
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(AppRoutes.FORGOT_PASSWORD) {
            if (isTechnicianFlavor()) {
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
            if (isTechnicianFlavor()) {
                TechRoleGateScreen(
                    onLogout = {
                        coroutineScope.launch {
                            runCatching { HomeCareSupabaseClient.auth.signOut() }
                            tokenSessionManager.clearSession()
                        }
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            } else {
                WebOnlyRoleGateScreen(
                    onLogout = {
                        coroutineScope.launch {
                            runCatching { HomeCareSupabaseClient.auth.signOut() }
                            tokenSessionManager.clearSession()
                        }
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(navController.graph.id) { inclusive = true }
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
                    coroutineScope.launch {
                        runCatching { HomeCareSupabaseClient.auth.signOut() }
                        tokenSessionManager.clearSession()
                    }
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        customerNavGraph(
            navController = navController,
            tokenSessionManager = tokenSessionManager,
            homeViewModel = homeViewModel,
            checkoutViewModel = checkoutViewModel,
            householdViewModel = householdViewModel,
            bookingViewModel = bookingViewModel,
            activityViewModel = activityViewModel,
            cartManager = cartManager,
            cartItemCount = cartItems.sumOf { it.quantity },
            notificationRepository = notificationRepository,
            unreadNotificationCount = unreadNotificationCount
        )

        technicianNavGraph(
            navController = navController,
            tokenSessionManager = tokenSessionManager,
            coroutineScope = coroutineScope,
            techJobViewModel = techJobViewModel,
            techScheduleViewModel = techScheduleViewModel,
            notificationRepository = notificationRepository,
            unreadNotificationCount = unreadNotificationCount
        )
    }
}
