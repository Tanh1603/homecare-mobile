package com.tanh.homecare_mobile.feature.customer.commerce

internal enum class VnpayPaymentResultState {
    PAID,
    FAILED,
    PENDING,
    EXPIRED,
    UNKNOWN
}

private val RETRYABLE_ORDER_STATUSES = setOf("AWAITING_PAYMENT", "PENDING_PAYMENT", "PAYMENT_FAILED")
private val TERMINAL_UNPAID_ORDER_STATUSES = setOf("EXPIRED", "CANCELLED")

internal fun isTerminalVerificationStatus(status: String): Boolean =
    status.trim().uppercase() in setOf("PAID", "FAILED", "EXPIRED", "CANCELLED")

internal fun resolveOrderPaymentVerificationStatus(order: OrderResponse): String {
    if (order.paymentStatus.equals("PAID", ignoreCase = true) || order.isPaid) {
        return "PAID"
    }
    val latestAttemptStatus = order.paymentAttempts
        .maxByOrNull { it.createdAt.orEmpty() }
        ?.status
        ?.trim()
        ?.uppercase()
    if (latestAttemptStatus == "SUCCEEDED") {
        return "PAID"
    }
    val normalizedOrderStatus = order.status.trim().uppercase()
    if (normalizedOrderStatus in TERMINAL_UNPAID_ORDER_STATUSES) {
        return normalizedOrderStatus
    }
    // P0.2: Never let a stale FAILED order flag override an active PENDING payment attempt.
    if (latestAttemptStatus == "PENDING") {
        return "PENDING"
    }
    val isRetryableOrder = normalizedOrderStatus in RETRYABLE_ORDER_STATUSES
    val hasConfirmedFailure = latestAttemptStatus == "FAILED" || (
        latestAttemptStatus == null && (
            order.paymentStatus.equals("FAILED", ignoreCase = true) ||
                normalizedOrderStatus == "PAYMENT_FAILED"
            )
        )
    if (isRetryableOrder && hasConfirmedFailure) {
        return "FAILED"
    }
    return "PENDING"
}

internal fun resolveVnpayPaymentResultState(
    serverPaymentStatus: String?,
    canVerifyWithServer: Boolean,
    @Suppress("UNUSED_PARAMETER") clientReportedSuccess: Boolean
): VnpayPaymentResultState {
    // P0.1: Never show PAID or FAILED without an authoritative server verification path.
    if (!canVerifyWithServer) {
        return VnpayPaymentResultState.UNKNOWN
    }
    return when (serverPaymentStatus?.trim()?.uppercase()) {
        null -> VnpayPaymentResultState.UNKNOWN
        "PAID" -> VnpayPaymentResultState.PAID
        "FAILED" -> VnpayPaymentResultState.FAILED
        "EXPIRED", "CANCELLED" -> VnpayPaymentResultState.EXPIRED
        "PENDING", "UNPAID", "AWAITING_PAYMENT", "PENDING_PAYMENT" -> VnpayPaymentResultState.PENDING
        else -> VnpayPaymentResultState.UNKNOWN
    }
}
