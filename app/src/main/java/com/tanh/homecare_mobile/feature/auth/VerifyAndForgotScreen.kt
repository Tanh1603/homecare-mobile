package com.tanh.homecare_mobile.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.theme.HcBrandPrimary
import com.tanh.homecare_mobile.ui.theme.HcSpacing

enum class VerifyMode {
    VERIFY_EMAIL,
    FORGOT_PASSWORD
}

@Composable
fun VerifyAndForgotScreen(
    initialMode: VerifyMode,
    initialEmail: String = "",
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var mode by remember { mutableStateOf(initialMode) }
    var email by remember { mutableStateOf(initialEmail) }
    var code by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var forgotStep by remember { mutableStateOf(1) } // 1: enter email, 2: enter code & new pass

    LaunchedEffect(uiState.errorMessage, uiState.successMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
            if (mode == VerifyMode.FORGOT_PASSWORD && forgotStep == 1) {
                forgotStep = 2
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = HcSpacing.xl)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(HcSpacing.xl))

            Text(
                text = if (mode == VerifyMode.VERIFY_EMAIL) "Xác thực Email" else "Quên mật khẩu",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = HcBrandPrimary
            )
            Spacer(modifier = Modifier.height(HcSpacing.xs))
            Text(
                text = if (mode == VerifyMode.VERIFY_EMAIL)
                    "Nhập mã xác thực đã gửi tới hộp thư của bạn"
                else
                    "Khôi phục mật khẩu tài khoản HomeCare",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(HcSpacing.xl))

            if (mode == VerifyMode.VERIFY_EMAIL) {
                HcTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email",
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                Spacer(modifier = Modifier.height(HcSpacing.base))

                HcTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = "Mã xác thực 6 số",
                    placeholder = "123456",
                    leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Spacer(modifier = Modifier.height(HcSpacing.xl))

                HcPrimaryButton(
                    text = "Xác nhận",
                    isLoading = uiState.isLoading,
                    onClick = { viewModel.verifyEmail(email, code) }
                )

                Spacer(modifier = Modifier.height(HcSpacing.md))

                HcOutlinedButton(
                    text = "Gửi lại mã xác thực",
                    onClick = { viewModel.resendVerification(email) }
                )
            } else {
                // FORGOT PASSWORD
                if (forgotStep == 1) {
                    HcTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Nhập Email tài khoản",
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )

                    Spacer(modifier = Modifier.height(HcSpacing.xl))

                    HcPrimaryButton(
                        text = "Gửi mã đặt lại mật khẩu",
                        isLoading = uiState.isLoading,
                        onClick = { viewModel.forgotPassword(email) }
                    )
                } else {
                    HcTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = "Mã xác thực",
                        placeholder = "123456",
                        leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    Spacer(modifier = Modifier.height(HcSpacing.base))

                    HcTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = "Mật khẩu mới (ít nhất 8 ký tự)",
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )

                    Spacer(modifier = Modifier.height(HcSpacing.xl))

                    HcPrimaryButton(
                        text = "Đặt lại mật khẩu",
                        isLoading = uiState.isLoading,
                        onClick = { viewModel.resetPassword(email, code, newPassword) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(HcSpacing.lg))

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onNavigateToLogin) {
                    Text(
                        text = "Quay lại Đăng nhập",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcBrandPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(HcSpacing.xl))
        }
    }
}
