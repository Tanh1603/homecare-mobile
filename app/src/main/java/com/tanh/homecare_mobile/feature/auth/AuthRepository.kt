package com.tanh.homecare_mobile.feature.auth

import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.RoleDestination
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.ErrorCodeMapper
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class UserProfileData(
    val id: String,
    val email: String,
    val fullName: String,
    val phoneNumber: String? = null
)

sealed class AuthResult<out T> {
    data class Success<out T>(val data: T) : AuthResult<T>()
    data class Error(val message: String) : AuthResult<Nothing>()
}

class AuthRepository(
    private val tokenSessionManager: TokenSessionManager
) {

    suspend fun login(email: String, password: String): AuthResult<RoleDestination> {
        val trimmedEmail = email.trim().lowercase()
        return try {
            if (HomeCareSupabaseClient.auth.currentSessionOrNull() != null) {
                runCatching { HomeCareSupabaseClient.auth.signOut() }
            }
            HomeCareSupabaseClient.auth.signInWith(Email) {
                this.email = trimmedEmail
                this.password = password
            }

            val session = HomeCareSupabaseClient.auth.currentSessionOrNull()
            val accessToken = session?.accessToken
            val refreshToken = session?.refreshToken ?: ""

            if (!accessToken.isNullOrBlank()) {
                val roles = JwtRoleParser.extractRoles(accessToken)
                tokenSessionManager.saveTokens(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    roles = roles
                )
                val destination = JwtRoleParser.resolveDestination(accessToken)
                AuthResult.Success(destination)
            } else {
                AuthResult.Error("Không thể lấy phiên đăng nhập từ máy chủ.")
            }
        } catch (e: Exception) {
            val errorMessage = ErrorCodeMapper.mapCodeToMessage(
                code = e.message,
                fallback = "Đăng nhập không thành công, vui lòng kiểm tra email và mật khẩu."
            )
            AuthResult.Error(errorMessage)
        }
    }

    suspend fun register(
        email: String,
        password: String,
        fullName: String,
        phoneNumber: String?
    ): AuthResult<UserProfileData> {
        val trimmedEmail = email.trim().lowercase()
        return try {
            HomeCareSupabaseClient.auth.signUpWith(Email) {
                this.email = trimmedEmail
                this.password = password
                data = buildJsonObject {
                    put("full_name", fullName.trim())
                    phoneNumber?.let { put("phone_number", it.trim()) }
                }
            }
            val userId = HomeCareSupabaseClient.auth.currentUserOrNull()?.id ?: "registered-user"
            AuthResult.Success(
                UserProfileData(
                    id = userId,
                    email = trimmedEmail,
                    fullName = fullName,
                    phoneNumber = phoneNumber
                )
            )
        } catch (e: Exception) {
            val friendlyMsg = ErrorCodeMapper.mapCodeToMessage(e.message, e.localizedMessage ?: "Đăng ký thất bại.")
            AuthResult.Error(friendlyMsg)
        }
    }

    suspend fun verifyEmail(email: String, code: String): AuthResult<Unit> {
        val trimmedEmail = email.trim().lowercase()
        val trimmedToken = code.trim()
        return try {
            HomeCareSupabaseClient.auth.verifyEmailOtp(
                type = OtpType.Email.SIGNUP,
                email = trimmedEmail,
                token = trimmedToken
            )
            val session = HomeCareSupabaseClient.auth.currentSessionOrNull()
            session?.accessToken?.let { token ->
                val roles = JwtRoleParser.extractRoles(token)
                tokenSessionManager.saveTokens(
                    accessToken = token,
                    refreshToken = session.refreshToken ?: "",
                    roles = roles
                )
            }
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            val msg = ErrorCodeMapper.mapCodeToMessage(e.message, "Mã xác thực không hợp lệ hoặc đã hết hạn.")
            AuthResult.Error(msg)
        }
    }

    suspend fun resendVerification(email: String): AuthResult<Unit> {
        return try {
            HomeCareSupabaseClient.auth.resendEmail(
                type = OtpType.Email.SIGNUP,
                email = email.trim().lowercase()
            )
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            val msg = ErrorCodeMapper.mapCodeToMessage(e.message, "Không thể gửi lại mã xác thực, vui lòng thử lại sau.")
            AuthResult.Error(msg)
        }
    }

    suspend fun forgotPassword(email: String): AuthResult<Unit> {
        val trimmedEmail = email.trim().lowercase()
        val redirectUrl = "${BuildConfig.WEB_BASE_URL.trimEnd('/')}/auth/callback?next=/reset-password"
        return try {
            HomeCareSupabaseClient.auth.resetPasswordForEmail(
                email = trimmedEmail,
                redirectUrl = redirectUrl
            )
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            val msg = ErrorCodeMapper.mapCodeToMessage(e.message, "Không thể gửi yêu cầu đặt lại mật khẩu.")
            AuthResult.Error(msg)
        }
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): AuthResult<Unit> {
        val trimmedEmail = email.trim().lowercase()
        val trimmedToken = code.trim()
        return try {
            // Verify recovery token first if provided
            if (trimmedToken.isNotBlank()) {
                HomeCareSupabaseClient.auth.verifyEmailOtp(
                    type = OtpType.Email.RECOVERY,
                    email = trimmedEmail,
                    token = trimmedToken
                )
            }
            HomeCareSupabaseClient.auth.updateUser {
                password = newPassword
            }
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            val msg = ErrorCodeMapper.mapCodeToMessage(e.message, "Đặt lại mật khẩu không thành công.")
            AuthResult.Error(msg)
        }
    }

    suspend fun logout(): AuthResult<Unit> {
        runCatching {
            HomeCareSupabaseClient.auth.signOut()
        }
        tokenSessionManager.clearSession()
        return AuthResult.Success(Unit)
    }
}
