package com.tanh.homecare_mobile.feature.auth

import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.RoleDestination
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.network.ErrorCodeMapper
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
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

class AuthRepository internal constructor(
    private val hasCurrentSession: () -> Boolean,
    private val signInWithEmail: suspend (String, String) -> Pair<String?, String>,
    private val signOutAuth: suspend () -> Unit,
    private val saveTokensFn: suspend (String, String, List<String>) -> Unit,
    private val clearSessionFn: suspend () -> Unit
) {

    constructor(tokenSessionManager: TokenSessionManager) : this(
        hasCurrentSession = { HomeCareSupabaseClient.auth.currentSessionOrNull() != null },
        signInWithEmail = { email, password ->
            HomeCareSupabaseClient.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val session = HomeCareSupabaseClient.auth.currentSessionOrNull()
            session?.accessToken to (session?.refreshToken ?: "")
        },
        signOutAuth = { HomeCareSupabaseClient.auth.signOut() },
        saveTokensFn = { access, refresh, roles ->
            tokenSessionManager.saveTokens(
                accessToken = access,
                refreshToken = refresh,
                roles = roles
            )
        },
        clearSessionFn = { tokenSessionManager.clearSession() }
    )

    suspend fun login(email: String, password: String): AuthResult<RoleDestination> {
        val trimmedEmail = email.trim().lowercase()
        return try {
            if (hasCurrentSession()) {
                runCatching { signOutAuth() }
            }
            val (accessToken, refreshToken) = signInWithEmail(trimmedEmail, password)

            if (!accessToken.isNullOrBlank()) {
                val destination = JwtRoleParser.resolveDestination(accessToken)
                if (destination == RoleDestination.UNAUTHENTICATED) {
                    runCatching { signOutAuth() }
                    clearSessionFn()
                    return AuthResult.Error("Tài khoản chưa được cấp quyền truy cập ứng dụng.")
                }
                val roles = JwtRoleParser.extractRoles(accessToken)
                saveTokensFn(accessToken, refreshToken, roles)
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

    suspend fun loginWithGoogleIdToken(idToken: String): AuthResult<RoleDestination> {
        return try {
            if (hasCurrentSession()) {
                runCatching { signOutAuth() }
            }
            HomeCareSupabaseClient.auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
            }
            val session = HomeCareSupabaseClient.auth.currentSessionOrNull()
            val accessToken = session?.accessToken
            if (!accessToken.isNullOrBlank()) {
                val destination = JwtRoleParser.resolveDestination(accessToken)
                if (destination == RoleDestination.UNAUTHENTICATED) {
                    runCatching { signOutAuth() }
                    clearSessionFn()
                    return AuthResult.Error("Tài khoản chưa được cấp quyền truy cập ứng dụng.")
                }
                val roles = JwtRoleParser.extractRoles(accessToken)
                saveTokensFn(accessToken, session.refreshToken, roles)
                AuthResult.Success(destination)
            } else {
                AuthResult.Error("Không thể lấy phiên đăng nhập từ Google.")
            }
        } catch (e: Exception) {
            val msg = ErrorCodeMapper.mapCodeToMessage(
                code = e.message,
                fallback = "Đăng nhập Google không thành công, vui lòng thử lại."
            )
            AuthResult.Error(msg)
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
                saveTokensFn(token, session.refreshToken ?: "", roles)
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
            signOutAuth()
        }
        clearSessionFn()
        return AuthResult.Success(Unit)
    }
}
