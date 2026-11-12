package com.tanh.homecare_mobile.feature.technician.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcLightTextSecondary
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusWarning
import com.tanh.homecare_mobile.ui.theme.HcStatusWarningContainer

@Composable
fun TechRoleGateScreen(
    onLogout: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = HcSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(HcStatusWarningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = HcStatusWarning,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.lg))

            Text(
                text = "Tài khoản không thuộc Ca trực KTV",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Text(
                text = "Ứng dụng HomeCare Pro chỉ dành riêng cho Kỹ thuật viên & Đối tác dịch vụ hiện trường.\n\nTài khoản hiện tại của bạn không có vai trò Kỹ thuật viên (TECHNICIAN). Vui lòng sử dụng ứng dụng HomeCare Khách hàng (Customer Super-App) hoặc liên hệ Quản trị viên Trung tâm bảo hành.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = HcLightTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(HcSpacing.xxl))

            HcPrimaryButton(
                text = "Đăng xuất tài khoản này",
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(HcSpacing.md))

            Text(
                text = "Mã lỗi phân quyền: ROLE_ACCESS_DENIED_TECHNICIAN_FLAVOR",
                style = MaterialTheme.typography.bodySmall,
                color = HcLightTextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
