package com.tanh.homecare_mobile.feature.customer.service_booking

import com.tanh.homecare_mobile.core.format.formatBookingServiceName
import com.tanh.homecare_mobile.feature.customer.commerce.AddressSnapshotDto
import java.util.Locale
import kotlinx.serialization.Serializable

@Serializable
data class ServiceCategoryDto(
    val id: String,
    val code: String,
    val name: String,
    val description: String? = null,
    val thumbnailMediaId: String? = null,
    val thumbnailUrl: String? = null,
    val iconName: String? = null,
    val iconKey: String? = null,
    val displayOrder: Int = 0,
    val active: Boolean = true,
    val requiresQualification: Boolean = false,
    val riskLevel: String = "LOW",
    val minWorkmanshipDays: Int = 0,
    val maxWorkmanshipDays: Int = 90,
    val defaultWorkmanshipDays: Int = 30
)

@Serializable
data class ServiceCategoryFieldOptionDto(
    val value: String,
    val label: String
)

@Serializable
data class ServiceCategoryFieldDto(
    val id: String,
    val categoryId: String? = null,
    val code: String,
    val label: String,
    val helpText: String? = null,
    val fieldType: String,
    val required: Boolean = false,
    val filterable: Boolean = false,
    val active: Boolean = true,
    val displayOrder: Int = 0,
    val unit: String? = null,
    val options: List<ServiceCategoryFieldOptionDto> = emptyList()
)

data class CatalogSearchFilter(
    val q: String? = null,
    val category: String? = null,
    val priceType: String? = null,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val provinceCode: String? = null,
    val wardCode: String? = null,
    val minRating: Double? = null,
    val sort: String = "rating",
    val attributeFilters: Map<String, String> = emptyMap(),
    val page: Int = 1,
    val size: Int = 20
)

data class CatalogPageResult(
    val items: List<ServiceOfferingDto>,
    val totalElements: Long,
    val hasMore: Boolean
)

@Serializable
data class OfferingMediaItemDto(
    val mediaId: String,
    val url: String? = null,
    val displayOrder: Int = 0
)

@Serializable
data class OfferingAttributeDetailDto(
    val code: String,
    val label: String,
    val fieldType: String,
    val displayValue: String,
    val unit: String? = null
)

@Serializable
data class DeviceAttributeRuleDto(
    val specKey: String,
    val linkedFieldCode: String? = null,
    val comparator: String? = null,
    val allowedValues: List<String>? = null
)

@Serializable
data class DeviceCompatibilitySpecDto(
    val supportedDeviceTypes: List<String> = emptyList(),
    val supportedBrands: List<String> = emptyList(),
    val attributeRules: List<DeviceAttributeRuleDto> = emptyList()
)

@Serializable
data class ServiceOfferingDto(
    val id: String,
    val providerId: String,
    val providerName: String? = null,
    val name: String,
    val category: String,
    val description: String? = null,
    val basePrice: Long? = null,
    val estimatedDurationMinutes: Int = 60,
    val active: Boolean = true,
    val priceType: String? = null,
    val inspectionFee: Long? = null,
    val inspectionFeePolicy: String? = null,
    val workmanshipDurationDays: Int = 7,
    val coverageAreas: List<CoverageAreaDto> = emptyList(),
    val publicationStatus: String = "PUBLISHED",
    val shortDescription: String? = null,
    val includedWork: String? = null,
    val excludedWork: String? = null,
    val preparationNotes: String? = null,
    val thumbnailMediaId: String? = null,
    val thumbnailUrl: String? = null,
    val galleryMedia: List<OfferingMediaItemDto> = emptyList(),
    val attributeDetails: List<OfferingAttributeDetailDto> = emptyList(),
    val compatibilityMode: String = "NOT_APPLICABLE",
    val deviceCompatibility: DeviceCompatibilitySpecDto? = null,
    val providerRatingAvg: Double = 0.0,
    val providerReviewCount: Int = 0
) {
    val formattedPrice: String
        get() = when {
            priceType == "QUOTE_REQUIRED" -> "Cần báo giá"
            basePrice != null -> String.format(Locale.GERMANY, "%,d ₫", basePrice)
            else -> "Chưa có giá"
        }

    val categoryVi: String
        get() = formatBookingServiceName(category)
}

@Serializable
data class VerifiedCategoryBadgeDto(
    val code: String,
    val name: String
)

@Serializable
data class CoverageAreaDto(
    val locationCode: String,
    val level: String,
    val active: Boolean = true
)

@Serializable
data class ProviderDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val city: String? = "TP. Hồ Chí Minh",
    val phone: String? = null,
    val ratingAvg: Double = 0.0,
    val reviewCount: Int = 0,
    val status: String = "ACTIVE",
    val logoUrl: String? = null,
    val coverUrl: String? = null,
    val shortIntro: String? = null,
    val detailedDescription: String? = null,
    val publicPhone: String? = null,
    val publicEmail: String? = null,
    val identityVerified: Boolean = false,
    val verifiedCategories: List<VerifiedCategoryBadgeDto> = emptyList(),
    val coverageAreas: List<CoverageAreaDto> = emptyList()
)

@Serializable
data class CreateBookingRequest(
    val serviceId: String,
    val deviceId: String? = null,
    val deviceType: String? = null,
    val preferredStart: String? = null,
    val preferredEnd: String? = null,
    val address: String? = null,
    val notes: String? = null,
    val bookingType: String = "STANDARD", // STANDARD, WARRANTY_CLAIM, EMERGENCY
    val warrantyId: String? = null,
    val preferredProviderId: String? = null,
    val serviceAddressId: String? = null,
    val issueMediaIds: List<String> = emptyList(),
    val orderId: String? = null,
    val orderLineId: String? = null,
    val purpose: String? = null,
    val clientRequestId: String? = null
)

@Serializable
data class AvailabilityPreviewRequest(
    val serviceId: String,
    val serviceAddressId: String? = null,
    val deviceId: String? = null,
    val deviceType: String? = null,
    val preferredStart: String? = null,
    val preferredEnd: String? = null
)

@Serializable
data class AvailabilityPreviewDto(
    val status: String,
    val reasonCodes: List<String> = emptyList(),
    val messages: List<String> = emptyList(),
    val missingSpecKeys: List<String> = emptyList(),
    val estimatedDurationMinutes: Int = 60,
    val priceType: String = "FIXED",
    val basePrice: Long = 0L,
    val inspectionFee: Long = 0L,
    val inspectionFeePolicy: String = "NO_FEE",
    val compatibilityStatus: String = "UNKNOWN",
    val compatibilityMode: String = "NOT_APPLICABLE",
    val feasibleViaReplan: Boolean = false,
    val outcomeStatus: String? = null,
    val bufferPrepMinutes: Int = 10,
    val bufferTravelMinutes: Int = 15,
    val bufferCleanupMinutes: Int = 5
)

@Serializable
data class ServiceOperatingBoundsDto(
    val earliestStart: String? = null,
    val latestEnd: String? = null
)

@Serializable
data class ServiceRequestedWindowDto(
    val startsAt: String? = null,
    val endsAt: String? = null,
    val available: Boolean = false,
    val reason: String? = null
)

@Serializable
data class ServiceSuggestedWindowDto(
    val startsAt: String = "",
    val endsAt: String = ""
)

@Serializable
data class ServiceAvailabilityDto(
    val serviceId: String = "",
    val providerId: String = "",
    val timezone: String = "Asia/Ho_Chi_Minh",
    val date: String = "",
    val coverageMatched: Boolean = true,
    val durationMinutes: Int = 60,
    val operatingBounds: ServiceOperatingBoundsDto? = null,
    val requestedWindow: ServiceRequestedWindowDto? = null,
    val suggestedWindows: List<ServiceSuggestedWindowDto> = emptyList()
)

@Serializable
data class IssueMediaUrlDto(
    val mediaId: String,
    val url: String
)

@Serializable
data class WorkEvidenceDto(
    val id: String,
    val bookingId: String,
    val contentType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val createdAt: String? = null,
    val signedUrl: String? = null
)

@Serializable
data class ApproveExtraCostRequest(
    val approved: Boolean,
    val note: String? = null
)

@Serializable
data class WorkUpdateDto(
    val id: String,
    val bookingId: String,
    val technicianProfileId: String? = null,
    val kind: String, // ARRIVED, DIAGNOSED, IN_PROGRESS, COMPLETED
    val note: String? = null,
    val extraCost: Long? = null,
    val extraCostStatus: String? = null,
    val evidence: List<WorkEvidenceDto> = emptyList(),
    val createdAt: String? = null
) {
    val displayKindVi: String
        get() = when (kind.uppercase()) {
            "ARRIVED" -> "1. Đã đến địa chỉ khách hàng"
            "DIAGNOSED" -> "2. Đã chẩn đoán & Báo giá vật tư"
            "STARTED", "IN_PROGRESS" -> "3. Đang tiến hành sửa chữa / bảo dưỡng"
            "NOTE" -> "Ghi chú kỹ thuật bổ sung"
            "COMPLETED" -> "4. Đã nghiệm thu & Hoàn tất"
            else -> "Cập nhật tiến độ ($kind)"
        }
}

@Serializable
data class BookingHistoryDto(
    val id: String,
    val fromStatus: String? = null,
    val toStatus: String,
    val actorId: String? = null,
    val reason: String? = null,
    val occurredAt: String? = null
)

@Serializable
data class CancelBookingRequest(
    val reason: String? = "Khách hàng chủ động hủy lịch"
)

@Serializable
data class BookingDto(
    val id: String,
    val requesterProfileId: String? = null,
    val requesterName: String? = null,
    val serviceId: String,
    val serviceName: String? = null,
    val providerId: String? = null,
    val bookingType: String = "STANDARD",
    val warrantyId: String? = null,
    val deviceId: String? = null,
    val deviceType: String? = null,
    val assignedTechnicianId: String? = null,
    val assignedTechnicianProfileId: String? = null,
    val assignedTechnicianName: String? = null,
    val preferredStart: String? = null,
    val preferredEnd: String? = null,
    val address: String,
    val addressSnapshot: AddressSnapshotDto? = null,
    val notes: String? = null,
    val issueMediaIds: List<String> = emptyList(),
    val status: String, // REQUESTED, ASSIGNED, IN_PROGRESS, COMPLETED, CANCELLED
    val allocationStatus: String? = null, // ALLOCATION_PENDING, ALLOCATED, ALLOCATION_FAILED
    val assignmentStatus: String? = null, // UNASSIGNED, PLANNED, OFFERED, COMMITTED, REASSIGNING, UNFULFILLABLE
    val assignmentGeneration: Long = 0L,
    val offerExpiresAt: String? = null,
    val assignmentCommittedAt: String? = null,
    val technicianCommitted: Boolean = false,
    val freeRescheduleAvailable: Boolean = false,
    val reassignmentReason: String? = null,
    val quotedPrice: Long = 0L,
    val version: Long? = null,
    val createdAt: String? = null,
    val history: List<BookingHistoryDto> = emptyList(),
    val workUpdates: List<WorkUpdateDto> = emptyList(),
    val rescheduleCount: Int = 0,
    val pendingRescheduleStart: String? = null,
    val pendingRescheduleEnd: String? = null,
    val pendingRescheduleBy: String? = null,
    val pendingRescheduleReason: String? = null,
    val inspectionFeePolicy: String? = null,
    val completionSummary: String? = null,
    val purpose: String? = null
) {
    val displayAddress: String
        get() = addressSnapshot?.formattedAddress?.takeIf { it.isNotBlank() } ?: address

    val isWarrantyClaim: Boolean
        get() = bookingType == "WARRANTY_CLAIM"

    val hasPendingExtraCostApproval: Boolean
        get() = workUpdates.any { it.extraCostStatus == "PENDING_APPROVAL" }

    val isTechnicianConfirmed: Boolean
        get() = technicianCommitted ||
            assignmentStatus.equals("COMMITTED", ignoreCase = true) ||
            status in setOf(
                "IN_PROGRESS",
                "WAITING_FOR_PARTS",
                "COMPLETED_PENDING_ACCEPTANCE",
                "ACCEPTED",
                "COMPLETED",
                "REVISION_REQUESTED",
                "CUSTOMER_NO_SHOW",
                "CLOSED_UNRESOLVED"
            )

    val formattedPrice: String
        get() = if (isWarrantyClaim) "0 ₫ (Bảo hành chính hãng)"
        else String.format(Locale.GERMANY, "%,d ₫", quotedPrice)

    val statusVi: String
        get() = when {
            assignmentStatus.equals("UNFULFILLABLE", ignoreCase = true) || freeRescheduleAvailable ->
                "Chưa có KTV thay thế — mời đổi lịch miễn phí"
            status == "ASSIGNED" && assignmentStatus.equals("REASSIGNING", ignoreCase = true) ->
                "Đang điều phối kỹ thuật viên thay thế"
            status == "ASSIGNED" && (assignmentStatus.equals("OFFERED", ignoreCase = true) ||
                assignmentStatus.equals("PLANNED", ignoreCase = true)) && !technicianCommitted ->
                "Đang chờ kỹ thuật viên xác nhận"
            status == "REQUESTED" || status == "PENDING" -> "Đang tìm thợ kỹ thuật..."
            status == "CONFIRMED" -> "Đã xác nhận đặt lịch"
            status == "ASSIGNED" -> "Đã có kỹ thuật viên xác nhận"
            status == "IN_PROGRESS" -> "Đang thực hiện công việc"
            status == "COMPLETED" -> "Đã hoàn thành"
            status == "CANCELLED" -> "Đã hủy"
            else -> status
        }
}

@Serializable
data class FreeRescheduleRequest(
    val preferredStart: String,
    val preferredEnd: String,
    val reason: String? = null
)

@Serializable
data class QuotationItemDto(
    val id: String? = null,
    val rowIndex: Int = 1,
    val type: String,
    val description: String,
    val quantity: Int,
    val unitPrice: Long,
    val lineTotal: Long
)

@Serializable
data class QuotationDto(
    val id: String,
    val serviceRequestId: String? = null,
    val bookingId: String? = null,
    val quoteKind: String = "INITIAL",
    val providerId: String,
    val version: Int,
    val currency: String = "VND",
    val items: List<QuotationItemDto> = emptyList(),
    val itemsTotal: Long = 0L,
    val inspectionFeePaid: Long = 0L,
    val inspectionFeeCredit: Long = 0L,
    val totalDueAfterCredit: Long = 0L,
    val policyVersion: String = "v1",
    val supersedeReason: String? = null,
    val notes: String? = null,
    val revisionReason: String? = null,
    val rejectionReason: String? = null,
    val validUntil: String? = null,
    val status: String = "SENT",
    val repairBookingId: String? = null
)

@Serializable
data class AcceptQuotationRequest(
    val version: Int,
    val repairStart: String? = null,
    val repairEnd: String? = null
)

@Serializable
data class RejectQuotationRequest(
    val reason: String
)

@Serializable
data class CancelServiceRequestRequest(
    val reason: String? = null
)

@Serializable
data class CreateServiceRequestInput(
    val requestType: String = "PAID_REPAIR",
    val serviceCategory: String,
    val serviceOfferingId: String? = null,
    val priceType: String = "QUOTE_REQUIRED",
    val requiresOnsiteSurvey: Boolean = false,
    val inspectionFee: Long = 0L,
    val inspectionFeePolicy: String? = "CREDIT_FULL",
    val deviceId: String? = null,
    val warrantyId: String? = null,
    val preferredProviderId: String? = null,
    val preferredStart: String? = null,
    val address: String? = null,
    val serviceAddressId: String? = null,
    val issueDescription: String? = null,
    val preferredEnd: String? = null,
    val issueMediaIds: List<String> = emptyList()
)

@Serializable
data class RescheduleBookingRequest(
    val preferredStart: String,
    val preferredEnd: String,
    val reason: String? = null
)

@Serializable
data class ConfirmRescheduleRequest(
    val approved: Boolean,
    val reason: String? = null
)

@Serializable
data class ReportNoShowRequest(
    val resolutionAction: String = "REOPEN_FALLBACK",
    val reason: String? = null
)

@Serializable
data class AcceptBookingRequest(
    val note: String? = null
)

@Serializable
data class RequestRevisionRequest(
    val reason: String
)

@Serializable
data class OpenDisputeRequest(
    val category: String,
    val description: String,
    val evidenceIds: List<String> = emptyList()
)

@Serializable
data class DisputeDto(
    val id: String,
    val bookingId: String,
    val openedStage: String = "PRE_ACCEPTANCE",
    val category: String,
    val description: String,
    val status: String,
    val providerResponse: String? = null,
    val providerNoResponse: Boolean = false,
    val slaDueAt: String? = null,
    val resolutionProposal: String? = null,
    val resolutionNote: String? = null,
    val createdAt: String? = null
)

@Serializable
data class SelectFallbackProviderRequest(
    val providerId: String,
    val serviceOfferingId: String? = null,
    val priceType: String? = null,
    val requiresOnsiteSurvey: Boolean? = null,
    val inspectionFee: Long? = null
)

@Serializable
data class AcceptedPricingDto(
    val itemsTotal: Long,
    val inspectionFeePaid: Long,
    val inspectionFeeCredit: Long,
    val totalDueAfterCredit: Long
)

@Serializable
data class JourneyPaymentsDto(
    val expected: Long,
    val collected: Long,
    val refunded: Long,
    val outstanding: Long
)

@Serializable
data class ServiceRequestDto(
    val id: String,
    val requestType: String,
    val serviceCategory: String,
    val priceType: String = "FIXED",
    val requiresOnsiteSurvey: Boolean = false,
    val inspectionFee: Long = 0L,
    val inspectionFeePolicy: String? = null,
    val inspectionFeeWarningFlag: Boolean = false,
    val fallbackCount: Int = 0,
    val deviceId: String? = null,
    val warrantyId: String? = null,
    val assignedProviderId: String? = null,
    val fallbackReason: String? = null,
    val diagnosticBookingId: String? = null,
    val repairBookingId: String? = null,
    val acceptedQuotationId: String? = null,
    val acceptedPricing: AcceptedPricingDto? = null,
    val payments: JourneyPaymentsDto? = null,
    val agreedFixedPrice: Long? = null,
    val preferredStart: String? = null,
    val preferredEnd: String? = null,
    val status: String
)

@Serializable
data class WarrantyCommitmentSnapshotDto(
    val id: String,
    val bookingId: String,
    val quotationId: String? = null,
    val quotationVersion: Int = 1,
    val serviceCategory: String? = null,
    val workmanshipDurationDays: Int = 0,
    val committedPartsJson: String? = null,
    val policySummary: String? = null,
    val committedAt: String? = null,
    val committedByProfileId: String? = null
)

@Serializable
data class WarrantyActivationSnapshotDto(
    val id: String,
    val bookingId: String,
    val commitmentSnapshotId: String? = null,
    val workmanshipDurationDays: Int = 0,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val actualPartsJson: String? = null,
    val excludedScopeJson: String? = null,
    val materialDiscrepancy: Boolean = false,
    val discrepancySummary: String? = null,
    val createdAt: String? = null
)

@Serializable
data class BookingWarrantySnapshotsDto(
    val bookingId: String? = null,
    val commitmentSnapshots: List<WarrantyCommitmentSnapshotDto> = emptyList(),
    val activationSnapshot: WarrantyActivationSnapshotDto? = null
)

@Serializable
data class SubmitWarrantyClaimRequest(
    val bookingId: String? = null,
    val deviceId: String? = null,
    val householdWarrantyId: String? = null,
    val providerId: String? = null,
    val warrantyCategory: String,
    val warrantyIssuer: String = "PROVIDER",
    val referenceSerial: String? = null,
    val issueDescription: String,
    val warrantyEvidenceRefs: List<String> = emptyList()
)

@Serializable
data class WarrantyClaimDto(
    val id: String,
    val bookingId: String? = null,
    val warrantyCategory: String,
    val warrantyIssuer: String,
    val warrantyVerificationStatus: String = "UNVERIFIED",
    val claimStatus: String = "SUBMITTED",
    val issueDescription: String,
    val reworkBookingId: String? = null,
    val providerResponseDeadlineAt: String? = null,
    val createdAt: String? = null
)

@Serializable
data class BookingPartsUsageDto(
    val id: String,
    val bookingId: String,
    val partName: String,
    val partCode: String? = null,
    val quantity: Int = 0,
    val partSource: String? = null,
    val unitPrice: Long = 0L,
    val partsWarrantyStatus: String? = null,
    val warrantyIssuer: String? = null,
    val createdAt: String? = null
)


@Serializable
data class BookingPaymentSummaryDto(
    val bookingId: String,
    val expected: Long,
    val collected: Long,
    val refunded: Long,
    val outstanding: Long,
    val entries: List<BookingPaymentDto> = emptyList()
)

@Serializable
data class BookingPaymentDto(
    val id: String,
    val amount: Long,
    val method: String,
    val reference: String? = null,
    val refundOf: String? = null,
    val confirmedAt: String
)
