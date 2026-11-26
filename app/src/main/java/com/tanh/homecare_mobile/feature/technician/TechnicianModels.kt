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
data class CreateScheduleWindowRequest(
    val startsAt: String,
    val endsAt: String
)

@Serializable
data class ScheduleWindowDto(
    val id: String? = null,
    val technicianId: String? = null,
    val startsAt: String, // ISO timestamp or "HH:mm"
    val endsAt: String,   // ISO timestamp or "HH:mm"
    val status: String = "AVAILABLE", // AVAILABLE, ALLOCATED, OFF
    val allocatedBookingId: String? = null,
    val note: String? = null,
    val version: Long = 1L
)

@Serializable
data class TechnicianProfileDto(
    val id: String,
    val profileId: String? = null,
    val providerId: String? = null,
    val providerName: String = "Trung tâm Điện lạnh & Gia dụng Sài Gòn",
    val fullName: String,
    val phone: String? = "0908 821 904",
    val specialties: List<String> = emptyList(),
    val experienceYears: Int = 5,
    val ratingAvg: Double = 4.9,
    val activeAllocations: Int = 2,
    val status: String = "ACTIVE"
)

@Serializable
data class TechSubmitCompletionRequest(
    val workSummary: String,
    val evidenceIds: List<String> = emptyList()
)

@Serializable
data class TechWaitingForPartsRequest(
    val reason: String
)

@Serializable
data class TechCustomerNoShowRequest(
    val evidenceId: String,
    val callLogNote: String
)

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object TechnicianWorkflowValidator {

    val FIELD_STEPS = listOf("ARRIVED", "DIAGNOSED", "IN_PROGRESS", "COMPLETED")

    fun canStartWork(status: String): Boolean {
        return status.equals("ASSIGNED", ignoreCase = true) || status.equals("REQUESTED", ignoreCase = true)
    }

    fun canAddNote(status: String): Boolean {
        return status.equals("ASSIGNED", ignoreCase = true) || status.equals("IN_PROGRESS", ignoreCase = true)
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

    fun validateCompleteWork(status: String, note: String?): ValidationResult {
        if (!status.equals("IN_PROGRESS", ignoreCase = true) && !status.equals("ASSIGNED", ignoreCase = true)) {
            return ValidationResult(false, "Không thể hoàn thành đơn hàng từ trạng thái: $status")
        }
        if (note.isNullOrBlank()) {
            return ValidationResult(false, "Vui lòng nhập nội dung biên bản nghiệm thu trước khi hoàn tất.")
        }
        return ValidationResult(true)
    }

    fun hasScheduleOverlap(windows: List<ScheduleWindowDto>): Boolean {
        if (windows.size < 2) return false
        val sorted = windows.sortedBy { it.startsAt }
        for (i in 0 until sorted.size - 1) {
            val currentEnd = sorted[i].endsAt
            val nextStart = sorted[i + 1].startsAt
            if (currentEnd > nextStart) {
                return true
            }
        }
        return false
    }
}
