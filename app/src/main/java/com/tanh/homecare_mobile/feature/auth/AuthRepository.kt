package com.tanh.homecare_mobile.feature.auth

import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.RoleDestination
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.ErrorCodeMapper
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import kotlinx.serialization.json.Json
import retrofit2.Response

sealed class AuthResult<out T> {
    data class Success<out T>(val data: T) : AuthResult<T>()
    data class Error(val message: String, val code: String? = null) : AuthResult<Nothing>()
}

class AuthRepository(
    private val apiService: AuthApiService = HomeCareApiClient.createService(),
    private val tokenSessionManager: TokenSessionManager
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun login(email: String, password: String): AuthResult<RoleDestination> {
        return try {
            val response = apiService.login(LoginRequest(email, password))
            if (response.isSuccessful) {
                val tokenData = response.body()?.data
                if (tokenData != null) {
                    val roles = JwtRoleParser.extractRoles(tokenData.accessToken)
                    tokenSessionManager.saveTokens(
                        accessToken = tokenData.accessToken,
                        refreshToken = tokenData.refreshToken,
                        roles = roles
                    )
                    val destination = JwtRoleParser.resolveDestination(tokenData.accessToken)
                    AuthResult.Success(destination)
                } else {
                    AuthResult.Error("Phản hồi đăng nhập không hợp lệ.")
                }
            } else {
                val errorEnvelope = parseErrorBody(response)
                val msg = ErrorCodeMapper.getFriendlyMessage(errorEnvelope?.error)
                AuthResult.Error(msg, errorEnvelope?.error?.code)
            }
        } catch (e: Exception) {
            AuthResult.Error("Không thể kết nối đến máy chủ: ${e.localizedMessage}")
        }
    }

    suspend fun register(email: String, password: String, fullName: String, phoneNumber: String?): AuthResult<UserProfileData> {
        return try {
            val response = apiService.register(RegisterRequest(email, password, fullName, phoneNumber))
            if (response.isSuccessful) {
                val user = response.body()?.data
                if (user != null) {
                    AuthResult.Success(user)
                } else {
                    AuthResult.Error("Phản hồi đăng ký không hợp lệ.")
                }
            } else {
                val errorEnvelope = parseErrorBody(response)
                val msg = ErrorCodeMapper.getFriendlyMessage(errorEnvelope?.error)
                AuthResult.Error(msg, errorEnvelope?.error?.code)
            }
        } catch (e: Exception) {
            AuthResult.Error("Không thể kết nối đến máy chủ: ${e.localizedMessage}")
        }
    }

    suspend fun verifyEmail(email: String, code: String): AuthResult<Unit> {
        return try {
            val response = apiService.verifyEmail(VerifyEmailRequest(email, code))
            if (response.isSuccessful) {
                AuthResult.Success(Unit)
            } else {
                val errorEnvelope = parseErrorBody(response)
                AuthResult.Error(ErrorCodeMapper.getFriendlyMessage(errorEnvelope?.error), errorEnvelope?.error?.code)
            }
        } catch (e: Exception) {
            AuthResult.Error("Lỗi kết nối: ${e.localizedMessage}")
        }
    }

    suspend fun resendVerification(email: String): AuthResult<Unit> {
        return try {
            val response = apiService.resendVerification(ResendVerificationRequest(email))
            if (response.isSuccessful) {
                AuthResult.Success(Unit)
            } else {
                val errorEnvelope = parseErrorBody(response)
                AuthResult.Error(ErrorCodeMapper.getFriendlyMessage(errorEnvelope?.error))
            }
        } catch (e: Exception) {
            AuthResult.Error("Lỗi kết nối: ${e.localizedMessage}")
        }
    }

    suspend fun forgotPassword(email: String): AuthResult<Unit> {
        return try {
            val response = apiService.forgotPassword(ForgotPasswordRequest(email))
            if (response.isSuccessful) {
                AuthResult.Success(Unit)
            } else {
                val errorEnvelope = parseErrorBody(response)
                AuthResult.Error(ErrorCodeMapper.getFriendlyMessage(errorEnvelope?.error))
            }
        } catch (e: Exception) {
            AuthResult.Error("Lỗi kết nối: ${e.localizedMessage}")
        }
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): AuthResult<Unit> {
        return try {
            val response = apiService.resetPassword(ResetPasswordRequest(email, code, newPassword))
            if (response.isSuccessful) {
                AuthResult.Success(Unit)
            } else {
                val errorEnvelope = parseErrorBody(response)
                AuthResult.Error(ErrorCodeMapper.getFriendlyMessage(errorEnvelope?.error))
            }
        } catch (e: Exception) {
            AuthResult.Error("Lỗi kết nối: ${e.localizedMessage}")
        }
    }

    suspend fun logout(): AuthResult<Unit> {
        val refreshToken = tokenSessionManager.getRefreshToken()
        if (!refreshToken.isNullOrBlank()) {
            try {
                apiService.logout(LogoutRequest(refreshToken))
            } catch (_: Exception) {
                // Ignore network failure on logout
            }
        }
        tokenSessionManager.clearSession()
        return AuthResult.Success(Unit)
    }

    private fun <T> parseErrorBody(response: Response<T>): ApiEnvelope<Unit>? {
        return try {
            val bodyString = response.errorBody()?.string() ?: return null
            json.decodeFromString<ApiEnvelope<Unit>>(bodyString)
        } catch (e: Exception) {
            null
        }
    }
}
