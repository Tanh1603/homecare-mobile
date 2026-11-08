package com.tanh.homecare_mobile.core.network

object ErrorCodeMapper {

    private val errorMessages = mapOf(
        "VALIDATION_ERROR" to "Dữ liệu gửi lên không hợp lệ.",
        "ETAG_MISMATCH" to "Dữ liệu đã bị thay đổi bởi phiên khác, vui lòng tải lại.",
        "PRECONDITION_REQUIRED" to "Yêu cầu phiên bản dữ liệu hiện tại (ETag).",
        "IDEMPOTENCY_KEY_REUSED" to "Yêu cầu này đã được xử lý trước đó với nội dung khác.",
        "SCHEDULE_CONFLICT" to "Trùng lịch làm việc của kỹ thuật viên.",
        "SCHEDULE_OVERLAP" to "Khung giờ làm việc bị trùng lặp.",
        "BOOKING_INVALID_STATE" to "Trạng thái đặt lịch không hợp lệ cho thao tác này.",
        "BOOKING_STATE_CONFLICT" to "Trạng thái đơn dịch vụ đã thay đổi.",
        "MIXED_MERCHANT_ORDER" to "Giỏ hàng không được chứa sản phẩm từ nhiều nhà bán khác nhau.",
        "QUOTE_EXPIRED" to "Báo giá đơn hàng đã hết hạn sau 30 phút.",
        "STOCK_INSUFFICIENT" to "Số lượng tồn kho không đủ.",
        "OUT_OF_STOCK" to "Sản phẩm đã hết hàng trong kho.",
        "REVIEW_NOT_ELIGIBLE" to "Chưa đủ điều kiện để đánh giá dịch vụ/sản phẩm này.",
        "REVIEW_ALREADY_EXISTS" to "Bạn đã gửi đánh giá cho dịch vụ/sản phẩm này rồi.",
        "UNAUTHORIZED" to "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.",
        "TOKEN_REVOKED" to "Tài khoản đã đăng xuất ở thiết bị khác.",
        "FORBIDDEN" to "Bạn không có quyền thực hiện thao tác này.",
        "RESOURCE_FORBIDDEN" to "Bạn không có quyền truy cập dữ liệu này.",
        "RESOURCE_NOT_FOUND" to "Không tìm thấy dữ liệu yêu cầu.",
        "INTERNAL_SERVER_ERROR" to "Hệ thống gặp sự cố máy chủ, vui lòng thử lại sau."
    )

    fun mapCodeToMessage(code: String?, fallback: String = "Đã xảy ra sự cố không xác định."): String {
        if (code == null) return fallback
        return errorMessages[code] ?: fallback
    }

    fun getFriendlyMessage(error: ApiError?): String {
        if (error == null) return "Thao tác thành công."
        if (error.details.isNotEmpty()) {
            val firstDetailMessage = error.details.firstNotNullOfOrNull { it.message }
            if (!firstDetailMessage.isNullOrBlank()) {
                return firstDetailMessage
            }
        }
        return mapCodeToMessage(error.code, fallback = error.message ?: "Đã xảy ra lỗi.")
    }
}
