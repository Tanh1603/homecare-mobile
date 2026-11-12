package com.tanh.homecare_mobile.core.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorCodeMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun mapsKnownErrorCodesToVietnameseMessages() {
        assertEquals("Dữ liệu gửi lên không hợp lệ.", ErrorCodeMapper.mapCodeToMessage("VALIDATION_ERROR"))
        assertEquals("Dữ liệu đã bị thay đổi bởi phiên khác, vui lòng tải lại.", ErrorCodeMapper.mapCodeToMessage("ETAG_MISMATCH"))
        assertEquals("Trùng lịch làm việc của kỹ thuật viên.", ErrorCodeMapper.mapCodeToMessage("SCHEDULE_CONFLICT"))
        assertEquals("Giỏ hàng không được chứa sản phẩm từ nhiều nhà bán khác nhau.", ErrorCodeMapper.mapCodeToMessage("MIXED_MERCHANT_ORDER"))
        assertEquals("Báo giá đơn hàng đã hết hạn sau 30 phút.", ErrorCodeMapper.mapCodeToMessage("QUOTE_EXPIRED"))
        assertEquals("Sản phẩm đã hết hàng trong kho.", ErrorCodeMapper.mapCodeToMessage("OUT_OF_STOCK"))
        assertEquals("Chưa đủ điều kiện để đánh giá dịch vụ/sản phẩm này.", ErrorCodeMapper.mapCodeToMessage("REVIEW_NOT_ELIGIBLE"))
        assertEquals("Bạn đã gửi đánh giá cho dịch vụ/sản phẩm này rồi.", ErrorCodeMapper.mapCodeToMessage("REVIEW_ALREADY_EXISTS"))
    }

    @Test
    fun fallbackMessageUsedForUnknownErrorCode() {
        val message = ErrorCodeMapper.mapCodeToMessage("SOME_UNKNOWN_CODE", fallback = "Đã xảy ra sự cố.")
        assertEquals("Đã xảy ra sự cố.", message)
    }

    @Test
    fun parsesApiEnvelopeErrorJsonCorrectly() {
        val errorJson = """
            {
                "data": null,
                "meta": {
                    "correlationId": "corr-12345",
                    "timestamp": "2026-11-06T20:00:00Z"
                },
                "error": {
                    "code": "VALIDATION_ERROR",
                    "message": "Validation failed",
                    "details": [
                        {
                            "field": "phoneNumber",
                            "code": "PHONE_INVALID",
                            "message": "Số điện thoại không hợp lệ"
                        }
                    ]
                }
            }
        """.trimIndent()

        val envelope = json.decodeFromString<ApiEnvelope<Unit>>(errorJson)
        assertNotNull(envelope.error)
        assertEquals("VALIDATION_ERROR", envelope.error?.code)
        assertEquals("corr-12345", envelope.meta?.correlationId)
        assertEquals(1, envelope.error?.details?.size)
        assertEquals("phoneNumber", envelope.error?.details?.first()?.field)

        val friendlyMessage = ErrorCodeMapper.getFriendlyMessage(envelope.error)
        assertTrue(friendlyMessage.contains("Số điện thoại không hợp lệ") || friendlyMessage.contains("Dữ liệu gửi lên không hợp lệ"))
    }
}
