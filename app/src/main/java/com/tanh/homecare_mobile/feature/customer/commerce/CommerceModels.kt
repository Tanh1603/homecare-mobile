package com.tanh.homecare_mobile.feature.customer.commerce

import kotlinx.serialization.Serializable

@Serializable
data class PriceDto(
    val amount: String,
    val currency: String = "VND"
)

@Serializable
data class ProductDto(
    val id: String,
    val merchantId: String,
    val merchantName: String? = null,
    val name: String,
    val category: String,
    val unit: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val price: PriceDto = PriceDto("0", "VND"),
    val unitPrice: Double? = null,
    val availableQty: Int = 0,
    val inStock: Boolean = true,
    val ratingAvg: Double? = null,
    val productType: String? = null, // MAJOR_PART, SMALL_PART, TOOL, SUPPLY
    val warrantyMonths: Int = 0,
    val returnWindowDays: Int = 0
) {
    val hasWarranty: Boolean get() = warrantyMonths > 0
    val isReturnable: Boolean get() = returnWindowDays > 0

    val formattedPrice: String
        get() = try {
            val num = price.amount.toLong()
            String.format(java.util.Locale.GERMANY, "%,d ₫", num)
        } catch (e: Exception) {
            "${price.amount} ₫"
        }
}

@Serializable
data class ServiceOfferingItemDto(
    val id: String,
    val providerId: String,
    val providerName: String? = null,
    val name: String,
    val category: String,
    val referencePrice: Double? = null,
    val estimatedDurationMinutes: Int? = null
) {
    val formattedPrice: String
        get() = referencePrice?.let {
            String.format(java.util.Locale.GERMANY, "%,.0f ₫", it)
        } ?: "Liên hệ báo giá"
}

@Serializable
data class OrderLineRequest(
    val productId: String,
    val quantity: Int
)

@Serializable
data class CreateOrderRequest(
    val items: List<OrderLineRequest>,
    val shippingAddress: String
)

@Serializable
data class OrderLineResponse(
    val id: String,
    val productId: String,
    val productName: String,
    val quantity: Int,
    val unitPrice: Long,
    val lineTotal: Long,
    val fulfillmentStatus: String = "PENDING"
) {
    val formattedLineTotal: String
        get() = String.format(java.util.Locale.GERMANY, "%,d ₫", lineTotal)
}

@Serializable
data class CreatePaymentAttemptRequest(
    val returnUrl: String = "homecare://payment-result"
)

@Serializable
data class PaymentAttemptResponse(
    val id: String,
    val orderId: String,
    val txnRef: String? = null,
    val provider: String = "VNPAY",
    val amount: Long,
    val status: String,
    val paymentUrl: String? = null,
    val createdAt: String? = null
)

@Serializable
data class OrderResponse(
    val id: String,
    val buyerProfileId: String? = null,
    val merchantId: String? = null,
    val shippingAddress: String,
    val totalAmount: Long,
    val status: String, // PENDING_PAYMENT, PAID, CONFIRMED, CANCELLED, REFUNDED
    val paymentStatus: String, // UNPAID, AUTHORIZED, PAID, FAILED
    val lines: List<OrderLineResponse> = emptyList(),
    val paymentAttempts: List<PaymentAttemptResponse> = emptyList()
) {
    val formattedTotalAmount: String
        get() = String.format(java.util.Locale.GERMANY, "%,d ₫", totalAmount)

    val isPendingPayment: Boolean
        get() = status == "PENDING_PAYMENT" || paymentStatus == "UNPAID"

    val isPaid: Boolean
        get() = paymentStatus == "PAID"
}

@Serializable
data class CreateOrderReturnRequest(
    val returnType: String, // REFUND, EXCHANGE
    val quantity: Int,
    val reason: String
)

@Serializable
data class OrderReturnResponse(
    val id: String,
    val orderId: String,
    val orderLineId: String,
    val buyerProfileId: String,
    val returnType: String,
    val quantity: Int,
    val reason: String,
    val status: String, // REQUESTED, APPROVED, REJECTED, COMPLETED
    val resolutionNote: String? = null,
    val createdAt: String? = null
)
