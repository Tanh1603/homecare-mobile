package com.tanh.homecare_mobile.core.tracking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

enum class TrackingStepState { DONE, CURRENT, UPCOMING, TERMINATED }

data class TrackingStep(
    val id: String,
    val label: String,
    val state: TrackingStepState
)

data class ServiceTrackingSummary(
    val steps: List<TrackingStep>,
    val currentStageLabel: String,
    val responsiblePartyLabel: String,
    val stageExplanation: String,
    val isQuoteRequired: Boolean
)

private val TERMINAL_FAILURE_STATUSES = setOf(
    "CANCELLED", "REJECTED", "EXPIRED", "QUOTATION_REJECTED",
    "CUSTOMER_NO_SHOW", "CLOSED_UNRESOLVED"
)

fun resolveServiceTrackingSummary(
    priceType: String?,
    requiresOnsiteSurvey: Boolean,
    requestStatus: String?,
    diagnosticStatus: String?,
    bookingStatus: String?,
    hasDiagnosticBooking: Boolean,
    pendingRescheduleBy: String? = null
): ServiceTrackingSummary {
    val isQuote = priceType.equals("QUOTE_REQUIRED", ignoreCase = true)
    val effectiveBookingStatus = bookingStatus ?: diagnosticStatus
    val terminated = (requestStatus in TERMINAL_FAILURE_STATUSES) ||
        (effectiveBookingStatus in TERMINAL_FAILURE_STATUSES)

    val rawSteps = if (isQuote) {
        buildList {
            add("receive" to "Tiếp nhận")
            if (requiresOnsiteSurvey || hasDiagnosticBooking) {
                add("survey" to "Khảo sát")
            }
            add("quote" to "Báo giá")
            add("dispatch" to "Điều phối")
            add("execute" to "Thực hiện")
            add("accept" to "Nghiệm thu")
        }
    } else {
        buildList {
            if (requestStatus != null) add("receive" to "Tiếp nhận")
            add("dispatch" to "Điều phối")
            add("execute" to "Thực hiện")
            add("accept" to "Nghiệm thu")
        }
    }

    val activeId = when {
        requestStatus == "AWAITING_PROVIDER" -> "receive"
        requestStatus == "DIAGNOSTIC_BOOKED" -> "survey"
        requestStatus in setOf("AWAITING_QUOTATION", "QUOTATION_SENT", "QUOTATION_REJECTED") -> "quote"
        effectiveBookingStatus == null || effectiveBookingStatus == "REQUESTED" -> "dispatch"
        effectiveBookingStatus in setOf("ASSIGNED", "IN_PROGRESS", "WAITING_FOR_PARTS", "REVISION_REQUESTED") -> "execute"
        else -> "accept"
    }

    val allDone = effectiveBookingStatus in setOf("ACCEPTED", "COMPLETED")
    val activeIdx = rawSteps.indexOfFirst { it.first == activeId }.coerceAtLeast(0)
    val steps = rawSteps.mapIndexed { idx, (id, label) ->
        val state = when {
            allDone -> TrackingStepState.DONE
            terminated && idx == activeIdx -> TrackingStepState.TERMINATED
            idx < activeIdx -> TrackingStepState.DONE
            idx == activeIdx -> TrackingStepState.CURRENT
            else -> TrackingStepState.UPCOMING
        }
        TrackingStep(id = id, label = label, state = state)
    }

    val responsibleParty = when {
        pendingRescheduleBy == "PROVIDER" -> "Chờ bạn xác nhận đổi lịch"
        pendingRescheduleBy == "CUSTOMER" -> "Chờ đơn vị xác nhận đổi lịch"
        requestStatus == "AWAITING_PROVIDER" -> "Chờ đơn vị tiếp nhận"
        requestStatus == "AWAITING_QUOTATION" -> "Chờ đơn vị gửi báo giá"
        requestStatus == "QUOTATION_SENT" -> "Chờ bạn duyệt báo giá"
        requestStatus == "AWAITING_ALTERNATIVE" -> "Chờ bạn chọn đơn vị khác"
        effectiveBookingStatus == "REQUESTED" -> "Chờ đơn vị điều phối KTV"
        effectiveBookingStatus == "ASSIGNED" -> "KTV sắp đến theo lịch hẹn"
        effectiveBookingStatus in setOf("IN_PROGRESS", "REVISION_REQUESTED") -> "KTV đang thực hiện"
        effectiveBookingStatus == "WAITING_FOR_PARTS" -> "Đang chờ linh kiện / duyệt phát sinh"
        effectiveBookingStatus == "COMPLETED_PENDING_ACCEPTANCE" -> "Chờ bạn nghiệm thu"
        effectiveBookingStatus == "DISPUTED" -> "Đang xử lý tranh chấp"
        allDone -> "Đã hoàn tất"
        terminated -> "Đã đóng"
        else -> "Đang xử lý"
    }

    val stageLabel = steps.firstOrNull { it.state == TrackingStepState.CURRENT }?.label
        ?: steps.firstOrNull { it.state == TrackingStepState.TERMINATED }?.label
        ?: "Hoàn tất"

    val explanation = when {
        pendingRescheduleBy == "PROVIDER" ->
            "Đơn vị đề xuất đổi khung giờ hẹn mới. Bạn cần đồng ý hoặc từ chối để chốt lịch."
        pendingRescheduleBy == "CUSTOMER" ->
            "Bạn đã gửi yêu cầu đổi giờ hẹn và đang chờ đơn vị phản hồi."
        requestStatus == "AWAITING_PROVIDER" && isQuote ->
            "Đơn vị dịch vụ đang xem xét yêu cầu để tiếp nhận và lên lịch khảo sát hoặc báo giá."
        requestStatus == "AWAITING_PROVIDER" ->
            "Đơn vị dịch vụ đang xem xét tiếp nhận yêu cầu theo mức giá cố định đã niêm yết."
        requestStatus == "DIAGNOSTIC_BOOKED" ->
            "Đã có lịch khảo sát tại nhà. Sau khi kỹ thuật viên kiểm tra, đơn vị sẽ gửi báo giá chi tiết."
        requestStatus == "AWAITING_QUOTATION" ->
            "Đã hoàn tất khảo sát. Đơn vị đang tổng hợp hạng mục và gửi báo giá cho bạn."
        requestStatus == "QUOTATION_SENT" ->
            "Đơn vị đã gửi báo giá. Hãy xem chi tiết chi phí để chấp nhận chốt lịch hoặc từ chối."
        requestStatus == "QUOTATION_REJECTED" ->
            "Bạn đã từ chối báo giá này. Bạn có thể chọn đơn vị khác hoặc tạo yêu cầu mới."
        requestStatus == "AWAITING_ALTERNATIVE" ->
            "Đơn vị hiện tại không thể tiếp nhận. Hãy chọn đơn vị khác phù hợp."
        effectiveBookingStatus == "REQUESTED" ->
            "Lịch hẹn đã được tạo theo mức giá đã thống nhất và đang chờ đơn vị phân công kỹ thuật viên."
        effectiveBookingStatus == "ASSIGNED" ->
            "Đã có kỹ thuật viên phụ trách và sẽ đến đúng khung giờ hẹn."
        effectiveBookingStatus in setOf("IN_PROGRESS", "REVISION_REQUESTED") ->
            "Kỹ thuật viên đang thực hiện công việc tại nhà và cập nhật tiến độ."
        effectiveBookingStatus == "WAITING_FOR_PARTS" ->
            "Công việc đang tạm dừng để chờ linh kiện hoặc bạn duyệt báo giá phát sinh."
        effectiveBookingStatus == "COMPLETED_PENDING_ACCEPTANCE" ->
            "Kỹ thuật viên đã hoàn tất. Vui lòng kiểm tra kết quả và bấm nghiệm thu."
        effectiveBookingStatus == "DISPUTED" ->
            "Hồ sơ đang được xem xét xử lý tranh chấp theo phản hồi của bạn."
        allDone ->
            "Dịch vụ đã hoàn tất và được nghiệm thu."
        terminated ->
            "Hồ sơ đã kết thúc hoặc bị hủy."
        else ->
            "Theo dõi tiến trình xử lý hồ sơ dịch vụ."
    }

    return ServiceTrackingSummary(
        steps = steps,
        currentStageLabel = stageLabel,
        responsiblePartyLabel = responsibleParty,
        stageExplanation = explanation,
        isQuoteRequired = isQuote
    )
}

@Composable
fun HcTrackingProgressBar(
    summary: ServiceTrackingSummary,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            summary.steps.forEachIndexed { idx, step ->
                val barColor = when (step.state) {
                    TrackingStepState.DONE -> MaterialTheme.hcSemanticColors.success
                    TrackingStepState.CURRENT -> MaterialTheme.colorScheme.secondary
                    TrackingStepState.TERMINATED -> MaterialTheme.colorScheme.error
                    TrackingStepState.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
                if (idx < summary.steps.lastIndex) {
                    Spacer(Modifier.width(2.dp))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = summary.responsiblePartyLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (summary.isQuoteRequired) "Báo giá" else "Giá cố định",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun HcTrackingTimelineCard(
    summary: ServiceTrackingSummary,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(HcRadius.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tiến trình xử lý",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = summary.responsiblePartyLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "${if (summary.isQuoteRequired) "Quy trình báo giá" else "Quy trình giá cố định"} · ${summary.stageExplanation}",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                summary.steps.forEach { step ->
                    val dotColor = when (step.state) {
                        TrackingStepState.DONE -> MaterialTheme.hcSemanticColors.success
                        TrackingStepState.CURRENT -> MaterialTheme.colorScheme.secondary
                        TrackingStepState.TERMINATED -> MaterialTheme.colorScheme.error
                        TrackingStepState.UPCOMING -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                            contentAlignment = Alignment.Center
                        ) {
                            when (step.state) {
                                TrackingStepState.DONE -> Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                TrackingStepState.TERMINATED -> Icon(
                                    Icons.Default.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.size(14.dp)
                                )
                                TrackingStepState.CURRENT -> Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary)
                                )
                                TrackingStepState.UPCOMING -> Unit
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = step.label,
                            fontSize = 13.sp,
                            fontWeight = if (step.state == TrackingStepState.CURRENT) FontWeight.Bold else FontWeight.Normal,
                            color = if (step.state == TrackingStepState.UPCOMING) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}
