package com.tanh.homecare_mobile.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.core.auth.RoleDestination
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

sealed class AuthNavEvent {
    data class NavigateToHome(val destination: RoleDestination) : AuthNavEvent()
    data class NavigateToVerifyEmail(val email: String) : AuthNavEvent()
    data object NavigateToLogin : AuthNavEvent()
}

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<AuthNavEvent>()
    val navEvents: SharedFlow<AuthNavEvent> = _navEvents.asSharedFlow()

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập đầy đủ email và mật khẩu.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = authRepository.login(email.trim(), password)) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    _navEvents.emit(AuthNavEvent.NavigateToHome(result.data))
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun loginWithGoogleIdToken(idToken: String) {
        if (idToken.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Không nhận được mã xác thực Google.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = authRepository.loginWithGoogleIdToken(idToken)) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    _navEvents.emit(AuthNavEvent.NavigateToHome(result.data))
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun showError(message: String) {
        _uiState.value = _uiState.value.copy(errorMessage = message)
    }

    fun register(email: String, password: String, confirmPass: String, fullName: String, phoneNumber: String?) {
        if (email.isBlank() || password.isBlank() || fullName.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng điền đầy đủ các thông tin bắt buộc.")
            return
        }
        if (password.length < 8) {
            _uiState.value = _uiState.value.copy(errorMessage = "Mật khẩu phải có ít nhất 8 ký tự.")
            return
        }
        if (password != confirmPass) {
            _uiState.value = _uiState.value.copy(errorMessage = "Mật khẩu xác nhận không khớp.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = authRepository.register(email.trim(), password, fullName.trim(), phoneNumber?.trim())) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Đăng ký thành công! Vui lòng xác thực email.")
                    _navEvents.emit(AuthNavEvent.NavigateToVerifyEmail(email.trim()))
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun verifyEmail(email: String, code: String) {
        if (code.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập mã xác thực.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = authRepository.verifyEmail(email.trim(), code.trim())) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Xác thực email thành công! Bạn có thể đăng nhập.")
                    _navEvents.emit(AuthNavEvent.NavigateToLogin)
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun resendVerification(email: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = authRepository.resendVerification(email.trim())) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Đã gửi lại mã xác thực vào email của bạn.")
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun forgotPassword(email: String) {
        if (email.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập email.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = authRepository.forgotPassword(email.trim())) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Mã đặt lại mật khẩu đã được gửi đến email.")
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun resetPassword(email: String, code: String, newPass: String) {
        if (code.isBlank() || newPass.length < 8) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập mã và mật khẩu mới từ 8 ký tự.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = authRepository.resetPassword(email.trim(), code.trim(), newPass)) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Đặt lại mật khẩu thành công! Hãy đăng nhập lại.")
                    _navEvents.emit(AuthNavEvent.NavigateToLogin)
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}
