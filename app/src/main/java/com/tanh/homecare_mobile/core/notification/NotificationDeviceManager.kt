package com.tanh.homecare_mobile.core.notification

import android.content.Context
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object NotificationDeviceManager {

    private const val TAG = "NotificationDeviceMgr"

    suspend fun syncToken(context: Context) = withContext(Dispatchers.IO) {
        try {
            val tokenSessionManager = TokenSessionManager.getInstance(context)
            if (tokenSessionManager.getAccessToken().isNullOrBlank()) {
                Log.d(TAG, "No active user session, skipping FCM token sync")
                return@withContext
            }

            var token = HomeCareFcmService.getCachedToken(context)
            if (token.isNullOrBlank()) {
                token = try {
                    FirebaseMessaging.getInstance().token.await()
                } catch (e: Exception) {
                    Log.w(TAG, "Could not fetch FCM token from Google Play Services: ${e.message}")
                    null
                }
            }

            if (token.isNullOrBlank()) {
                Log.d(TAG, "FCM token unavailable")
                return@withContext
            }

            HomeCareFcmService.saveToken(context, token)

            HomeCareApiClient.initialize(context)
            val api = HomeCareApiClient.createService<NotificationApiService>()
            val response = api.registerDevice(RegisterDeviceRequest("ANDROID", token))
            if (response.isSuccessful) {
                Log.i(TAG, "FCM token synced successfully with backend")
            } else {
                Log.w(TAG, "Sync FCM token responded with code ${response.code()}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error syncing FCM device token: ${e.message}")
        }
    }
}
