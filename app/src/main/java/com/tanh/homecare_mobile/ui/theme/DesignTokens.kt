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

enum class StatusDomain { GENERAL, BOOKING, RETURN, ORDER }

object HcStatusBadgeColors {
    fun forStatus(status: String, domain: StatusDomain = StatusDomain.GENERAL): StatusColor = when (status.uppercase()) {
        "COMPLETED" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Hoàn tất")
        "ACCEPTED" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Đã nghiệm thu")
        "ARCHIVED" -> StatusColor(HcLightTextSecondary, HcLightSurfaceVariant, "Đã lưu trữ")
        "REFUNDED" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Đã hoàn tiền")
        "PAID" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Đã thanh toán")
        "DELIVERED", "FULFILLED" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Đã giao hàng")
        "ACTIVE" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Hoạt động")
        "AVAILABLE" -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, "Sẵn sàng")

        "REQUESTED" -> when (domain) {
            StatusDomain.BOOKING -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Đang tìm thợ")
            StatusDomain.RETURN -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Chờ duyệt hoàn tiền")
            else -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Đang chờ xử lý")
        }
        "PENDING" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Đang tìm thợ")
        "APPROVED_PENDING_MANUAL_REFUND" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Chờ hoàn tiền thủ công")
        "MANUAL_REVIEW" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Cần kiểm tra thủ công")
        "REFUND_SUBMITTED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đang xử lý hoàn tiền")
        "AWAITING_PAYMENT", "PAYMENT_PENDING", "UNPAID" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Chờ thanh toán")
        "ALLOCATION_PENDING", "ASSIGNMENT_PENDING" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Đang điều phối")
        "LOW_STOCK" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Sắp hết hàng")

        "REJECTED", "ALLOCATION_FAILED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Chưa có thợ")
        "PAYMENT_FAILED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Thanh toán lỗi")
        "REFUND_FAILED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Hoàn tiền thất bại")
        "CANCELLED", "VOID" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Đã hủy")
        "SUSPENDED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Tạm ngưng")
        "OUT_OF_STOCK" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Hết hàng")
        "OVERDUE", "EXPIRED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Quá hạn")

        "CONFIRMED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đã xác nhận")
        "ASSIGNED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đã phân công KTV")
        "ALLOCATED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đã gán đơn")
        "SCHEDULED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đã lên lịch")
        "IN_PROGRESS" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đang thực hiện")
        "WAITING_FOR_PARTS" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Đang chờ linh kiện")
        "CUSTOMER_NO_SHOW" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Khách vắng mặt")
        "COMPLETED_PENDING_ACCEPTANCE" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Chờ nghiệm thu")
        "REVISION_REQUESTED" -> StatusColor(HcStatusWarning, HcStatusWarningContainer, "Đã yêu cầu sửa lại")
        "DISPUTED" -> StatusColor(HcStatusDanger, HcStatusDangerContainer, "Đang giải quyết tranh chấp")
        "CLOSED_UNRESOLVED" -> StatusColor(HcLightTextSecondary, HcLightSurfaceVariant, "Đã đóng, chưa giải quyết")
        "STARTED" -> StatusColor(HcStatusInfo, HcStatusInfoContainer, "Đã bắt đầu")

        else -> StatusColor(HcLightTextSecondary, HcLightSurfaceVariant, "Chưa cập nhật")
    }
}
