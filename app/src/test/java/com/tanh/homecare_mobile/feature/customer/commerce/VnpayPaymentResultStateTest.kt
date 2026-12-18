package com.tanh.homecare_mobile.feature.customer.commerce

import org.junit.Assert.assertEquals
import org.junit.Test

class VnpayPaymentResultStateTest {

    private fun sampleOrder(
        status: String = "AWAITING_PAYMENT",
        paymentStatus: String = "UNPAID",
        paymentMethod: String = "VNPAY",
        attempts: List<PaymentAttemptResponse> = emptyList()
    ) = OrderResponse(
        id = "ord-1",
        shippingAddress = "123 Nguyen Trai",
        totalAmount = 250_000L,
        status = status,
        paymentStatus = paymentStatus,
        paymentMethod = paymentMethod,
        paymentAttempts = attempts
    )

    @Test
    fun `maps null server status to UNKNOWN instead of FAILED`() {
        val state = resolveVnpayPaymentResultState(
            serverPaymentStatus = null,
            canVerifyWithServer = true,
            clientReportedSuccess = true
        )
        assertEquals(VnpayPaymentResultState.UNKNOWN, state)
    }

    @Test
    fun `maps UNPAID and PENDING to PENDING even when client reported success or cancel`() {
        assertEquals(
            VnpayPaymentResultState.PENDING,
            resolveVnpayPaymentResultState("UNPAID", canVerifyWithServer = true, clientReportedSuccess = true)
        )
        assertEquals(
            VnpayPaymentResultState.PENDING,
            resolveVnpayPaymentResultState("PENDING", canVerifyWithServer = true, clientReportedSuccess = false)
        )
    }

    @Test
    fun `maps PAID and confirmed FAILED strictly from server status`() {
        assertEquals(
            VnpayPaymentResultState.PAID,
            resolveVnpayPaymentResultState("PAID", canVerifyWithServer = true, clientReportedSuccess = false)
        )
        assertEquals(
            VnpayPaymentResultState.FAILED,
            resolveVnpayPaymentResultState("FAILED", canVerifyWithServer = true, clientReportedSuccess = true)
        )
    }

    @Test
    fun `falls back to client report only when server verification is unavailable`() {
        assertEquals(
            VnpayPaymentResultState.FAILED,
            resolveVnpayPaymentResultState(null, canVerifyWithServer = false, clientReportedSuccess = false)
        )
        assertEquals(
            VnpayPaymentResultState.PAID,
            resolveVnpayPaymentResultState(null, canVerifyWithServer = false, clientReportedSuccess = true)
        )
    }

    @Test
    fun `resolves order verification status from latest payment attempt and retryable order state`() {
        val pendingOrder = sampleOrder(
            attempts = listOf(
                PaymentAttemptResponse("a1", "ord-1", amount = 250_000L, status = "PENDING", createdAt = "2026-12-18T10:00:00Z")
            )
        )
        assertEquals("PENDING", resolveOrderPaymentVerificationStatus(pendingOrder))

        val failedRetryableOrder = sampleOrder(
            attempts = listOf(
                PaymentAttemptResponse("a1", "ord-1", amount = 250_000L, status = "PENDING", createdAt = "2026-12-18T10:00:00Z"),
                PaymentAttemptResponse("a2", "ord-1", amount = 250_000L, status = "FAILED", createdAt = "2026-12-18T10:01:00Z")
            )
        )
        assertEquals("FAILED", resolveOrderPaymentVerificationStatus(failedRetryableOrder))

        val expiredOrder = sampleOrder(
            status = "EXPIRED",
            attempts = listOf(
                PaymentAttemptResponse("a1", "ord-1", amount = 250_000L, status = "FAILED", createdAt = "2026-12-18T10:00:00Z")
            )
        )
        assertEquals("PENDING", resolveOrderPaymentVerificationStatus(expiredOrder))

        val paidByOrder = sampleOrder(status = "CONFIRMED", paymentStatus = "PAID")
        assertEquals("PAID", resolveOrderPaymentVerificationStatus(paidByOrder))

        val paidByAttempt = sampleOrder(
            attempts = listOf(
                PaymentAttemptResponse("a1", "ord-1", amount = 250_000L, status = "SUCCEEDED", createdAt = "2026-12-18T10:02:00Z")
            )
        )
        assertEquals("PAID", resolveOrderPaymentVerificationStatus(paidByAttempt))
    }
}
