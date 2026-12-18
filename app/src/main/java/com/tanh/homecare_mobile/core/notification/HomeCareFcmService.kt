package com.tanh.homecare_mobile.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.tanh.homecare_mobile.MainActivity
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.core.content.edit

class HomeCareFcmService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "New FCM Token received: ${token.take(10)}...")

        saveCachedToken(token)
        syncTokenWithBackend(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM Message received from: ${remoteMessage.from}")

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: getString(R.string.app_name)
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: ""

        showNotification(title, body, remoteMessage.data)
        NotificationRefreshBus.notifyPushReceived()
    }

    private fun showNotification(title: String, body: String, data: Map<String, String>) {
        createNotificationChannel(this)
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data.forEach { (k, v) -> putExtra(k, v) }
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun saveCachedToken(token: String) {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        prefs.edit { putString(KEY_FCM_TOKEN, token) }
    }

    private fun syncTokenWithBackend(token: String) {
        serviceScope.launch {
            try {
                val tokenSessionManager = TokenSessionManager.getInstance(applicationContext)
                val currentToken = tokenSessionManager.getAccessToken()
                if (currentToken.isNullOrBlank()) {
                    Log.d(TAG, "User not logged in yet; deferred FCM token registration")
                    return@launch
                }

                HomeCareApiClient.initialize(applicationContext)
                val api = HomeCareApiClient.createService<NotificationApiService>()
                val response = api.registerDevice(RegisterDeviceRequest("ANDROID", token))
                if (response.isSuccessful) {
                    response.body()?.data?.id?.let { saveRegisteredDeviceId(applicationContext, it) }
                    Log.i(TAG, "FCM token registered with backend successfully")
                } else {
                    Log.w(TAG, "Backend token registration returned ${response.code()}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register FCM token with backend: ${e.message}")
            }
        }
    }

    companion object {
        private const val TAG = "HomeCareFcmService"
        const val CHANNEL_ID = "homecare_notifications"
        private const val PREFS_NAME = "homecare_fcm_prefs"
        private const val KEY_FCM_TOKEN = "fcm_token"
        private const val KEY_DEVICE_ID = "registered_device_id"

        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val notificationManager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "HomeCare Thông báo",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo đơn hàng, lịch sửa chữa và bảo dưỡng thiết bị"
                    enableLights(true)
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }

        fun getCachedToken(context: Context): String? {
            return context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(KEY_FCM_TOKEN, null)
        }

        fun saveToken(context: Context, token: String) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit { putString(KEY_FCM_TOKEN, token) }
        }

        fun clearCachedToken(context: Context) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit { remove(KEY_FCM_TOKEN) }
        }

        fun getRegisteredDeviceId(context: Context): String? {
            return context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(KEY_DEVICE_ID, null)
        }

        fun saveRegisteredDeviceId(context: Context, deviceId: String) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit { putString(KEY_DEVICE_ID, deviceId) }
        }

        fun clearRegisteredDeviceId(context: Context) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit { remove(KEY_DEVICE_ID) }
        }
    }
}
