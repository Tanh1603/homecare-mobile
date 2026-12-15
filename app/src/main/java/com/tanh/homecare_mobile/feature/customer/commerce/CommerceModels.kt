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
    val reviewCount: Int = 0,
    val productType: String? = null, // MAJOR_PART, SMALL_PART, TOOL, SUPPLY
    val warrantyMonths: Int = 0,
    val returnWindowDays: Int = 0,
    val installable: Boolean = false,
    val defaultInstallCategory: String? = null
) {
    val hasWarranty: Boolean get() = warrantyMonths > 0
    val isReturnable: Boolean get() = returnWindowDays > 0
    val isAvailableInStock: Boolean get() = inStock && availableQty > 0
    val stockLabelVi: String get() = if (isAvailableInStock) "Còn $availableQty" else "Hết hàng"

    val resolvedUnitPrice: Long
        get() = unitPrice?.toLong() ?: (price.amount.toLongOrNull() ?: 0L)

    val formattedPrice: String
        get() = String.format(java.util.Locale.GERMANY, "%,d ₫", resolvedUnitPrice)
}

@Serializable
data class ServiceOfferingItemDto(
    val id: String,
    val providerId: String,
    val providerName: String? = null,
    val name: String,
    val category: String,
    val basePrice: Long? = null,
    val referencePrice: Double? = null,
    val estimatedDurationMinutes: Int? = null,
    val thumbnailUrl: String? = null,
    val priceType: String? = null,
    val providerRatingAvg: Double = 0.0,
    val providerReviewCount: Int = 0
) {
    val isQuoteRequired: Boolean
        get() = priceType.equals("QUOTE_REQUIRED", ignoreCase = true) || effectivePrice == null

    val effectivePrice: Long?
        get() = basePrice ?: referencePrice?.toLong()

    val formattedPrice: String
        get() = if (priceType.equals("QUOTE_REQUIRED", ignoreCase = true)) {
            "Khảo sát báo giá"
        } else {
            effectivePrice?.let {
                String.format(java.util.Locale.GERMANY, "%,d ₫", it)
            } ?: "Khảo sát báo giá"
        }
}

@Serializable
data class OrderLineRequest(
    val productId: String,
    val quantity: Int,
    val targetDeviceId: String? = null,
    val acknowledgeUnknownCompatibility: Boolean? = null
)

@Serializable
data class PartCompatibilityResultDto(
    val partProductId: String,
    val status: String,
    val source: String? = null,
    val version: String? = null
)

@Serializable
data class CommerceCapabilitiesResponse(
    val codEnabled: Boolean = false,
    val manualRefundClaimEnabled: Boolean = false
)

@Serializable
data class CreateOrderRequest(
    val items: List<OrderLineRequest>,
    val shippingAddress: String? = null,
    val shippingAddressId: String? = null,
    val installOfferingId: String? = null,
    val serviceAddressId: String? = null,
    val preferredInstallStart: String? = null,
    val installProviderId: String? = null,
    val installConsentAccepted: Boolean? = null,
    val installConsentVersion: String? = null,
    val bookingId: String? = null,
    val paymentMethod: String = "VNPAY"
)

@Serializable
data class AddressSnapshotDto(
    val addressId: String? = null,
    val recipientName: String? = null,
    val phoneNumber: String? = null,
    val addressLine: String? = null,
    val wardCode: String? = null,
    val wardName: String? = null,
    val provinceCode: String? = null,
    val provinceName: String? = null,
    val formattedAddress: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Serializable
data class OrderLineResponse(
    val id: String,
    val productId: String,
    val productName: String,
    val quantity: Int,
    val unitPrice: Long,
    val lineTotal: Long,
    val fulfillmentStatus: String = "PENDING",
    val targetDeviceId: String? = null,
    val deliveredQuantity: Int = 0,
    val deliveredUnitKeys: List<String> = emptyList(),
    val compatibilityStatus: String? = null,
    val compatibilityAcknowledged: Boolean = false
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
    val shippingAddressSnapshot: AddressSnapshotDto? = null,
    val totalAmount: Long,
    val status: String, // AWAITING_PAYMENT, CONFIRMED, PAYMENT_FAILED, DELIVERED
    val paymentStatus: String, // UNPAID, PAID, FAILED
    val paymentMethod: String = "VNPAY",
    val dispatchedAt: String? = null,
    val codCollectedAmount: Long? = null,
    val codCollectedAt: String? = null,
    val lines: List<OrderLineResponse> = emptyList(),
    val paymentAttempts: List<PaymentAttemptResponse> = emptyList(),
    val installOfferingId: String? = null,
    val installProviderId: String? = null,
    val installAmount: Long = 0L,
    val installConsentAccepted: Boolean = false,
    val installProductReady: Boolean = false,
    val installEntitlementStatus: String? = null,
    val installBookingId: String? = null,
    val installOrderLineId: String? = null
) {
    val formattedTotalAmount: String
        get() = String.format(java.util.Locale.GERMANY, "%,d ₫", totalAmount)

    val formattedInstallAmount: String
        get() = String.format(java.util.Locale.GERMANY, "%,d ₫", installAmount)

    val isCod: Boolean
        get() = paymentMethod.equals("COD", ignoreCase = true)

    val isPendingPayment: Boolean
        get() = !isCod && (status in setOf("AWAITING_PAYMENT", "PENDING_PAYMENT", "PAYMENT_FAILED") ||
            (paymentStatus != "PAID" && status !in setOf("CANCELLED", "EXPIRED", "DELIVERED", "COMPLETED", "REFUNDED")))

    val isCancellableUnpaid: Boolean
        get() = if (isCod) {
            status == "CONFIRMED" && paymentStatus == "UNPAID" && dispatchedAt.isNullOrBlank()
        } else {
            status in setOf("PENDING", "AWAITING_PAYMENT", "PAYMENT_FAILED") && paymentStatus != "PAID"
        }

    val isPaid: Boolean
        get() = paymentStatus == "PAID" ||
            (!isCod && status in setOf("CONFIRMED", "DELIVERED", "PARTIALLY_DELIVERED", "PARTIALLY_RETURNED"))
}

@Serializable
data class CreateOrderReturnRequest(
    val returnType: String, // REFUND, EXCHANGE
    val quantity: Int,
    val reason: String,
    val unitKeys: List<String>? = null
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
    val createdAt: String? = null,
    val unitKeys: List<String> = emptyList()
)
