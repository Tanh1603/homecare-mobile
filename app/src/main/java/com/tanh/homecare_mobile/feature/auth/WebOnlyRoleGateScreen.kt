package com.tanh.homecare_mobile.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.theme.HcBrandPrimary
import com.tanh.homecare_mobile.ui.theme.HcSpacing

@Composable
fun WebOnlyRoleGateScreen(
    roles: List<String> = emptyList(),
    onLogout: () -> Unit
) {
    val roleNames = roles.joinToString(", ") {
        when (it) {
            "ADMIN" -> "Quản trị viên (Admin)"
            "PROVIDER" -> "Nhà cung cấp dịch vụ (Provider)"
            "MERCHANT" -> "Nhà bán phụ tùng (Merchant)"
            else -> it
        }
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(HcSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.DesktopWindows,
                contentDescription = null,
                tint = HcBrandPrimary,
                modifier = Modifier.size(80.dp)
            )

            Spacer(modifier = Modifier.height(HcSpacing.xl))

            Text(
                text = "Cổng thông tin Quản trị Web",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = HcBrandPrimary
            )

            Spacer(modifier = Modifier.height(HcSpacing.base))

            Text(
                text = "Tài khoản của bạn có vai trò: $roleNames",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Text(
                text = "Ứng dụng di động HomeCare hiện tại chỉ dành cho Khách hàng (Customer) và Kỹ thuật viên (Technician).\n\nVui lòng truy cập hệ thống Web Portal trên trình duyệt máy tính để quản lý dịch vụ, đơn hàng và kho phụ tùng.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(HcSpacing.xxl))

            HcOutlinedButton(
                text = "Đăng xuất tài khoản",
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(0.7f)
            )
        }
    }
}
