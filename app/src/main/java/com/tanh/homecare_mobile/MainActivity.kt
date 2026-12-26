package com.tanh.homecare_mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.core.network.NetworkMonitor
import com.tanh.homecare_mobile.core.notification.HomeCareFcmService
import com.tanh.homecare_mobile.feature.auth.AuthRepository
import com.tanh.homecare_mobile.feature.auth.AuthViewModel
import com.tanh.homecare_mobile.feature.customer.CustomerDependencies
import com.tanh.homecare_mobile.navigation.AppNavGraph
import com.tanh.homecare_mobile.navigation.AppRoutes
import com.tanh.homecare_mobile.ui.theme.HomecaremobileTheme
import com.tanh.homecare_mobile.ui.components.HcOfflineBanner
import com.tanh.homecare_mobile.ui.components.LocalNetworkAvailable

class MainActivity : ComponentActivity() {

    private lateinit var networkMonitor: NetworkMonitor

    private val pendingDeepLinkRoute = mutableStateOf<String?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission result handled
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize FCM Notification Channel early
        HomeCareFcmService.createNotificationChannel(this)

        // 2. Request POST_NOTIFICATIONS runtime permission on Android 13+ (TIRAMISU)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // 3. Initialize API Client
        HomeCareApiClient.initialize(applicationContext)
        networkMonitor = NetworkMonitor(applicationContext)

        val tokenSessionManager = TokenSessionManager.getInstance(applicationContext)
        CustomerDependencies.initialize(applicationContext) {
            JwtRoleParser.sessionSubject(BuildConfig.APP_FLAVOR, tokenSessionManager.getAccessToken()) ?: "guest"
        }
        val authRepository = AuthRepository(tokenSessionManager = tokenSessionManager)
        val authViewModel = AuthViewModel(authRepository)

        // 4. Resolve start destination based on existing token and current App Flavor
        val existingToken = tokenSessionManager.getAccessToken()
        val isLoggedIn = !existingToken.isNullOrBlank() && JwtRoleParser.isAllowedForFlavor(BuildConfig.APP_FLAVOR, existingToken)

        val startDestination = if (existingToken.isNullOrBlank()) {
            @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
            if (BuildConfig.APP_FLAVOR == "CUSTOMER") AppRoutes.CUSTOMER_HOME else AppRoutes.LOGIN
        } else if (!JwtRoleParser.isAllowedForFlavor(BuildConfig.APP_FLAVOR, existingToken)) {
            @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
            if (BuildConfig.APP_FLAVOR == "TECHNICIAN") AppRoutes.WEB_ONLY_GATE else AppRoutes.CUSTOMER_ROLE_GATE
        } else {
            @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
            if (BuildConfig.APP_FLAVOR == "TECHNICIAN") AppRoutes.TECHNICIAN_HOME else AppRoutes.CUSTOMER_HOME
        }

        // 5. Extract Deep Link Intent from Notification Click
        pendingDeepLinkRoute.value = resolveDeepLinkRoute(intent, isLoggedIn)

        setContent {
            HomecaremobileTheme(dynamicColor = false) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val isOnline by networkMonitor.isOnline.collectAsState()
                    val navController = rememberNavController()

                    LaunchedEffect(pendingDeepLinkRoute.value) {
                        val route = pendingDeepLinkRoute.value
                        if (!route.isNullOrBlank()) {
                            try {
                                navController.navigate(route)
                            } catch (_: Exception) {
                                // Route resolution safety guard
                            }
                            pendingDeepLinkRoute.value = null
                        }
                    }

                    CompositionLocalProvider(LocalNetworkAvailable provides isOnline) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (!isOnline) HcOfflineBanner()
                            Modifier.weight(1f).AppNavGraph(
                                navController = navController,
                                authViewModel = authViewModel,
                                tokenSessionManager = tokenSessionManager,
                                startDestination = startDestination
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::networkMonitor.isInitialized) networkMonitor.start()
    }

    override fun onStop() {
        if (::networkMonitor.isInitialized) networkMonitor.stop()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tokenSessionManager = TokenSessionManager.getInstance(applicationContext)
        val existingToken = tokenSessionManager.getAccessToken()
        val isLoggedIn = !existingToken.isNullOrBlank() && JwtRoleParser.isAllowedForFlavor(BuildConfig.APP_FLAVOR, existingToken)
        pendingDeepLinkRoute.value = resolveDeepLinkRoute(intent, isLoggedIn)
    }

    private fun resolveDeepLinkRoute(intent: Intent?, isLoggedIn: Boolean): String? {
        return extractDeepLinkFromIntent(intent, isLoggedIn)
    }

    companion object {
        fun resolveDeepLinkRoute(
            bookingId: String?,
            orderId: String?,
            eventType: String?,
            status: String = "00",
            appFlavor: String = BuildConfig.APP_FLAVOR,
            isLoggedIn: Boolean = true
        ): String? {
            if (!isLoggedIn) return null

            return when {
                !bookingId.isNullOrBlank() -> {
                    if (appFlavor == "TECHNICIAN") {
                        "${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId"
                    } else {
                        "${AppRoutes.CUSTOMER_BOOKING_DETAIL}/$bookingId"
                    }
                }
                !orderId.isNullOrBlank() -> {
                    if (appFlavor == "CUSTOMER") {
                        "${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=$orderId&status=$status"
                    } else null
                }
                !eventType.isNullOrBlank() -> {
                    if (appFlavor == "TECHNICIAN") {
                        AppRoutes.TECHNICIAN_NOTIFICATIONS
                    } else {
                        AppRoutes.CUSTOMER_NOTIFICATIONS
                    }
                }
                else -> null
            }
        }

        fun extractDeepLinkFromIntent(intent: Intent?, isLoggedIn: Boolean): String? {
            if (!isLoggedIn || intent == null) return null

            val dataUri = intent.data
            val bookingId = intent.getStringExtra("bookingId")
                ?: intent.getStringExtra("booking_id")
                ?: dataUri?.getQueryParameter("bookingId")
                ?: dataUri?.getQueryParameter("booking_id")

            val orderId = intent.getStringExtra("orderId")
                ?: intent.getStringExtra("order_id")
                ?: dataUri?.getQueryParameter("orderId")
                ?: dataUri?.getQueryParameter("order_id")
                ?: dataUri?.getQueryParameter("vnp_TxnRef")

            val eventType = intent.getStringExtra("eventType")
                ?: intent.getStringExtra("event_type")
                ?: dataUri?.getQueryParameter("eventType")
                ?: dataUri?.getQueryParameter("event_type")

            val status = dataUri?.getQueryParameter("status")
                ?: dataUri?.getQueryParameter("vnp_ResponseCode")
                ?: "00"

            return resolveDeepLinkRoute(
                bookingId = bookingId,
                orderId = orderId,
                eventType = eventType,
                status = status,
                isLoggedIn = isLoggedIn
            )
        }
    }
}
