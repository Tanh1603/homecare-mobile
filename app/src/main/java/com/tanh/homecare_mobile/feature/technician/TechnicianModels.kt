package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import kotlinx.serialization.Serializable

@Serializable
data class TechWorkUpdateRequest(
    val kind: String, // ARRIVED, DIAGNOSED, STARTED, IN_PROGRESS, NOTE, COMPLETED
    val note: String? = null,
    val extraCost: Long? = null,
    val evidenceIds: List<String> = emptyList(),
    val partSource: String? = null,
    val partOrderLineId: String? = null
)

@Serializable
data class SparePartQuoteItem(
    val id: String,
    val name: String,
    val unitPrice: Long,
    val quantity: Int = 1
) {
    val totalPrice: Long get() = unitPrice * quantity
    val formattedPrice: String get() = String.format(java.util.Locale.GERMANY, "+%,d ₫", totalPrice)
}

@Serializable
data class UpdateOnlineStatusRequest(
    val online: Boolean
)

@Serializable
data class CreateScheduleChangeRequestDto(
    val requestType: String, // LEAVE, SHIFT_CHANGE, EXTRA_HOURS
    val fromDate: String,
    val toDate: String? = null,
    val requestedStartTime: String? = null,
    val requestedEndTime: String? = null,
    val reason: String? = null
)

@Serializable
data class ScheduleChangeRequestDto(
    val id: String,
    val technicianId: String,
    val technicianName: String = "",
    val organizationId: String,
    val requestType: String,
    val fromDate: String,
    val toDate: String,
    val requestedStartTime: String? = null,
    val requestedEndTime: String? = null,
    val reason: String? = null,
    val status: String,
    val reviewedBy: String? = null,
    val reviewNote: String? = null,
    val reviewedAt: String? = null,
    val version: Long? = null,
    val createdAt: String = ""
)

@Serializable
data class CalendarSlotDto(
    val windowId: String? = null,
    val startsAt: String,
    val endsAt: String,
    val localStartTime: String,
    val localEndTime: String,
    val status: String = "AVAILABLE",
    val source: String = "RECURRING",
    val allocatedBookingId: String? = null,
    val version: Long? = null,
    val projected: Boolean = false
)

@Serializable
data class CalendarDayDto(
    val date: String,
    val dayOfWeek: String,
    val dayStatus: String,
    val projected: Boolean = false,
    val bookingCount: Int = 0,
    val exceptionType: String? = null,
    val exceptionReason: String? = null,
    val slots: List<CalendarSlotDto> = emptyList()
)

@Serializable
data class TechnicianCalendarDto(
    val technicianId: String,
    val profileId: String? = null,
    val fullName: String = "",
    val status: String = "ACTIVE",
    val isOnline: Boolean = true,
    val specialties: List<String> = emptyList(),
    val timezone: String = "Asia/Ho_Chi_Minh",
    val days: List<CalendarDayDto> = emptyList()
)

@Serializable
data class TechnicianProfileDto(
    val id: String,
    val profileId: String? = null,
    val providerId: String? = null,
    val providerName: String = "",
    val fullName: String,
    val phone: String? = null,
    val specialties: List<String> = emptyList(),
    val experienceYears: Int = 0,
    val ratingAvg: Double = 0.0,
    val activeAllocations: Int = 0,
    val status: String = "ACTIVE",
    val isOnline: Boolean = true
)

@Serializable
data class TechSubmitCompletionRequest(
    val workSummary: String,
    val evidenceIds: List<String> = emptyList()
)

@Serializable
data class CreatePartsRequestInput(
    val partName: String,
    val partCode: String? = null,
    val quantity: Int = 1,
    val partSource: String,
    val supplierName: String? = null,
    val costPrice: Long? = null,
    val unitPrice: Long? = null,
    val compatibilityNote: String? = null,
    val evidenceRef: String? = null
)

@Serializable
data class PartsRequestDto(
    val id: String,
    val bookingId: String,
    val partName: String,
    val quantity: Int = 1,
    val partSource: String,
    val status: String,
    val unitPrice: Long? = null,
    val refusalReason: String? = null,
    val evidenceRef: String? = null,
    val version: Long = 0L
)

@Serializable
data class RefuseCustomerPartRequest(
    val refusalReason: String,
    val evidenceRef: String? = null
)

@Serializable
data class RecordPartsUsageRequest(
    val partsRequestId: String? = null,
    val orderLineId: String? = null,
    val partName: String,
    val partCode: String? = null,
    val quantity: Int = 1,
    val partSource: String,
    val unitPrice: Long? = null,
    val partsWarrantyStatus: String? = null,
    val warrantyIssuer: String? = null,
    val warrantyDurationDays: Int? = 0,
    val warrantyTerms: String? = null,
    val evidenceRef: String? = null,
    val purchaseProofRef: String? = null
)

@Serializable
data class PartsUsageDto(
    val id: String,
    val bookingId: String,
    val partsRequestId: String? = null,
    val orderLineId: String? = null,
    val partName: String,
    val partCode: String? = null,
    val quantity: Int = 1,
    val partSource: String,
    val unitPrice: Long? = null,
    val partsWarrantyStatus: String = "UNVERIFIED",
    val warrantyIssuer: String? = null,
    val warrantyDurationDays: Int? = 0,
    val createdAt: String? = null
)

@Serializable
data class TechWaitingForPartsRequest(
    val reason: String
)

@Serializable
data class TechResumeFromPartsRequest(
    val note: String? = null
)

@Serializable
data class TechCustomerNoShowRequest(
    val evidenceId: String,
    val callLogNote: String
)

@Serializable
data class TechOfferDecisionRequest(
    val generation: Long? = null,
    val reason: String? = null
)

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object TechnicianWorkflowValidator {

    fun hasPendingOffer(job: BookingDto): Boolean =
        job.status == "ASSIGNED" &&
            (job.assignmentStatus.equals("OFFERED", ignoreCase = true) ||
                job.assignmentStatus.equals("PLANNED", ignoreCase = true))

    fun canWorkOnAssignment(job: BookingDto): Boolean =
        job.assignmentStatus == null || job.assignmentStatus.equals("COMMITTED", ignoreCase = true)

    fun hasSurveyResult(job: BookingDto): Boolean =
        job.workUpdates.any { it.kind == "DIAGNOSED" && !it.note.isNullOrBlank() }

    fun nextSurveyAction(job: BookingDto): String? {
        if (job.purpose != "DIAGNOSTIC" || !canWorkOnAssignment(job) || hasSurveyResult(job)) return null
        return when (job.status) {
            "ASSIGNED", "IN_PROGRESS" -> if (job.workUpdates.any { it.kind == "ARRIVED" }) "DIAGNOSED" else "ARRIVED"
            else -> null
        }
    }

    fun isWaitingForOrganizationQuote(job: BookingDto): Boolean =
        job.purpose == "DIAGNOSTIC" &&
            hasSurveyResult(job) &&
            job.status in setOf("IN_PROGRESS", "WAITING_FOR_PARTS")

    fun canCustomerCancel(booking: BookingDto): Boolean {
        val hasArrived = booking.workUpdates.any { it.kind.equals("ARRIVED", ignoreCase = true) }
        return booking.status in setOf("REQUESTED", "ASSIGNED") && !hasArrived
    }

    fun canCustomerReschedule(booking: BookingDto): Boolean {
        val hasArrived = booking.workUpdates.any { it.kind.equals("ARRIVED", ignoreCase = true) }
        return booking.status in setOf("REQUESTED", "ASSIGNED", "WAITING_FOR_PARTS") &&
            (booking.status != "ASSIGNED" || !hasArrived) &&
            booking.rescheduleCount < 2
    }

    val FIELD_STEPS = listOf("ARRIVED", "DIAGNOSED", "IN_PROGRESS", "COMPLETED")

    fun canStartWork(status: String): Boolean {
        return status.equals("ASSIGNED", ignoreCase = true) || status.equals("REQUESTED", ignoreCase = true)
    }

    fun canAddNote(status: String): Boolean {
        return status.equals("ASSIGNED", ignoreCase = true) ||
            status.equals("IN_PROGRESS", ignoreCase = true) ||
            status.equals("WAITING_FOR_PARTS", ignoreCase = true) ||
            status.equals("REVISION_REQUESTED", ignoreCase = true)
    }

    /**
     * Resolves the current completed step index (0..4) based on booking status and workUpdates.
     * 0 = Not arrived yet (ASSIGNED)
     * 1 = ARRIVED completed -> next is DIAGNOSED
     * 2 = DIAGNOSED completed -> next is IN_PROGRESS
     * 3 = IN_PROGRESS started -> next is COMPLETED
     * 4 = COMPLETED
     */
    fun resolveCompletedStepCount(job: BookingDto): Int {
        if (job.status.equals("COMPLETED", ignoreCase = true) ||
            job.status.equals("COMPLETED_PENDING_ACCEPTANCE", ignoreCase = true) ||
            job.status.equals("ACCEPTED", ignoreCase = true)
        ) return 4
        val kinds = job.workUpdates.map { it.kind.uppercase() }.toSet()
        return when {
            kinds.contains("IN_PROGRESS") || kinds.contains("STARTED") -> 3
            kinds.contains("DIAGNOSED") -> 2
            kinds.contains("ARRIVED") -> 1
            job.status.equals("IN_PROGRESS", ignoreCase = true) -> 3
            else -> 0
        }
    }

    fun resolveNextActionKind(job: BookingDto): String {
        return when (resolveCompletedStepCount(job)) {
            0 -> "ARRIVED"
            1 -> "DIAGNOSED"
            2 -> "IN_PROGRESS"
            3 -> "COMPLETED"
            else -> "COMPLETED"
        }
    }

    fun validateCompleteWork(job: BookingDto, note: String?): ValidationResult {
        if (job.purpose.equals("DIAGNOSTIC", ignoreCase = true)) {
            return ValidationResult(false, "Lịch khảo sát không dùng bước nghiệm thu sửa chữa.")
        }
        return validateCompleteWork(job.status, note)
    }

    fun validateCompleteWork(status: String, note: String?): ValidationResult {
        if (!status.equals("IN_PROGRESS", ignoreCase = true)) {
            return ValidationResult(false, "Không thể hoàn thành đơn hàng từ trạng thái: $status")
        }
        if (note.isNullOrBlank()) {
            return ValidationResult(false, "Vui lòng nhập nội dung biên bản nghiệm thu trước khi hoàn tất.")
        }
        return ValidationResult(true)
    }
}

@Serializable
data class TechCredentialDocumentDto(
    val id: String = "",
    val mediaId: String? = null,
    val objectKey: String? = null,
    val bucket: String? = null,
    val fileName: String? = null,
    val contentType: String? = null,
    val fileSize: Long? = null
)

@Serializable
data class TechCredentialDto(
    val id: String,
    val ownerType: String = "TECHNICIAN",
    val ownerId: String = "",
    val credentialTypeId: String,
    val credentialTypeCode: String = "",
    val credentialTypeName: String = "",
    val certificateNumber: String? = null,
    val issuedBy: String? = null,
    val issuedAt: String? = null,
    val expiresAt: String? = null,
    val status: String = "PENDING",
    val effectiveStatus: String = "PENDING",
    val rejectionReason: String? = null,
    val verifiedBy: String? = null,
    val verifiedAt: String? = null,
    val requiredByCategoryCodes: List<String> = emptyList(),
    val documents: List<TechCredentialDocumentDto> = emptyList(),
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val deletable: Boolean = false
)

@Serializable
data class TechRequirementEligibilityDto(
    val requirementId: String = "",
    val credentialTypeId: String,
    val credentialTypeCode: String = "",
    val credentialTypeName: String = "",
    val targetScope: String = "TECHNICIAN",
    val required: Boolean = true,
    val requiresExpiry: Boolean = false,
    val effectiveStatus: String = "NOT_SUBMITTED",
    val satisfied: Boolean = false,
    val statusReason: String? = null,
    val credentialId: String? = null,
    val credentialStatus: String? = null,
    val expiresAt: String? = null,
    val rejectionReason: String? = null,
    val documents: List<TechCredentialDocumentDto> = emptyList()
)

@Serializable
data class TechCategoryEligibilityDto(
    val categoryId: String,
    val categoryCode: String,
    val categoryName: String = "",
    val riskLevel: String = "LOW",
    val active: Boolean = true,
    val requiresQualification: Boolean = false,
    val eligible: Boolean = true,
    val blockingReason: String? = null,
    val policyVersion: Int = 1,
    val requirements: List<TechRequirementEligibilityDto> = emptyList()
)

@Serializable
data class TechCredentialDocumentInput(
    val mediaId: String? = null,
    val objectKey: String? = null,
    val bucket: String? = null,
    val fileName: String? = null,
    val contentType: String? = null,
    val fileSize: Long? = null
)

@Serializable
data class UpsertTechCredentialRequest(
    val expiresAt: String? = null,
    val certificateNumber: String? = null,
    val issuedBy: String? = null,
    val documents: List<TechCredentialDocumentInput>
)

@Serializable
data class EvidenceReadUrlDto(
    val signedUrl: String = ""
)
