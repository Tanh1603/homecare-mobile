package com.tanh.homecare_mobile.core.notification

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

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

interface NotificationApiService {

    @POST("notification-devices")
    suspend fun registerDevice(
        @Body request: RegisterDeviceRequest
    ): Response<ApiEnvelope<DeviceRegistrationResponse>>
}
