package com.tanh.homecare_mobile.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tanh.homecare_mobile.BuildConfig.APP_FLAVOR
import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.RoleDestination
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.core.notification.NotificationApiService
import com.tanh.homecare_mobile.core.notification.NotificationRefreshBus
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
import com.tanh.homecare_mobile.feature.technician.auth.TechForgotPasswordScreen
import com.tanh.homecare_mobile.feature.technician.auth.TechLoginScreen
import com.tanh.homecare_mobile.feature.technician.auth.TechRoleGateScreen
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.onStart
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
    const val CUSTOMER_SERVICE_DETAIL = "customer_service_detail"
    const val CUSTOMER_PROVIDER_DETAIL = "customer_provider_detail"
    const val CUSTOMER_BOOKING_CREATE = "customer_booking_create"
    const val CUSTOMER_BOOKING_DETAIL = "customer_booking_detail"
    const val CUSTOMER_QUOTATION_REVIEW = "customer_quotation_review"
    const val CUSTOMER_ORDER_RETURN = "customer_order_return"
    const val CUSTOMER_REVIEW = "customer_review"
    const val CUSTOMER_NOTIFICATIONS = "customer_notifications"
    const val CUSTOMER_AI_ASSISTANT = "customer_ai_assistant"
    const val CUSTOMER_AI_HISTORY = "customer_ai_history"
    const val TECHNICIAN_HOME = "technician_home"
    const val TECHNICIAN_JOB_DETAIL = "technician_job_detail"
    const val TECHNICIAN_TIMELINE = "technician_timeline"
    const val TECHNICIAN_NOTIFICATIONS = "technician_notifications"

    fun customerHome(tab: String? = null): String =
        if (tab.isNullOrBlank()) CUSTOMER_HOME else "$CUSTOMER_HOME?tab=$tab"

    fun customerServiceCatalog(search: Boolean = false): String =
        if (search) "$CUSTOMER_SERVICE_CATALOG?search=true" else CUSTOMER_SERVICE_CATALOG

    fun customerBookingDetail(bookingId: String): String =
        "$CUSTOMER_BOOKING_DETAIL/$bookingId"
}

internal object GuestNavigationPolicy {
    private val PUBLIC_CUSTOMER_PREFIXES = listOf(
        AppRoutes.CUSTOMER_HOME,
        AppRoutes.CUSTOMER_SERVICE_CATALOG,
        AppRoutes.CUSTOMER_SERVICE_DETAIL,
        AppRoutes.CUSTOMER_PROVIDER_DETAIL,
        AppRoutes.CUSTOMER_PRODUCT_SEARCH,
        AppRoutes.CUSTOMER_PRODUCT_DETAIL
    )

    private val AUTH_ONLY_PREFIXES = listOf(
        AppRoutes.LOGIN,
        AppRoutes.REGISTER,
        AppRoutes.VERIFY_EMAIL,
        AppRoutes.FORGOT_PASSWORD,
        AppRoutes.WEB_ONLY_GATE,
        AppRoutes.CUSTOMER_ROLE_GATE
    )

    fun isGuestPublicCustomerRoute(route: String?): Boolean {
        if (route.isNullOrBlank()) return true
        return PUBLIC_CUSTOMER_PREFIXES.any { route == it || route.startsWith("$it/") || route.startsWith("$it?") }
    }

    fun resolvePostLoginDestination(pendingRoute: String?, isTechnicianFlavor: Boolean): String {
        if (isTechnicianFlavor) return AppRoutes.TECHNICIAN_HOME
        val candidate = pendingRoute?.trim()
        if (candidate.isNullOrBlank()) return AppRoutes.CUSTOMER_HOME
        if (AUTH_ONLY_PREFIXES.any { candidate.startsWith(it) }) return AppRoutes.CUSTOMER_HOME
        return candidate
    }
}

@Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
private fun isTechnicianFlavor(): Boolean = APP_FLAVOR == "TECHNICIAN"

@Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
private fun isCustomerFlavor(): Boolean = APP_FLAVOR == "CUSTOMER"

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
fun Modifier.AppNavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    tokenSessionManager: TokenSessionManager,
    startDestination: String = AppRoutes.LOGIN
) {
    val accessToken by tokenSessionManager.accessTokenFlow.collectAsState(
        initial = tokenSessionManager.getAccessToken()
    )
    val subject = remember(accessToken) {
        JwtRoleParser.sessionSubject(APP_FLAVOR, accessToken)
    }
    val models = remember(subject) { subject?.let { RoleViewModels() } }
    val roleSession = rememberUpdatedState(models)
    DisposableEffect(models) {
        onDispose { models?.clear() }
    }
    val cartManager = CustomerDependencies.cartManager

    val notificationRepository = remember(models) {
        try {
            models?.let { NotificationRepository(HomeCareApiClient.createService<NotificationApiService>()) }
        } catch (_: Exception) {
            null
        }
    }
    val notificationSession = rememberUpdatedState(notificationRepository)

    LaunchedEffect(notificationRepository) {
        val repo = notificationRepository ?: return@LaunchedEffect

        NotificationRefreshBus.events
            .onStart { emit(Unit) }
            .collectLatest {
                coroutineScope {
                    launch { repo.fetchUnreadCount() }
                    launch { repo.fetchNotifications() }
                }
            }
    }

    val coroutineScope = rememberCoroutineScope()
    var pendingPostLoginRoute by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(subject) {
        if (subject == null) {
            cartManager.clearLocalState()
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            val isAuthRoute = currentRoute == null ||
                currentRoute.startsWith(AppRoutes.LOGIN) ||
                currentRoute.startsWith(AppRoutes.REGISTER) ||
                currentRoute.startsWith(AppRoutes.VERIFY_EMAIL) ||
                currentRoute.startsWith(AppRoutes.FORGOT_PASSWORD) ||
                currentRoute.startsWith(AppRoutes.WEB_ONLY_GATE) ||
                currentRoute.startsWith(AppRoutes.CUSTOMER_ROLE_GATE)
            val isGuestAllowed = isCustomerFlavor() && GuestNavigationPolicy.isGuestPublicCustomerRoute(currentRoute)
            if (!isAuthRoute && !isGuestAllowed) {
                navController.navigate(if (isCustomerFlavor()) AppRoutes.CUSTOMER_HOME else AppRoutes.LOGIN) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        } else if (isCustomerFlavor()) {
            cartManager.clearLocalState()
            cartManager.syncFromServer()
        }
    }

    LaunchedEffect(Unit) {
        authViewModel.navEvents.collectLatest { event ->
            when (event) {
                is AuthNavEvent.NavigateToHome -> {
                    val token = tokenSessionManager.getAccessToken()
                    val destination = when {
                        JwtRoleParser.sessionSubject(APP_FLAVOR, token) != null -> {
                            val target = GuestNavigationPolicy.resolvePostLoginDestination(
                                pendingPostLoginRoute,
                                isTechnicianFlavor()
                            )
                            pendingPostLoginRoute = null
                            target
                        }
                        event.destination == RoleDestination.UNAUTHENTICATED -> AppRoutes.LOGIN
                        isTechnicianFlavor() -> AppRoutes.WEB_ONLY_GATE
                        else -> AppRoutes.CUSTOMER_ROLE_GATE
                    }
                    navController.navigate(destination) {
                        this.popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
                is AuthNavEvent.NavigateToVerifyEmail -> {
                    navController.navigate("${AppRoutes.VERIFY_EMAIL}?email=${event.email}")
                }
                is AuthNavEvent.NavigateToLogin -> {
                    navController.navigate(AppRoutes.LOGIN) {
                        this.popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    NavHost(
        modifier = this,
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
                        this.popUpTo(navController.graph.id) { inclusive = true }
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
                            this.popUpTo(navController.graph.id) { inclusive = true }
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
                            this.popUpTo(navController.graph.id) { inclusive = true }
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
                        this.popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        if (isCustomerFlavor()) customerNavGraph(
            navController = navController,
            tokenSessionManager = tokenSessionManager,
            session = roleSession,
            cartManager = cartManager,
            notificationSession = notificationSession,
            onRequireLogin = { targetRoute ->
                pendingPostLoginRoute = targetRoute
                navController.navigate(AppRoutes.LOGIN) {
                    launchSingleTop = true
                }
            }
        )

        if (isTechnicianFlavor()) technicianNavGraph(
            navController = navController,
            tokenSessionManager = tokenSessionManager,
            coroutineScope = coroutineScope,
            session = roleSession,
            notificationSession = notificationSession
        )
    }
}
