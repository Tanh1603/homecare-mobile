package com.tanh.homecare_mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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

enum class StatusDomain { GENERAL, BOOKING, RETURN, ORDER, SCHEDULE, QUOTATION }

private enum class StatusTone { SUCCESS, WARNING, INFO, DANGER, NEUTRAL }

object HcStatusBadgeColors {
    private fun classifyStatus(
        status: String,
        domain: StatusDomain = StatusDomain.GENERAL
    ): Pair<StatusTone, String> = when (status.uppercase()) {
        "COMPLETED" -> StatusTone.SUCCESS to "Hoàn tất"
        "ACCEPTED" -> StatusTone.SUCCESS to "Đã nghiệm thu"
        "ARCHIVED" -> StatusTone.NEUTRAL to "Đã lưu trữ"
        "REFUNDED" -> StatusTone.SUCCESS to "Đã hoàn tiền"
        "PAID" -> StatusTone.SUCCESS to "Đã thanh toán"
        "DELIVERED", "FULFILLED" -> StatusTone.SUCCESS to "Đã giao hàng"
        "ACTIVE" -> StatusTone.SUCCESS to "Hoạt động"
        "AVAILABLE" -> StatusTone.SUCCESS to "Sẵn sàng"

        "REQUESTED" -> when (domain) {
            StatusDomain.BOOKING -> StatusTone.WARNING to "Đang tìm thợ"
            StatusDomain.RETURN -> StatusTone.WARNING to "Chờ duyệt hoàn tiền"
            StatusDomain.SCHEDULE -> StatusTone.WARNING to "Chờ duyệt"
            else -> StatusTone.WARNING to "Đang chờ xử lý"
        }
        "PENDING" -> when (domain) {
            StatusDomain.SCHEDULE, StatusDomain.QUOTATION -> StatusTone.WARNING to "Chờ duyệt"
            StatusDomain.RETURN -> StatusTone.WARNING to "Chờ duyệt hoàn tiền"
            StatusDomain.ORDER -> StatusTone.WARNING to "Chờ xử lý"
            else -> StatusTone.WARNING to "Đang tìm thợ"
        }
        "APPROVED" -> StatusTone.SUCCESS to "Đã duyệt"
        "QUOTED" -> StatusTone.INFO to "Đã báo giá"
        "APPROVED_PENDING_MANUAL_REFUND" -> StatusTone.WARNING to "Chờ hoàn tiền thủ công"
        "MANUAL_REVIEW" -> StatusTone.WARNING to "Cần kiểm tra thủ công"
        "REFUND_SUBMITTED" -> StatusTone.INFO to "Đang xử lý hoàn tiền"
        "AWAITING_PAYMENT", "PAYMENT_PENDING", "UNPAID" -> StatusTone.WARNING to "Chờ thanh toán"
        "ALLOCATION_PENDING", "ASSIGNMENT_PENDING" -> StatusTone.WARNING to "Đang điều phối"
        "LOW_STOCK" -> StatusTone.WARNING to "Sắp hết hàng"

        "REJECTED" -> when (domain) {
            StatusDomain.SCHEDULE, StatusDomain.QUOTATION, StatusDomain.RETURN -> StatusTone.DANGER to "Đã từ chối"
            else -> StatusTone.DANGER to "Chưa có thợ"
        }
        "ALLOCATION_FAILED" -> StatusTone.DANGER to "Chưa có thợ"
        "PAYMENT_FAILED" -> StatusTone.DANGER to "Thanh toán lỗi"
        "REFUND_FAILED" -> StatusTone.DANGER to "Hoàn tiền thất bại"
        "CANCELLED", "VOID" -> StatusTone.DANGER to "Đã hủy"
        "SUSPENDED" -> StatusTone.DANGER to "Tạm ngưng"
        "OUT_OF_STOCK" -> StatusTone.DANGER to "Hết hàng"
        "OVERDUE", "EXPIRED" -> StatusTone.DANGER to "Quá hạn"

        "CONFIRMED" -> StatusTone.INFO to "Đã xác nhận"
        "ASSIGNED" -> StatusTone.INFO to "Đã phân công KTV"
        "ALLOCATED" -> StatusTone.INFO to "Đã gán đơn"
        "SCHEDULED" -> StatusTone.INFO to "Đã lên lịch"
        "IN_PROGRESS" -> StatusTone.INFO to "Đang thực hiện"
        "WAITING_FOR_PARTS" -> StatusTone.WARNING to "Đang chờ linh kiện"
        "CUSTOMER_NO_SHOW" -> StatusTone.WARNING to "Khách vắng mặt"
        "COMPLETED_PENDING_ACCEPTANCE" -> StatusTone.INFO to "Chờ nghiệm thu"
        "REVISION_REQUESTED" -> StatusTone.WARNING to "Đã yêu cầu sửa lại"
        "DISPUTED" -> StatusTone.DANGER to "Đang giải quyết tranh chấp"
        "CLOSED_UNRESOLVED" -> StatusTone.NEUTRAL to "Đã đóng, chưa giải quyết"
        "STARTED" -> StatusTone.INFO to "Đã bắt đầu"

        else -> StatusTone.NEUTRAL to "Chưa cập nhật"
    }

    fun forStatus(status: String, domain: StatusDomain = StatusDomain.GENERAL): StatusColor {
        val (tone, labelVi) = classifyStatus(status, domain)
        return when (tone) {
            StatusTone.SUCCESS -> StatusColor(HcStatusSuccess, HcStatusSuccessContainer, labelVi)
            StatusTone.WARNING -> StatusColor(HcStatusWarning, HcStatusWarningContainer, labelVi)
            StatusTone.INFO -> StatusColor(HcStatusInfo, HcStatusInfoContainer, labelVi)
            StatusTone.DANGER -> StatusColor(HcStatusDanger, HcStatusDangerContainer, labelVi)
            StatusTone.NEUTRAL -> StatusColor(HcLightTextSecondary, HcLightSurfaceVariant, labelVi)
        }
    }

    @Composable
    fun resolveColors(status: String, domain: StatusDomain = StatusDomain.GENERAL): StatusColor {
        val (tone, labelVi) = classifyStatus(status, domain)
        val semantic = MaterialTheme.hcSemanticColors
        val scheme = MaterialTheme.colorScheme
        return when (tone) {
            StatusTone.SUCCESS -> StatusColor(semantic.success, semantic.successContainer, labelVi)
            StatusTone.WARNING -> StatusColor(semantic.warning, semantic.warningContainer, labelVi)
            StatusTone.INFO -> StatusColor(semantic.info, semantic.infoContainer, labelVi)
            StatusTone.DANGER -> StatusColor(scheme.onErrorContainer, scheme.errorContainer, labelVi)
            StatusTone.NEUTRAL -> StatusColor(scheme.onSurfaceVariant, scheme.surfaceVariant, labelVi)
        }
    }
}
