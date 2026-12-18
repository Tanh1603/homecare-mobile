package com.tanh.homecare_mobile.core.network

import java.io.FileNotFoundException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ErrorCodeMapper {

    private val errorMessages = mapOf(
        // Auth & Supabase Error Codes
        "invalid_credentials" to "Email hoặc mật khẩu không chính xác.",
        "user_already_exists" to "Email này đã được đăng ký tài khoản.",
        "over_email_send_rate_limit" to "Bạn đã gửi yêu cầu quá thường xuyên. Vui lòng đợi trong giây lát.",
        "email_not_confirmed" to "Email chưa được xác thực. Vui lòng kiểm tra hộp thư.",
        "invalid_grant" to "Thông tin đăng nhập không hợp lệ hoặc đã hết hạn.",
        "user_not_found" to "Không tìm thấy tài khoản người dùng tương ứng.",
        "weak_password" to "Mật khẩu quá ngắn hoặc không đủ độ bảo mật.",

        // System & Security Error Codes
        "VALIDATION_ERROR" to "Dữ liệu gửi lên không hợp lệ.",
        "VALIDATION_FAILED" to "Dữ liệu gửi lên không đúng định dạng yêu cầu.",
        "ETAG_MISMATCH" to "Dữ liệu đã bị thay đổi bởi phiên khác, vui lòng tải lại.",
        "PRECONDITION_REQUIRED" to "Yêu cầu phiên bản dữ liệu hiện tại (ETag).",
        "IDEMPOTENCY_KEY_REUSED" to "Yêu cầu này đã được xử lý trước đó với nội dung khác.",
        "UNAUTHORIZED" to "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.",
        "TOKEN_REVOKED" to "Tài khoản đã đăng xuất ở thiết bị khác.",
        "FORBIDDEN" to "Bạn không có quyền thực hiện thao tác này.",
        "RESOURCE_FORBIDDEN" to "Bạn không có quyền truy cập dữ liệu này.",
        "RESOURCE_NOT_FOUND" to "Không tìm thấy dữ liệu yêu cầu.",
        "INTERNAL_SERVER_ERROR" to "Hệ thống gặp sự cố máy chủ, vui lòng thử lại sau.",

        // Domain: Provider & Schedule
        "SCHEDULE_CONFLICT" to "Trùng lịch làm việc của kỹ thuật viên.",
        "SCHEDULE_OVERLAP" to "Khung giờ làm việc bị trùng lặp.",
        "SCHEDULE_ALLOCATION_CONFLICT" to "Kỹ thuật viên đã được phân công vào ca này.",
        "PROVIDER_NOT_FOUND" to "Không tìm thấy đối tác / cửa hàng cung cấp.",
        "TECHNICIAN_NOT_FOUND" to "Không tìm thấy thông tin kỹ thuật viên.",

        // Domain: Booking
        "BOOKING_INVALID_STATE" to "Trạng thái đặt lịch không hợp lệ cho thao tác này.",
        "BOOKING_STATE_CONFLICT" to "Trạng thái đơn dịch vụ đã thay đổi.",
        "BOOKING_NOT_FOUND" to "Không tìm thấy lịch hẹn dịch vụ.",
        "SERVICE_NOT_AVAILABLE" to "Dịch vụ hiện không khả dụng tại khu vực của bạn.",
        "WARRANTY_EXPIRED" to "Thời hạn bảo hành của thiết bị đã hết.",
        "WARRANTY_INVALID" to "Thẻ bảo hành không hợp lệ hoặc không thuộc đơn vị cung cấp.",

        // Domain: Commerce & Orders
        "MIXED_MERCHANT_ORDER" to "Giỏ hàng không được chứa sản phẩm từ nhiều nhà bán khác nhau.",
        "QUOTE_EXPIRED" to "Báo giá đơn hàng đã hết hạn sau 30 phút.",
        "ORDER_QUOTE_EXPIRED" to "Báo giá đơn hàng đã hết hạn sau 15 phút.",
        "STOCK_INSUFFICIENT" to "Số lượng tồn kho không đủ.",
        "OUT_OF_STOCK" to "Sản phẩm đã hết hàng trong kho.",
        "ORDER_NOT_FOUND" to "Không tìm thấy đơn hàng yêu cầu.",
        "ORDER_LINE_NOT_FOUND" to "Không tìm thấy mặt hàng trong đơn.",
        "ORDER_LINE_NOT_DELIVERED" to "Hàng chưa được giao thành công nên không thể đổi trả.",
        "RETURN_WINDOW_EXPIRED" to "Đã quá thời hạn đổi trả cho phép.",
        "RETURN_QUANTITY_EXCEEDED" to "Số lượng yêu cầu đổi trả vượt quá số lượng đã mua.",

        // Domain: Reviews
        "REVIEW_NOT_ELIGIBLE" to "Chưa đủ điều kiện để đánh giá dịch vụ/sản phẩm này.",
        "REVIEW_ALREADY_EXISTS" to "Bạn đã gửi đánh giá cho dịch vụ/sản phẩm này rồi."
    )

    fun mapCodeToMessage(code: String?, fallback: String = "Đã xảy ra sự cố không xác định."): String {
        if (code.isNullOrBlank()) return fallback
        errorMessages[code]?.let { return it }
        val lower = code.lowercase()
        errorMessages.entries.firstOrNull { (key, _) -> lower.contains(key.lowercase()) }?.let { return it.value }
        return fallback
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

    fun getFriendlyMessage(errorCode: String?, serverMessage: String?): String {
        if (errorCode != null && errorMessages.containsKey(errorCode)) {
            return errorMessages.getValue(errorCode)
        }
        return serverMessage ?: "Đã xảy ra lỗi không xác định."
    }

    fun toUserMessage(
        error: Throwable?,
        fallback: String = "Đã xảy ra lỗi. Vui lòng thử lại."
    ): String {
        if (error == null) return fallback
        return when (error) {
            is SocketTimeoutException -> "Kết nối quá thời gian chờ. Vui lòng kiểm tra mạng và thử lại."
            is UnknownHostException,
            is ConnectException -> "Không thể kết nối máy chủ. Vui lòng kiểm tra kết nối mạng."
            is FileNotFoundException,
            is SecurityException -> "Không thể truy cập tệp đã chọn. Vui lòng chọn lại."
            is IOException -> "Lỗi đường truyền mạng. Vui lòng thử lại sau."
            else -> {
                val raw = error.message?.trim().orEmpty()
                when {
                    raw.isBlank() -> fallback
                    raw.contains("401") || raw.contains("unauthorized", ignoreCase = true) ->
                        "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại."
                    raw.contains("403") || raw.contains("forbidden", ignoreCase = true) ->
                        "Bạn không có quyền thực hiện thao tác này."
                    raw.contains("timeout", ignoreCase = true) || raw.contains("timed out", ignoreCase = true) ->
                        "Kết nối quá thời gian chờ. Vui lòng thử lại."
                    raw.startsWith("HTTP ", ignoreCase = true) ||
                        raw.contains("Exception") ||
                        raw.contains("java.") ||
                        raw.contains("javax.") ||
                        raw.contains("okhttp") ||
                        raw.contains("Failed to connect", ignoreCase = true) -> fallback
                    else -> mapCodeToMessage(raw, fallback = raw)
                }
            }
        }
    }
}
