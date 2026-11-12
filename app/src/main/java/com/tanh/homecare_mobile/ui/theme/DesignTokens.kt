package com.tanh.homecare_mobile.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object HcSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val base: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

object HcRadius {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val full: Dp = 999.dp
}

object HcTouchTarget {
    val minSize: Dp = 48.dp // Chuẩn Android Touch Target (WCAG 2.5.5 / Android Accessibility)
    val iconButton: Dp = 48.dp
    val buttonHeight: Dp = 48.dp
    val largeButtonHeight: Dp = 52.dp
}

object HcElevation {
    val none: Dp = 0.dp
    val card: Dp = 2.dp
    val cardHover: Dp = 4.dp
    val bottomBar: Dp = 8.dp
    val dialog: Dp = 16.dp
}

data class StatusColor(
    val contentColor: Color,
    val containerColor: Color,
    val labelVi: String
)

object HcStatusBadgeColors {
    fun forStatus(status: String): StatusColor = when (status.uppercase()) {
        "COMPLETED" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Hoàn tất")
        "PAID" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Đã thanh toán")
        "FULFILLED" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Đã giao hàng")
        "ACTIVE" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Hoạt động")

        "REQUESTED" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Chờ xác nhận")
        "PAYMENT_PENDING" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Chờ thanh toán")
        "ASSIGNMENT_PENDING" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Đang điều phối")
        "LOW_STOCK" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Sắp hết hàng")

        "REJECTED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Đã từ chối")
        "CANCELLED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Đã hủy")
        "SUSPENDED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Tạm ngưng")
        "OUT_OF_STOCK" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Hết hàng")
        "OVERDUE" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Quá hạn")

        "CONFIRMED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đã xác nhận")
        "ASSIGNED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đã phân công KTV")
        "IN_PROGRESS" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đang thực hiện")
        "STARTED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đã bắt đầu")

        else -> StatusColor(HcLightTextSecondary, HcLightSurfaceVariant, status)
    }
}
