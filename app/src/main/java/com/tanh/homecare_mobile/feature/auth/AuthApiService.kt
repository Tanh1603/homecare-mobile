package com.tanh.homecare_mobile.feature.auth

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class AuthTokenData(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long? = null,
    val tokenType: String? = "Bearer"
)

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val fullName: String,
    val phoneNumber: String? = null
)

@Serializable
data class UserProfileData(
    val id: String,
    val email: String,
    val fullName: String,
    val phoneNumber: String? = null
)

@Serializable
data class VerifyEmailRequest(
    val email: String,
    val code: String
)

@Serializable
data class ResendVerificationRequest(
    val email: String
)

@Serializable
data class ForgotPasswordRequest(
    val email: String
)

@Serializable
data class ResetPasswordRequest(
    val email: String,
    val code: String,
    val newPassword: String
)

@Serializable
data class LogoutRequest(
    val refreshToken: String
)

interface AuthApiService {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiEnvelope<AuthTokenData>>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiEnvelope<UserProfileData>>

    @POST("auth/verify-email")
    suspend fun verifyEmail(@Body body: VerifyEmailRequest): Response<ApiEnvelope<Unit>>

    @POST("auth/send-verification-email")
    suspend fun resendVerification(@Body body: ResendVerificationRequest): Response<ApiEnvelope<Unit>>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body body: ForgotPasswordRequest): Response<ApiEnvelope<Unit>>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body body: ResetPasswordRequest): Response<ApiEnvelope<Unit>>

    @POST("auth/logout")
    suspend fun logout(@Body body: LogoutRequest): Response<ApiEnvelope<Unit>>
}
