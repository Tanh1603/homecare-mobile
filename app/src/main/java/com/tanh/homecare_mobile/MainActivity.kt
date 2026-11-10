package com.tanh.homecare_mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.RoleDestination
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.feature.auth.AuthRepository
import com.tanh.homecare_mobile.feature.auth.AuthViewModel
import com.tanh.homecare_mobile.navigation.AppNavGraph
import com.tanh.homecare_mobile.navigation.AppRoutes
import com.tanh.homecare_mobile.ui.theme.HomecaremobileTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize API Client
        HomeCareApiClient.initialize(applicationContext)

        val tokenSessionManager = TokenSessionManager.getInstance(applicationContext)
        val authRepository = AuthRepository(tokenSessionManager = tokenSessionManager)
        val authViewModel = AuthViewModel(authRepository)

        // 2. Resolve start destination based on existing token and current App Flavor
        val existingToken = tokenSessionManager.getAccessToken()
        val startDestination = if (existingToken.isNullOrBlank()) {
            AppRoutes.LOGIN
        } else if (!JwtRoleParser.isAllowedForFlavor(BuildConfig.APP_FLAVOR, existingToken)) {
            if (BuildConfig.APP_FLAVOR == "TECHNICIAN") AppRoutes.WEB_ONLY_GATE else AppRoutes.CUSTOMER_ROLE_GATE
        } else {
            when (JwtRoleParser.resolveDestination(existingToken)) {
                RoleDestination.CUSTOMER_APP -> AppRoutes.CUSTOMER_HOME
                RoleDestination.TECHNICIAN_APP -> AppRoutes.TECHNICIAN_HOME
                RoleDestination.WEB_ONLY_GATE -> AppRoutes.WEB_ONLY_GATE
                RoleDestination.UNAUTHENTICATED -> AppRoutes.LOGIN
            }
        }

        setContent {
            HomecaremobileTheme(dynamicColor = false) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    AppNavGraph(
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
