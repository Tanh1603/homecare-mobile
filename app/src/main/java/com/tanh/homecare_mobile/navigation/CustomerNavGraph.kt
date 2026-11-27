package com.tanh.homecare_mobile.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.notification.NotificationRepository
import com.tanh.homecare_mobile.feature.customer.CustomerDependencies
import com.tanh.homecare_mobile.feature.customer.CustomerMainScaffold
import com.tanh.homecare_mobile.feature.customer.CustomerTab
import com.tanh.homecare_mobile.feature.customer.activity.BookingDetailScreen
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityListScreen
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityViewModel
import com.tanh.homecare_mobile.feature.customer.activity.NotificationInboxScreen
import com.tanh.homecare_mobile.feature.customer.activity.OrderReturnRequestScreen
import com.tanh.homecare_mobile.feature.customer.activity.ReviewSubmitScreen
import com.tanh.homecare_mobile.feature.customer.commerce.CartCheckoutScreen
import com.tanh.homecare_mobile.feature.customer.commerce.CartManager
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceCheckoutViewModel
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDetailScreen
import com.tanh.homecare_mobile.feature.customer.commerce.ProductSearchCatalogScreen
import com.tanh.homecare_mobile.feature.customer.commerce.VnpayPaymentResultScreen
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeViewModel
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeScreen
import com.tanh.homecare_mobile.feature.customer.household.AddApplianceScreen
import com.tanh.homecare_mobile.feature.customer.household.AddressBookScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceDetailScreen
import com.tanh.homecare_mobile.feature.customer.household.ApplianceInventoryListScreen
import com.tanh.homecare_mobile.feature.customer.household.HouseholdViewModel
import com.tanh.homecare_mobile.feature.customer.profile.CustomerProfileScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingCreateAutoDispatchScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDetailScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCatalogScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestQuotationScreen

internal fun NavGraphBuilder.customerNavGraph(
    navController: NavHostController,
    tokenSessionManager: TokenSessionManager,
    homeViewModel: SuperAppHomeViewModel,
    checkoutViewModel: CommerceCheckoutViewModel,
    householdViewModel: HouseholdViewModel,
    bookingViewModel: BookingViewModel,
    activityViewModel: CustomerActivityViewModel,
    cartManager: CartManager,
    cartItemCount: Int,
    notificationRepository: NotificationRepository?,
    unreadNotificationCount: Int
) {
    composable(AppRoutes.CUSTOMER_HOME) {
        var currentTab by rememberSaveable { mutableStateOf(CustomerTab.HOME) }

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
                        viewModel = homeViewModel,
                        cartItemCount = cartItemCount,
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
}
