package com.tanh.homecare_mobile.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.tanh.homecare_mobile.BuildConfig.APP_FLAVOR
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.notification.NotificationRepository
import com.tanh.homecare_mobile.core.notification.resolveCustomerNotificationRoute
import com.tanh.homecare_mobile.feature.customer.CustomerDependencies
import com.tanh.homecare_mobile.feature.customer.CustomerMainScaffold
import com.tanh.homecare_mobile.feature.customer.CustomerTab
import com.tanh.homecare_mobile.feature.customer.activity.BookingDetailScreen
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityListScreen
import com.tanh.homecare_mobile.feature.customer.activity.NotificationInboxScreen
import com.tanh.homecare_mobile.feature.customer.activity.OrderReturnRequestScreen
import com.tanh.homecare_mobile.feature.customer.activity.ReviewSubmitScreen
import com.tanh.homecare_mobile.feature.customer.ai.AiAssistantScreen
import com.tanh.homecare_mobile.feature.customer.ai.AiConversationHistoryScreen
import com.tanh.homecare_mobile.feature.customer.ai.AiInChatBookingResult
import com.tanh.homecare_mobile.feature.customer.ai.AiNativeDestination
import com.tanh.homecare_mobile.feature.customer.commerce.CartCheckoutScreen
import com.tanh.homecare_mobile.feature.customer.commerce.CartManager
import com.tanh.homecare_mobile.feature.customer.commerce.CheckoutUiState
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDetailScreen
import com.tanh.homecare_mobile.feature.customer.commerce.ProductSearchCatalogScreen
import com.tanh.homecare_mobile.feature.customer.commerce.VnpayPaymentResultScreen
import com.tanh.homecare_mobile.feature.customer.commerce.VnpayPaymentWebViewScreen
import com.tanh.homecare_mobile.feature.customer.commerce.resolveOrderPaymentVerificationStatus
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeScreen
import com.tanh.homecare_mobile.feature.customer.household.AddApplianceScreen
import com.tanh.homecare_mobile.feature.customer.household.AddressBookScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceDetailScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceInventoryListScreen
import com.tanh.homecare_mobile.feature.customer.household.CreateMaintenanceScheduleRequest
import com.tanh.homecare_mobile.feature.customer.household.UpdateMaintenanceScheduleRequest
import com.tanh.homecare_mobile.feature.customer.profile.CustomerProfileScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingCreateAutoDispatchScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.CatalogPresentation
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDetailScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.RecentServiceSearchStore
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCatalogScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceDetailScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestQuotationScreen
import kotlinx.coroutines.launch

internal fun NavGraphBuilder.customerNavGraph(
    navController: NavHostController,
    tokenSessionManager: TokenSessionManager,
    session: State<RoleViewModels?>,
    cartManager: CartManager,
    notificationSession: State<NotificationRepository?>,
    onRequireLogin: (String?) -> Unit = {}
) {
    composable(AppRoutes.CUSTOMER_HOME) { backStackEntry ->
        val activeSession = session.value
        if (activeSession == null) {
            var guestTab by rememberSaveable { mutableStateOf(CustomerTab.HOME) }
            val guestHomeListState = rememberLazyListState()
            val guestServicesListState = rememberLazyListState()
            val guestHomeVm = remember {
                com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeViewModel(
                    CustomerDependencies.commerceRepository,
                    CustomerDependencies.bookingRepository
                )
            }
            val guestBookingVm = remember {
                BookingViewModel(
                    CustomerDependencies.bookingRepository,
                    householdRepository = null
                )
            }
            CustomerMainScaffold(
                currentTab = guestTab,
                onTabSelected = { tab ->
                    when (tab) {
                        CustomerTab.HOME, CustomerTab.SERVICES -> guestTab = tab
                        else -> onRequireLogin(AppRoutes.CUSTOMER_HOME)
                    }
                },
                cartBadgeCount = 0,
                notificationBadgeCount = 0
            ) { tab ->
                when (tab) {
                    CustomerTab.SERVICES -> ServiceCatalogScreen(
                        viewModel = guestBookingVm,
                        presentation = CatalogPresentation.Tab,
                        listState = guestServicesListState,
                        onBackClick = { guestTab = CustomerTab.HOME },
                        onServiceSelected = { serviceId, providerId ->
                            onRequireLogin("${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$serviceId&preferredProviderId=${providerId ?: ""}")
                        },
                        onServiceDetailClick = { serviceId ->
                            navController.navigate("${AppRoutes.CUSTOMER_SERVICE_DETAIL}/$serviceId")
                        },
                        onProviderClick = { providerId ->
                            navController.navigate("${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/$providerId")
                        }
                    )
                    else -> SuperAppHomeScreen(
                        viewModel = guestHomeVm,
                        cartItemCount = 0,
                        notificationCount = 0,
                        listState = guestHomeListState,
                        onNavigateToServiceSearch = {
                            navController.navigate(AppRoutes.customerServiceCatalog(search = true))
                        },
                        onNavigateToAiAssistant = { onRequireLogin(AppRoutes.CUSTOMER_AI_ASSISTANT) },
                        onNavigateToProductSearch = { navController.navigate(AppRoutes.CUSTOMER_PRODUCT_SEARCH) },
                        onNavigateToCart = { onRequireLogin(AppRoutes.CUSTOMER_CART_CHECKOUT) },
                        onNavigateToNotifications = { onRequireLogin(AppRoutes.CUSTOMER_NOTIFICATIONS) },
                        onNavigateToProductDetail = { productId ->
                            navController.navigate("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/$productId")
                        },
                        onNavigateToServiceDetail = { serviceId ->
                            navController.navigate("${AppRoutes.CUSTOMER_SERVICE_DETAIL}/$serviceId")
                        },
                        onNavigateToServices = { guestTab = CustomerTab.SERVICES },
                        onNavigateToBookingDetail = { onRequireLogin(AppRoutes.CUSTOMER_HOME) },
                        onNavigateToActivity = { onRequireLogin(AppRoutes.CUSTOMER_HOME) },
                        onQuickActionClick = { action ->
                            when (action) {
                                "BOOK_REPAIR", "services" -> guestTab = CustomerTab.SERVICES
                                "BUY_PARTS", "marketplace" -> navController.navigate(AppRoutes.CUSTOMER_PRODUCT_SEARCH)
                                else -> onRequireLogin(AppRoutes.CUSTOMER_HOME)
                            }
                        },
                        onAddToCartClick = { product ->
                            onRequireLogin("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/${product.id}")
                        }
                    )
                }
            }
            return@composable
        }

        key(activeSession) { with(activeSession) {
        val unreadNotificationCount = notificationSession.value?.unreadCount?.collectAsState()?.value ?: 0
        val cartItems by cartManager.items.collectAsState()
        val cartItemCount = cartItems.sumOf { it.quantity }
        val checkoutViewModel = model(CustomerDependencies::provideCheckoutViewModel)
        val activityViewModel = model(CustomerDependencies::provideActivityViewModel)
        val householdViewModel = model(CustomerDependencies::provideHouseholdViewModel)
        val checkoutUiState by checkoutViewModel.uiState.collectAsState()
        val homeContext = LocalContext.current

        var currentTab by rememberSaveable { mutableStateOf(CustomerTab.HOME) }
        val homeListState = rememberLazyListState()
        val servicesListState = rememberLazyListState()
        val activityListState = rememberLazyListState()
        var pendingServiceCategoryHint by rememberSaveable { mutableStateOf<String?>(null) }
        var hasPendingServiceCategoryReset by rememberSaveable { mutableStateOf(false) }
        var requestedActivityCategoryFilter by rememberSaveable { mutableStateOf<Int?>(null) }

        val pendingTab by backStackEntry.savedStateHandle
            .getStateFlow<String?>("pendingTab", null)
            .collectAsState()
        val pendingActivityFilter by backStackEntry.savedStateHandle
            .getStateFlow<Int?>("pendingActivityFilter", null)
            .collectAsState()
        val refreshActivityFlag by backStackEntry.savedStateHandle
            .getStateFlow("refreshActivity", false)
            .collectAsState()
        val refreshHouseholdsFlag by backStackEntry.savedStateHandle
            .getStateFlow("refreshHouseholds", false)
            .collectAsState()

        LaunchedEffect(pendingTab, pendingActivityFilter, refreshActivityFlag, refreshHouseholdsFlag) {
            when (pendingTab?.uppercase()) {
                "HOME" -> currentTab = CustomerTab.HOME
                "DEVICES" -> currentTab = CustomerTab.DEVICES
                "SERVICES" -> currentTab = CustomerTab.SERVICES
                "ACTIVITY" -> currentTab = CustomerTab.ACTIVITY
                "PROFILE" -> currentTab = CustomerTab.PROFILE
            }
            if (pendingTab != null) {
                backStackEntry.savedStateHandle["pendingTab"] = null
            }
            if (pendingActivityFilter != null) {
                requestedActivityCategoryFilter = pendingActivityFilter
                backStackEntry.savedStateHandle["pendingActivityFilter"] = null
            }
            if (refreshActivityFlag) {
                backStackEntry.savedStateHandle["refreshActivity"] = false
                activityViewModel.loadAll()
            }
            if (refreshHouseholdsFlag) {
                backStackEntry.savedStateHandle["refreshHouseholds"] = false
                householdViewModel.loadHouseholds()
            }
        }

        LaunchedEffect(currentTab) {
            if (currentTab == CustomerTab.ACTIVITY) {
                activityViewModel.refreshIfStale()
            }
        }

        LaunchedEffect(checkoutUiState) {
            if (!backStackEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                return@LaunchedEffect
            }
            when (val state = checkoutUiState) {
                is CheckoutUiState.PaymentSuccess -> {
                    checkoutViewModel.resetState()
                    activityViewModel.loadAll()
                    navController.navigate("${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=${state.orderId}&status=00")
                }
                is CheckoutUiState.PaymentFailed -> {
                    checkoutViewModel.resetState()
                    activityViewModel.loadAll()
                    navController.navigate("${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=${state.orderId}&status=${state.responseCode}")
                }
                is CheckoutUiState.Error -> {
                    Toast.makeText(homeContext, state.message, Toast.LENGTH_SHORT).show()
                    checkoutViewModel.resetState()
                    activityViewModel.loadAll()
                }
                else -> {}
            }
        }
        val launchingPayment = checkoutUiState as? CheckoutUiState.LaunchingPayment
        if (launchingPayment != null) {
            VnpayPaymentWebViewScreen(
                paymentUrl = launchingPayment.paymentUrl,
                onPaymentFinished = { isSuccess, responseCode ->
                    checkoutViewModel.handlePaymentResult(isSuccess, launchingPayment.orderId, responseCode)
                },
                onCancel = {
                    val cancelledOrderId = launchingPayment.orderId
                    checkoutViewModel.resetState()
                    activityViewModel.loadAll()
                    if (cancelledOrderId.isNotBlank()) {
                        navController.navigate(
                            "${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=$cancelledOrderId&status=99"
                        ) {
                            launchSingleTop = true
                        }
                    }
                }
            )
            return@composable
        }
        val navScope = rememberCoroutineScope()
        LifecycleResumeEffect(notificationSession.value) {
            val repo = notificationSession.value
            if (repo != null) {
                navScope.launch { repo.fetchUnreadCount() }
            }
            onPauseOrDispose {}
        }

        BackHandler(enabled = currentTab != CustomerTab.HOME) {
            currentTab = CustomerTab.HOME
        }

        CustomerMainScaffold(
            currentTab = currentTab,
            onTabSelected = { currentTab = it },
            cartBadgeCount = cartItemCount,
            notificationBadgeCount = unreadNotificationCount
        ) { tab ->
            when (tab) {
                CustomerTab.HOME -> {
                    SuperAppHomeScreen(
                        viewModel = model(CustomerDependencies::provideHomeViewModel),
                        cartItemCount = cartItemCount,
                        notificationCount = unreadNotificationCount,
                        listState = homeListState,
                        onNavigateToServiceSearch = {
                            navController.navigate(AppRoutes.customerServiceCatalog(search = true))
                        },
                        onNavigateToAiAssistant = {
                            navController.navigate(AppRoutes.CUSTOMER_AI_ASSISTANT)
                        },
                        onNavigateToProductSearch = { navController.navigate(AppRoutes.CUSTOMER_PRODUCT_SEARCH) },
                        onNavigateToCart = { navController.navigate(AppRoutes.CUSTOMER_CART_CHECKOUT) },
                        onNavigateToNotifications = { navController.navigate(AppRoutes.CUSTOMER_NOTIFICATIONS) },
                        onNavigateToProductDetail = { productId ->
                            navController.navigate("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/$productId")
                        },
                        onNavigateToServiceDetail = { serviceId ->
                            navController.navigate("${AppRoutes.CUSTOMER_SERVICE_DETAIL}/$serviceId")
                        },
                        onNavigateToServices = { categoryHint ->
                            pendingServiceCategoryHint = categoryHint
                            hasPendingServiceCategoryReset = categoryHint == null
                            currentTab = CustomerTab.SERVICES
                        },
                        onNavigateToBookingDetail = { bookingId ->
                            navController.navigate("${AppRoutes.CUSTOMER_BOOKING_DETAIL}/$bookingId")
                        },
                        onNavigateToActivity = {
                            currentTab = CustomerTab.ACTIVITY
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
                            navScope.launch {
                                cartManager.addProductSynced(product.id, 1)
                            }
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
                    val bookingViewModel: BookingViewModel =
                        model(CustomerDependencies::provideBookingViewModel)
                    LaunchedEffect(pendingServiceCategoryHint, hasPendingServiceCategoryReset) {
                        val hint = pendingServiceCategoryHint
                        if (hint != null || hasPendingServiceCategoryReset) {
                            bookingViewModel.selectCategoryByHint(hint)
                            pendingServiceCategoryHint = null
                            hasPendingServiceCategoryReset = false
                        }
                    }
                    ServiceCatalogScreen(
                        viewModel = bookingViewModel,
                        presentation = CatalogPresentation.Tab,
                        listState = servicesListState,
                        onBackClick = { currentTab = CustomerTab.HOME },
                        onServiceSelected = { serviceId, providerId ->
                            navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$serviceId&preferredProviderId=${providerId ?: ""}")
                        },
                        onServiceDetailClick = { serviceId ->
                            navController.navigate("${AppRoutes.CUSTOMER_SERVICE_DETAIL}/$serviceId")
                        },
                        onProviderClick = { providerId ->
                            navController.navigate("${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/$providerId")
                        }
                    )
                }
                CustomerTab.ACTIVITY -> {
                    CustomerActivityListScreen(
                        viewModel = activityViewModel,
                        listState = activityListState,
                        externalCategoryFilter = requestedActivityCategoryFilter,
                        onExternalCategoryFilterConsumed = { requestedActivityCategoryFilter = null },
                        isPaymentLaunching = checkoutUiState is CheckoutUiState.CreatingOrder ||
                            checkoutUiState is CheckoutUiState.LaunchingPayment,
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
                        },
                        onNavigateToInstallBooking = { srvId, ordId, lineId ->
                            navController.navigate(
                                "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$srvId&orderId=$ordId&orderLineId=$lineId&purpose=INSTALLATION"
                            )
                        }
                    )
                }
                CustomerTab.PROFILE -> {
                    Modifier.CustomerProfileScreen(
                        tokenSessionManager = tokenSessionManager,
                        onNavigateToLogin = {
                            navController.navigate(AppRoutes.CUSTOMER_HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onNavigateToDevices = { currentTab = CustomerTab.DEVICES },
                        onNavigateToServices = { currentTab = CustomerTab.SERVICES },
                        onNavigateToNotifications = { navController.navigate(AppRoutes.CUSTOMER_NOTIFICATIONS) },
                        onNavigateToForgotPassword = { navController.navigate(AppRoutes.FORGOT_PASSWORD) }
                    ) { navController.navigate(AppRoutes.CUSTOMER_ADDRESS_BOOK) }
                }
            }
        }
        } }
    }

    composable(
        route = "${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/{productId}",
        arguments = listOf(navArgument("productId") { type = NavType.StringType })
    ) { backStackEntry ->
        val productId = backStackEntry.arguments?.getString("productId") ?: ""
        val isAuthenticated = session.value != null
        ProductDetailScreen(
            productId = productId,
            repository = CustomerDependencies.commerceRepository,
            cartManager = cartManager,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onNavigateToCart = {
                if (isAuthenticated) navController.navigate(AppRoutes.CUSTOMER_CART_CHECKOUT)
                else onRequireLogin("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/$productId")
            },
            isAuthenticated = isAuthenticated,
            onRequireLogin = { onRequireLogin("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/$productId") }
        )
    }

    composable(AppRoutes.CUSTOMER_PRODUCT_SEARCH) {
        val isAuthenticated = session.value != null
        val cartItems by cartManager.items.collectAsState()
        val cartItemCount = if (isAuthenticated) cartItems.sumOf { it.quantity } else 0
        val searchScope = rememberCoroutineScope()
        ProductSearchCatalogScreen(
            repository = CustomerDependencies.commerceRepository,
            cartItemCount = cartItemCount,
            onNavigateBack = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onNavigateToCart = {
                if (isAuthenticated) navController.navigate(AppRoutes.CUSTOMER_CART_CHECKOUT)
                else onRequireLogin(AppRoutes.CUSTOMER_CART_CHECKOUT)
            },
            onNavigateToProductDetail = { productId ->
                navController.navigate("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/$productId")
            },
            onAddToCart = { product ->
                if (isAuthenticated) {
                    searchScope.launch {
                        cartManager.addProductSynced(product.id, 1)
                    }
                } else {
                    onRequireLogin("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/${product.id}")
                }
            }
        )
    }

    roleDestination(navController, session, AppRoutes.CUSTOMER_ADDRESS_BOOK) {
        val householdViewModel = model(CustomerDependencies::provideHouseholdViewModel)
        AddressBookScreen(
            viewModel = householdViewModel,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) }
        )
    }

    roleDestination(navController, session, AppRoutes.CUSTOMER_CART_CHECKOUT) {
        val checkoutViewModel = model(CustomerDependencies::provideCheckoutViewModel)
        val householdViewModel = model(CustomerDependencies::provideHouseholdViewModel)
        val activityViewModel = model(CustomerDependencies::provideActivityViewModel)
        val hhState by householdViewModel.uiState.collectAsState()
        val selectedInstallation by cartManager.selectedInstallation.collectAsState()
        val syncedInstallOfferingId by cartManager.installationOfferingId.collectAsState()
        LaunchedEffect(Unit) { householdViewModel.loadAddresses() }
        CartCheckoutScreen(
            viewModel = checkoutViewModel,
            savedAddresses = hhState.addresses,
            onManageAddressesClick = { navController.navigate(AppRoutes.CUSTOMER_ADDRESS_BOOK) },
            installationOfferingId = selectedInstallation?.id ?: syncedInstallOfferingId,
            installationOffering = selectedInstallation,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onPaymentResult = { orderId, status ->
                activityViewModel.loadAll()
                navController.navigate("${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=$orderId&status=$status") {
                    popUpTo(AppRoutes.CUSTOMER_CART_CHECKOUT) { inclusive = true }
                    launchSingleTop = true
                }
            },
            onCodOrderConfirmed = { _ ->
                activityViewModel.loadAll()
                runCatching { navController.getBackStackEntry(AppRoutes.CUSTOMER_HOME) }
                    .getOrNull()
                    ?.savedStateHandle
                    ?.apply {
                        set("pendingTab", "ACTIVITY")
                        set("pendingActivityFilter", 2)
                        set("refreshActivity", true)
                    }
                navController.navigate(AppRoutes.CUSTOMER_HOME) {
                    popUpTo(AppRoutes.CUSTOMER_HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
        )
    }

    roleDestination(
        navController,
        session,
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
        val checkoutViewModel = model(CustomerDependencies::provideCheckoutViewModel)
        val activityViewModel = model(CustomerDependencies::provideActivityViewModel)
        val checkoutUiState by checkoutViewModel.uiState.collectAsState()
        val resultContext = LocalContext.current
        var verifyRefreshKey by rememberSaveable { mutableIntStateOf(0) }
        LaunchedEffect(checkoutUiState) {
            if (!backStackEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                return@LaunchedEffect
            }
            val errorState = checkoutUiState as? CheckoutUiState.Error ?: return@LaunchedEffect
            Toast.makeText(resultContext, errorState.message, Toast.LENGTH_SHORT).show()
            checkoutViewModel.resetState()
            verifyRefreshKey++
            activityViewModel.loadAll()
        }
        val orderId = backStackEntry.arguments?.getString("orderId") ?: "ord-current"
        val status = backStackEntry.arguments?.getString("status") ?: "00"
        val isSuccess = status == "00" || status.equals("PAID", ignoreCase = true)

        val launchingPayment = checkoutUiState as? CheckoutUiState.LaunchingPayment
        if (launchingPayment != null) {
            VnpayPaymentWebViewScreen(
                paymentUrl = launchingPayment.paymentUrl,
                onPaymentFinished = { paidOk, responseCode ->
                    checkoutViewModel.handlePaymentResult(paidOk, launchingPayment.orderId, responseCode)
                    checkoutViewModel.resetState()
                    activityViewModel.loadAll()
                    val nextStatus = if (paidOk) "00" else responseCode
                    navController.navigate(
                        "${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=${launchingPayment.orderId}&status=$nextStatus"
                    ) {
                        popUpTo("${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId={orderId}&status={status}") {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },
                onCancel = {
                    checkoutViewModel.resetState()
                    verifyRefreshKey++
                    activityViewModel.loadAll()
                }
            )
            return@roleDestination
        }

        val navigateHomeWithTab: (tabName: String, activityFilter: Int?) -> Unit = { tabName, activityFilter ->
            runCatching { navController.getBackStackEntry(AppRoutes.CUSTOMER_HOME) }
                .getOrNull()
                ?.savedStateHandle
                ?.apply {
                    set("pendingTab", tabName)
                    if (activityFilter != null) {
                        set("pendingActivityFilter", activityFilter)
                    }
                    if (tabName == "ACTIVITY") {
                        set("refreshActivity", true)
                    } else if (tabName == "DEVICES") {
                        set("refreshHouseholds", true)
                    }
                }
            navController.navigate(AppRoutes.CUSTOMER_HOME) {
                popUpTo(AppRoutes.CUSTOMER_HOME) { inclusive = false }
                launchSingleTop = true
            }
        }

        Modifier.VnpayPaymentResultScreen(
            orderId = orderId,
            isSuccess = isSuccess,
            onFetchPaymentStatus = { id ->
                CustomerDependencies.commerceRepository.getOrder(id)
                    .getOrNull()
                    ?.let(::resolveOrderPaymentVerificationStatus)
            },
            onNavigateToHome = { navigateHomeWithTab("HOME", null) },
            onNavigateToAppliances = { navigateHomeWithTab("DEVICES", null) },
            onNavigateToOrders = { navigateHomeWithTab("ACTIVITY", 2) },
            verifyKey = verifyRefreshKey
        ) {
            checkoutViewModel.payExistingOrder(orderId)
        }
    }

    roleDestination(
        navController,
        session,
        route = "${AppRoutes.CUSTOMER_ADD_APPLIANCE}/{householdId}",
        arguments = listOf(navArgument("householdId") { type = NavType.StringType })
    ) { backStackEntry ->
        val householdViewModel = model(CustomerDependencies::provideHouseholdViewModel)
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

    roleDestination(
        navController,
        session,
        route = "${AppRoutes.CUSTOMER_APPLIANCE_DETAIL}/{deviceId}",
        arguments = listOf(navArgument("deviceId") { type = NavType.StringType })
    ) { backStackEntry ->
        val checkoutViewModel = model(CustomerDependencies::provideCheckoutViewModel)
        val householdViewModel = model(CustomerDependencies::provideHouseholdViewModel)
        val deviceId = backStackEntry.arguments?.getString("deviceId") ?: ""
        Modifier.ApplianceDetailScreen(
            deviceId = deviceId,
            viewModel = householdViewModel,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onClaimWarrantyClick = { devId, warId ->
                navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?deviceId=$devId&warrantyId=$warId")
            },
            onBookMaintenanceClick = { devId ->
                navController.navigate("${AppRoutes.CUSTOMER_BOOKING_CREATE}?deviceId=$devId")
            }
        ) { product, devId ->
            val compatStatus = householdViewModel.uiState.value.compatibleParts
                .firstOrNull { it.product.id == product.id }?.compatibilityStatus ?: "UNKNOWN"
            checkoutViewModel.cartManager.clearAndAdd(
                product, 1, targetDeviceId = devId, compatibilityStatus = compatStatus
            )
            navController.navigate(AppRoutes.CUSTOMER_CART_CHECKOUT)
        }
    }

    composable(
        route = "${AppRoutes.CUSTOMER_SERVICE_CATALOG}?search={search}",
        arguments = listOf(
            navArgument("search") {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    ) { backStackEntry ->
        val isSearchMode = backStackEntry.arguments?.getBoolean("search") == true
        val activeSession = session.value
        val catalogViewModel: BookingViewModel = if (isSearchMode || activeSession == null) {
            viewModel(
                viewModelStoreOwner = backStackEntry,
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        BookingViewModel(
                            CustomerDependencies.bookingRepository,
                            loadInitialServices = !isSearchMode,
                            householdRepository = if (activeSession != null) CustomerDependencies.householdRepository else null
                        ) as T
                }
            )
        } else {
            with(activeSession) { model(CustomerDependencies::provideBookingViewModel) }
        }
        val searchContext = LocalContext.current
        val accessToken by tokenSessionManager.accessTokenFlow.collectAsState(
            initial = tokenSessionManager.getAccessToken()
        )
        val searchSubject = remember(accessToken) {
            JwtRoleParser.sessionSubject(APP_FLAVOR, accessToken) ?: "guest"
        }
        val recentStore = remember(searchContext) {
            if (isSearchMode) RecentServiceSearchStore.fromContext(searchContext) else null
        }
        val searchListState = rememberLazyListState()
        ServiceCatalogScreen(
            viewModel = catalogViewModel,
            presentation = if (isSearchMode) CatalogPresentation.Search else CatalogPresentation.Standalone,
            listState = searchListState,
            recentSearchStore = recentStore,
            recentSearchSubject = searchSubject,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onServiceSelected = { serviceId, providerId ->
                val target = "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$serviceId&preferredProviderId=${providerId ?: ""}"
                if (activeSession != null) navController.navigate(target) else onRequireLogin(target)
            },
            onServiceDetailClick = { serviceId ->
                navController.navigate("${AppRoutes.CUSTOMER_SERVICE_DETAIL}/$serviceId")
            },
            onProviderClick = { providerId ->
                navController.navigate("${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/$providerId")
            }
        )
    }

    composable(
        route = "${AppRoutes.CUSTOMER_SERVICE_DETAIL}/{serviceId}",
        arguments = listOf(navArgument("serviceId") { type = NavType.StringType })
    ) { backStackEntry ->
        val serviceId = backStackEntry.arguments?.getString("serviceId") ?: ""
        val isAuthenticated = session.value != null
        ServiceDetailScreen(
            serviceId = serviceId,
            repository = CustomerDependencies.bookingRepository,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_SERVICE_CATALOG) },
            onProviderClick = { providerId ->
                navController.navigate("${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/$providerId")
            },
            onBookService = { srvId, prvId ->
                val target = "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$srvId&preferredProviderId=$prvId"
                if (isAuthenticated) navController.navigate(target) else onRequireLogin(target)
            }
        )
    }

    composable(
        route = "${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/{providerId}",
        arguments = listOf(navArgument("providerId") { type = NavType.StringType })
    ) { backStackEntry ->
        val providerId = backStackEntry.arguments?.getString("providerId") ?: ""
        val isAuthenticated = session.value != null
        ProviderDetailScreen(
            providerId = providerId,
            repository = CustomerDependencies.bookingRepository,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onServiceSelected = { serviceId, prvId ->
                val target = "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=$serviceId&preferredProviderId=$prvId"
                if (isAuthenticated) navController.navigate(target) else onRequireLogin(target)
            },
            onServiceDetailClick = { serviceId ->
                navController.navigate("${AppRoutes.CUSTOMER_SERVICE_DETAIL}/$serviceId")
            }
        )
    }

    roleDestination(
        navController,
        session,
        route = "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId={serviceId}&deviceId={deviceId}&warrantyId={warrantyId}&preferredProviderId={preferredProviderId}&orderId={orderId}&orderLineId={orderLineId}&purpose={purpose}",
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
            },
            navArgument("orderId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("orderLineId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("purpose") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val householdViewModel = model(CustomerDependencies::provideHouseholdViewModel)
        val bookingViewModel = model(CustomerDependencies::provideBookingViewModel)
        val serviceId = backStackEntry.arguments?.getString("serviceId").orEmpty()
        val deviceId = backStackEntry.arguments?.getString("deviceId")?.takeIf { it.isNotBlank() }
        val warrantyId = backStackEntry.arguments?.getString("warrantyId")?.takeIf { it.isNotBlank() }
        val preferredProviderId = backStackEntry.arguments?.getString("preferredProviderId")?.takeIf { it.isNotBlank() }
        val orderId = backStackEntry.arguments?.getString("orderId")?.takeIf { it.isNotBlank() }
        val orderLineId = backStackEntry.arguments?.getString("orderLineId")?.takeIf { it.isNotBlank() }
        val purpose = backStackEntry.arguments?.getString("purpose")?.takeIf { it.isNotBlank() }

        val hhState by householdViewModel.uiState.collectAsState()
        LaunchedEffect(Unit) {
            householdViewModel.loadAddresses()
            householdViewModel.loadAllOwnerDevices()
        }

        Modifier.BookingCreateAutoDispatchScreen(
            serviceId = serviceId,
            deviceId = deviceId,
            warrantyId = warrantyId,
            preferredProviderId = preferredProviderId,
            orderId = orderId,
            orderLineId = orderLineId,
            purpose = purpose,
            viewModel = bookingViewModel,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onBookingCreated = { bookingId ->
                val aiVm = model(CustomerDependencies::provideAiChatViewModel)
                aiVm.emitStudyEvent(
                    eventType = "booking_submitted",
                    screenName = "BookingCreateAutoDispatchScreen",
                    actionName = "submit_booking",
                    success = true
                )
                aiVm.markHandoffBookingCompleted(bookingId)
                model(CustomerDependencies::provideActivityViewModel).loadAll()
                navController.navigate("${AppRoutes.CUSTOMER_BOOKING_DETAIL}/$bookingId") {
                    popUpTo(
                        "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId={serviceId}&deviceId={deviceId}&warrantyId={warrantyId}&preferredProviderId={preferredProviderId}&orderId={orderId}&orderLineId={orderLineId}&purpose={purpose}"
                    ) { inclusive = true }
                    launchSingleTop = true
                }
            },
            onQuoteRequestSent = { requestId ->
                navController.navigate("${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/$requestId") {
                    popUpTo(backStackEntry.destination.id) { inclusive = true }
                    launchSingleTop = true
                }
            },
            savedAddresses = hhState.addresses,
            availableDevices = hhState.allDevices,
            isLoadingDevices = hhState.isLoadingAllDevices,
            deviceLoadError = hhState.allDevicesError,
            onRetryLoadDevices = householdViewModel::loadAllOwnerDevices,
            mediaUploadRepository = CustomerDependencies.mediaUploadRepository
        ) { navController.navigate(AppRoutes.CUSTOMER_ADDRESS_BOOK) }
    }

    roleDestination(
        navController,
        session,
        route = "${AppRoutes.CUSTOMER_BOOKING_DETAIL}/{bookingId}",
        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
    ) { backStackEntry ->
        val householdViewModel = model(CustomerDependencies::provideHouseholdViewModel)
        val activityViewModel = model(CustomerDependencies::provideActivityViewModel)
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

    roleDestination(
        navController,
        session,
        route = "${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/{requestId}",
        arguments = listOf(navArgument("requestId") { type = NavType.StringType })
    ) { backStackEntry ->
        val bookingViewModel = model(CustomerDependencies::provideBookingViewModel)
        val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
        ServiceRequestQuotationScreen(
            requestId = requestId,
            viewModel = bookingViewModel,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onBookingCreated = { bookingId ->
                val aiVm = model(CustomerDependencies::provideAiChatViewModel)
                aiVm.emitStudyEvent(
                    eventType = "booking_submitted",
                    screenName = "BookingCreateAutoDispatchScreen",
                    actionName = "submit_booking",
                    success = true
                )
                aiVm.markHandoffBookingCompleted(bookingId)
                model(CustomerDependencies::provideActivityViewModel).loadAll()
                navController.navigate("${AppRoutes.CUSTOMER_BOOKING_DETAIL}/$bookingId") {
                    popUpTo("${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/{requestId}") { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }

    roleDestination(
        navController,
        session,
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

    roleDestination(
        navController,
        session,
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

    roleDestination(navController, session, AppRoutes.CUSTOMER_NOTIFICATIONS) {
        NotificationInboxScreen(
            repository = notificationSession.value,
            onBackClick = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onNotificationClick = { item ->
                val target = resolveCustomerNotificationRoute(
                    deeplink = item.deeplink,
                    eventType = item.type
                )
                if (target.startsWith("${AppRoutes.CUSTOMER_HOME}?tab=")) {
                    val tabName = target.substringAfter("tab=")
                    runCatching {
                        navController.getBackStackEntry(AppRoutes.CUSTOMER_HOME).savedStateHandle["pendingTab"] = tabName
                    }
                    navController.safePopBackStack(AppRoutes.CUSTOMER_HOME)
                } else {
                    navController.navigate(target)
                }
            }
        )
    }

    roleDestination(navController, session, AppRoutes.CUSTOMER_AI_ASSISTANT) {
        val aiViewModel = model(CustomerDependencies::provideAiChatViewModel)
        val householdViewModel = model(CustomerDependencies::provideHouseholdViewModel)
        val activityViewModel = model(CustomerDependencies::provideActivityViewModel)
        val hhState by householdViewModel.uiState.collectAsState()

        AiAssistantScreen(
            viewModel = aiViewModel,
            onNavigateBack = { navController.safePopBackStack(AppRoutes.CUSTOMER_HOME) },
            onOpenHistory = { navController.navigate(AppRoutes.CUSTOMER_AI_HISTORY) },
            bookingRepository = CustomerDependencies.bookingRepository,
            savedAddresses = hhState.addresses,
            availableDevices = hhState.allDevices,
            onEnsureHouseholdData = {
                householdViewModel.loadAddresses()
                householdViewModel.loadAllOwnerDevices()
            },
            onInlineBookingCompleted = { res ->
                if (!res.isQuoteRequest) {
                    aiViewModel.emitStudyEvent(
                        eventType = "booking_submitted",
                        screenName = "AiInlineBookingCard",
                        actionName = "submit_booking",
                        success = true
                    )
                    aiViewModel.markHandoffBookingCompleted(res.id)
                }
                activityViewModel.loadAll()
            },
            onExecuteMaintenanceAction = { actionKey, block, draft ->
                val actionType = block.action ?: return@AiAssistantScreen
                val hhRepo = CustomerDependencies.householdRepository
                val signature = when (actionType) {
                    "set_maintenance_reminder" ->
                        "set|${block.deviceId}|${block.resourceId}|${block.desiredEnabled}"
                    "create_maintenance_schedule" -> {
                        val t = (draft?.title?.takeIf { it.isNotBlank() } ?: block.title).trim()
                        val c = draft?.cadenceMonths ?: block.cadenceMonths
                        val d = (draft?.dueOn?.takeIf { it.isNotBlank() } ?: block.dueOn.orEmpty()).trim()
                        val e = draft?.reminderEnabled ?: block.desiredEnabled ?: true
                        val l = draft?.reminderLeadTimeDays ?: block.reminderLeadTimeDays ?: 7
                        "create|${block.deviceId}|$t|$c|$d|$e|$l"
                    }
                    else -> null
                }
                aiViewModel.confirmMaintenanceAction(actionKey, actionType, payloadSignature = signature) { idemKey ->
                    when (actionType) {
                        "set_maintenance_reminder" -> {
                            val deviceId = block.deviceId.orEmpty()
                            val scheduleId = block.resourceId.orEmpty()
                            val desired = block.desiredEnabled
                                ?: return@confirmMaintenanceAction Result.failure(
                                    IllegalArgumentException("Thiếu trạng thái nhắc nhở cần cập nhật.")
                                )
                            if (deviceId.isBlank() || scheduleId.isBlank()) {
                                Result.failure(IllegalArgumentException("Thiếu thông tin lịch bảo dưỡng."))
                            } else {
                                // Re-check authoritative server state before mutating (stale guard)
                                val currentList = hhRepo.getDeviceMaintenanceSchedules(deviceId).getOrNull()
                                val current = currentList?.firstOrNull { it.id == scheduleId }
                                if (currentList != null && current == null) {
                                    return@confirmMaintenanceAction Result.failure(
                                        IllegalStateException("STALE:Lịch bảo dưỡng không còn tồn tại trên hệ thống.")
                                    )
                                }
                                if (current != null && current.reminderEnabled == desired) {
                                    val label = if (desired) "đang bật" else "đang tắt"
                                    return@confirmMaintenanceAction Result.success("Nhắc bảo dưỡng hiện đã $label (đã đồng bộ).")
                                }
                                if (current != null && block.currentEnabled != null && current.reminderEnabled != block.currentEnabled) {
                                    return@confirmMaintenanceAction Result.failure(
                                        IllegalStateException("STALE:Trạng thái nhắc nhở đã thay đổi. Vui lòng hỏi lại AI trước khi xác nhận.")
                                    )
                                }
                                hhRepo.updateMaintenanceSchedule(
                                    deviceId = deviceId,
                                    scheduleId = scheduleId,
                                    request = UpdateMaintenanceScheduleRequest(reminderEnabled = desired)
                                ).map { updated ->
                                    val label = if (updated.reminderEnabled) "Đã bật" else "Đã tắt"
                                    val devText = block.deviceLabel?.let { " cho $it" }.orEmpty()
                                    "$label nhắc bảo dưỡng$devText."
                                }
                            }
                        }
                        "create_maintenance_schedule" -> {
                            val deviceId = block.deviceId.orEmpty()
                            val title = (draft?.title?.takeIf { it.isNotBlank() } ?: block.title).trim()
                            val dueOn = (draft?.dueOn?.takeIf { it.isNotBlank() } ?: block.dueOn.orEmpty()).trim()
                            val cadence = draft?.cadenceMonths ?: block.cadenceMonths
                                ?: return@confirmMaintenanceAction Result.failure(
                                    IllegalArgumentException("Thiếu chu kỳ bảo dưỡng (tháng).")
                                )
                            if (deviceId.isBlank() || title.isBlank() || dueOn.isBlank()) {
                                Result.failure(IllegalArgumentException("Thiếu thông tin thiết bị, tên lịch hoặc ngày đến hạn."))
                            } else {
                                hhRepo.createMaintenanceSchedule(
                                    deviceId = deviceId,
                                    request = CreateMaintenanceScheduleRequest(
                                        title = title,
                                        cadenceMonths = cadence,
                                        dueOn = dueOn,
                                        reminderEnabled = draft?.reminderEnabled ?: block.desiredEnabled ?: true,
                                        reminderLeadTimeDays = draft?.reminderLeadTimeDays ?: block.reminderLeadTimeDays ?: 7
                                    ),
                                    idempotencyKey = idemKey
                                ).map { created ->
                                    "Đã tạo lịch bảo dưỡng \"${created.title}\" (hạn ${created.dueOn})."
                                }
                            }
                        }
                        else -> Result.failure(IllegalArgumentException("Thao tác không được hỗ trợ."))
                    }
                }
            },
            onNavigateNative = { destination ->
                when (destination) {
                    is AiNativeDestination.DeviceDetail -> {
                        if (destination.deviceId.isNotBlank()) {
                            navController.navigate("${AppRoutes.CUSTOMER_APPLIANCE_DETAIL}/${destination.deviceId}")
                        }
                    }
                    is AiNativeDestination.ServiceDetail -> {
                        if (destination.serviceId.isNotBlank()) {
                            navController.navigate("${AppRoutes.CUSTOMER_SERVICE_DETAIL}/${destination.serviceId}")
                        }
                    }
                    is AiNativeDestination.ServiceBooking -> {
                        if (destination.serviceId.isNotBlank()) {
                            navController.navigate(
                                "${AppRoutes.CUSTOMER_BOOKING_CREATE}?serviceId=${destination.serviceId}" +
                                    "&deviceId=${destination.deviceId ?: ""}" +
                                    "&preferredProviderId=${destination.providerId ?: ""}"
                            )
                        }
                    }
                    is AiNativeDestination.ProviderDetail -> {
                        if (destination.providerId.isNotBlank()) {
                            navController.navigate("${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/${destination.providerId}")
                        }
                    }
                    is AiNativeDestination.ProductDetail -> {
                        if (destination.productId.isNotBlank()) {
                            navController.navigate("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/${destination.productId}")
                        }
                    }
                    is AiNativeDestination.BookingDetail -> {
                        if (destination.bookingId.isNotBlank()) {
                            navController.navigate(AppRoutes.customerBookingDetail(destination.bookingId))
                        }
                    }
                    is AiNativeDestination.QuotationReview -> {
                        if (destination.requestId.isNotBlank()) {
                            navController.navigate("${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/${destination.requestId}")
                        }
                    }
                    AiNativeDestination.ActivityOrders -> {
                        runCatching {
                            navController.getBackStackEntry(AppRoutes.CUSTOMER_HOME).savedStateHandle["pendingTab"] =
                                CustomerTab.ACTIVITY.name
                        }
                        navController.safePopBackStack(AppRoutes.CUSTOMER_HOME)
                    }
                    AiNativeDestination.AddressBook -> {
                        navController.navigate(AppRoutes.CUSTOMER_ADDRESS_BOOK)
                    }
                }
            }
        )
    }

    roleDestination(navController, session, AppRoutes.CUSTOMER_AI_HISTORY) {
        val aiViewModel = model(CustomerDependencies::provideAiChatViewModel)
        AiConversationHistoryScreen(
            viewModel = aiViewModel,
            onNavigateBack = { navController.safePopBackStack(AppRoutes.CUSTOMER_AI_ASSISTANT) },
            onSelectConversation = { conversationId ->
                aiViewModel.openConversation(conversationId)
                navController.safePopBackStack(AppRoutes.CUSTOMER_AI_ASSISTANT)
            },
            onNewConversation = {
                aiViewModel.startNewConversation()
                navController.safePopBackStack(AppRoutes.CUSTOMER_AI_ASSISTANT)
            }
        )
    }
}
