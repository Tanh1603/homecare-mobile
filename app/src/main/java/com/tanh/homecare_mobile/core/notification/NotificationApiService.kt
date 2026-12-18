package com.tanh.homecare_mobile.core.notification

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class RegisterDeviceRequest(
    val platform: String = "ANDROID",
    val pushToken: String
)

@Serializable
data class DeviceRegistrationResponse(
    val id: String,
    val recipientId: String,
    val platform: String,
    val pushToken: String,
    val active: Boolean
)

@Serializable
data class NotificationItemDto(
    val id: String,
    val recipientId: String,
    val eventType: String? = null,
    val title: String,
    val body: String,
    val read: Boolean = false,
    val readAt: String? = null,
    val createdAt: String,
    val deeplink: String? = null
)

interface NotificationApiService {

    @POST("notification-devices")
    suspend fun registerDevice(
        @Body request: RegisterDeviceRequest
    ): Response<ApiEnvelope<DeviceRegistrationResponse>>

    @DELETE("notification-devices/{deviceId}")
    suspend fun unregisterDevice(
        @Path("deviceId") deviceId: String
    ): Response<ApiEnvelope<Unit>>

    @GET("notifications")
    suspend fun listNotifications(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 50
    ): Response<ApiEnvelope<PageResponse<NotificationItemDto>>>

    @GET("notifications/unread-count")
    suspend fun getUnreadCount(): Response<ApiEnvelope<Map<String, Long>>>

    @POST("notifications/read-all")
    suspend fun markAllAsRead(): Response<ApiEnvelope<Map<String, Int>>>

    @POST("notifications/{notificationId}/read")
    suspend fun markAsRead(
        @Path("notificationId") notificationId: String
    ): Response<ApiEnvelope<NotificationItemDto>>

    @DELETE("notifications/{notificationId}")
    suspend fun deleteNotification(
        @Path("notificationId") notificationId: String
    ): Response<Unit>
}
