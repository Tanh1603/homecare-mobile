package com.tanh.homecare_mobile.core.auth

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.messaging.FirebaseMessaging
import com.tanh.homecare_mobile.core.notification.HomeCareFcmService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private val Context.dataStore by preferencesDataStore(name = "homecare_auth_prefs")

class TokenSessionManager(private val context: Context) {

    companion object {
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_USER_ROLES = stringPreferencesKey("user_roles")

        @Volatile
        private var instance: TokenSessionManager? = null

        fun getInstance(context: Context): TokenSessionManager {
            return instance ?: synchronized(this) {
                instance ?: TokenSessionManager(context.applicationContext).also { instance = it }
            }
        }
    }

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var cachedRefreshToken: String? = null

    init {
        CoroutineScope(Dispatchers.IO).launch {
            context.dataStore.data.collectLatest { prefs ->
                cachedAccessToken = prefs[KEY_ACCESS_TOKEN]
                cachedRefreshToken = prefs[KEY_REFRESH_TOKEN]
            }
        }
    }

    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_ACCESS_TOKEN] }
    val userRolesFlow: Flow<String?> = context.dataStore.data.map { it[KEY_USER_ROLES] }

    fun getAccessToken(): String? = cachedAccessToken

    fun getRefreshToken(): String? = cachedRefreshToken

    suspend fun saveTokens(accessToken: String, refreshToken: String, roles: List<String> = emptyList()) {
        cachedAccessToken = accessToken
        cachedRefreshToken = refreshToken
        context.dataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
            prefs[KEY_USER_ROLES] = roles.joinToString(",")
        }
        try {
            com.tanh.homecare_mobile.core.notification.NotificationDeviceManager.syncToken(context)
        } catch (_: Exception) {
            // Non-critical background push token sync failure
        }
    }

    suspend fun clearSession() {
        if (!cachedAccessToken.isNullOrBlank()) {
            try {
                withTimeoutOrNull(2000L) {
                    com.tanh.homecare_mobile.core.notification.NotificationDeviceManager.unregisterDevice(context)
                }
            } catch (_: Exception) {
                // Best-effort device unregister before clearing token
            }
        }
        com.tanh.homecare_mobile.feature.customer.ai.StudySessionRegistry.clear()
        cachedAccessToken = null
        cachedRefreshToken = null
        try {
            context.dataStore.edit { prefs ->
                prefs.remove(KEY_ACCESS_TOKEN)
                prefs.remove(KEY_REFRESH_TOKEN)
                prefs.remove(KEY_USER_ROLES)
            }
        } catch (_: Exception) {
            // DataStore write safeguard
        }
        try {
            HomeCareFcmService.clearCachedToken(context)
            withContext(Dispatchers.IO) {
                withTimeoutOrNull(2000L) {
                    FirebaseMessaging.getInstance().deleteToken().await()
                }
            }
        } catch (_: Exception) {
            // Non-blocking fallback
        }
    }
}
