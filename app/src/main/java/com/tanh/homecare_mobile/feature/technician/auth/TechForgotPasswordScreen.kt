package com.tanh.homecare_mobile.feature.technician.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.feature.auth.AuthViewModel
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcLightTextSecondary
import com.tanh.homecare_mobile.ui.theme.HcSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechForgotPasswordScreen(
    viewModel: AuthViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var step by remember { mutableIntStateOf(1) }

    LaunchedEffect(uiState.errorMessage, uiState.successMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
            if (step == 1) {
                step = 2
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Khôi phục mật khẩu KTV", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = HcSpacing.xl)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(HcSpacing.lg))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HcSpacing.lg)
                ) {
                    Text(
                        text = if (step == 1) "Đặt lại mật khẩu ca trực" else "Nhập mã xác thực & mật khẩu mới",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(HcSpacing.xs))

                    Text(
                        text = if (step == 1) {
                            "Nhập địa chỉ email kỹ thuật viên đã được đăng ký trên hệ thống HomeCare Pro. Chúng tôi sẽ gửi mã/liên kết khôi phục mật khẩu."
                        } else {
                            "Nhập mã OTP từ email (hoặc mở liên kết đặt lại mật khẩu trong email) rồi đặt mật khẩu mới tối thiểu 8 ký tự."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcLightTextSecondary
                    )

                    Spacer(modifier = Modifier.height(HcSpacing.lg))

                    if (step == 1) {
                        HcTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = "Email kỹ thuật viên",
                            placeholder = "ktv@provider.homecare.vn",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Email,
                                    contentDescription = null,
                                    tint = HcBrandSecondary
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(HcSpacing.lg))

                        HcPrimaryButton(
                            text = "Gửi yêu cầu khôi phục",
                            onClick = { viewModel.forgotPassword(email) },
                            isLoading = uiState.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        HcTextField(
                            value = code,
                            onValueChange = { code = it },
                            label = "Mã xác thực từ email",
                            placeholder = "123456",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Pin,
                                    contentDescription = null,
                                    tint = HcBrandSecondary
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(HcSpacing.md))

                        HcTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = "Mật khẩu mới (ít nhất 8 ký tự)",
                            placeholder = "••••••••",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = HcBrandSecondary
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(HcSpacing.lg))

                        HcPrimaryButton(
                            text = "Đặt lại mật khẩu",
                            onClick = { viewModel.resetPassword(email, code, newPassword) },
                            isLoading = uiState.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(HcSpacing.xs))

                        TextButton(
                            onClick = { step = 1 },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = "Đổi email / gửi lại mã",
                                color = HcBrandSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(HcSpacing.xl))

            Text(
                text = "Nếu bạn quên email hoặc số điện thoại đăng ký, vui lòng liên hệ trực tiếp Quản trị viên Trung tâm bảo hành / Service Provider của bạn để được cấp lại mật khẩu.",
                style = MaterialTheme.typography.bodySmall,
                color = HcLightTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = HcSpacing.md)
            )
        }
    }
}
