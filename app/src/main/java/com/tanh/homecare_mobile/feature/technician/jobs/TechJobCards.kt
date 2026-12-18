package com.tanh.homecare_mobile.feature.technician.jobs

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator
import com.tanh.homecare_mobile.ui.components.HcAdaptiveButtonRow
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcSingleLineText
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusInfoDark
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccessDark
import com.tanh.homecare_mobile.ui.theme.HcStatusWarningDark
import com.tanh.homecare_mobile.ui.theme.HcTypography
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

internal fun openMapsForBooking(context: Context, job: BookingDto) {
    val targetAddress = job.displayAddress.ifBlank { job.address }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, "geo:0,0?q=${Uri.encode(targetAddress)}".toUri()))
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    "https://www.google.com/maps/search/?api=1&query=${Uri.encode(targetAddress)}".toUri()
                )
            )
        }
    }
}

internal fun dialCustomerForBooking(context: Context, job: BookingDto) {
    val phone = job.addressSnapshot?.phoneNumber?.trim().orEmpty()
    if (phone.isNotBlank()) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
        }
    }
}

@Composable
internal fun ShiftCommandHeroCard(
    technicianTitle: String,
    isOnline: Boolean,
    inProgressCount: Int,
    assignedCount: Int,
    completedCount: Int,
    onRefresh: () -> Unit
) {
    val semantic = MaterialTheme.hcSemanticColors
    val shiftStatusTint = if (isOnline) semantic.heroSuccess else semantic.heroWarning

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.lg),
        border = BorderStroke(1.dp, semantic.onHeroContainer.copy(alpha = 0.14f)),
        colors = CardDefaults.cardColors(containerColor = semantic.heroContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.card)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.base)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = shiftStatusTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(HcSpacing.xs))
                        Text(
                            text = stringResource(
                                if (isOnline) R.string.tech_hero_status_online else R.string.tech_hero_status_offline
                            ),
                            color = shiftStatusTint,
                            style = HcTypography.badgeLabel
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = technicianTitle,
                        color = semantic.onHeroContainer,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.tech_action_refresh),
                        tint = semantic.onHeroContainer.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMetricBox(
                    label = stringResource(R.string.tech_metric_in_progress),
                    count = inProgressCount,
                    accentColor = HcStatusInfoDark,
                    onHeroContainer = semantic.onHeroContainer,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricBox(
                    label = stringResource(R.string.tech_metric_assigned),
                    count = assignedCount,
                    accentColor = HcStatusWarningDark,
                    onHeroContainer = semantic.onHeroContainer,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricBox(
                    label = stringResource(R.string.tech_metric_completed),
                    count = completedCount,
                    accentColor = HcStatusSuccessDark,
                    onHeroContainer = semantic.onHeroContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroMetricBox(
    label: String,
    count: Int,
    accentColor: Color,
    onHeroContainer: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HcRadius.md),
        color = onHeroContainer.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, onHeroContainer.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = HcSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = HcTypography.metricValue,
                color = accentColor
            )
            Text(
                text = label,
                style = HcTypography.captionLabel,
                color = onHeroContainer.copy(alpha = 0.88f)
            )
        }
    }
}

@StringRes
internal fun jobPurposeLabelRes(purpose: String?): Int = when (purpose) {
    "DIAGNOSTIC" -> R.string.job_purpose_diagnostic
    "REPAIR" -> R.string.job_purpose_repair
    "INSTALLATION" -> R.string.job_purpose_installation
    "WARRANTY_REWORK" -> R.string.job_purpose_warranty_rework
    else -> R.string.job_purpose_default
}

@Composable
internal fun jobPurposeLabel(purpose: String?): String = stringResource(jobPurposeLabelRes(purpose))

@Composable
internal fun ActiveJobCard(
    job: BookingDto,
    onClick: () -> Unit,
    showFieldActions: Boolean = true
) {
    val context = LocalContext.current
    val customerPhone = job.addressSnapshot?.phoneNumber?.trim().orEmpty()
    val completedSteps = TechnicianWorkflowValidator.resolveCompletedStepCount(job)
    val nextAction = TechnicianWorkflowValidator.resolveNextActionKind(job)
    val surveyAction = TechnicianWorkflowValidator.nextSurveyAction(job)
    val isWaitingSurveyQuote = TechnicianWorkflowValidator.isWaitingForOrganizationQuote(job)
    val nextLabel = if (job.purpose == "DIAGNOSTIC") {
        when (surveyAction) {
            "ARRIVED" -> stringResource(R.string.tech_survey_step_arrived)
            "DIAGNOSED" -> stringResource(R.string.tech_survey_step_diagnosed)
            else -> if (isWaitingSurveyQuote) {
                "Đang chờ tổ chức gửi báo giá"
            } else {
                stringResource(
                    if (TechnicianWorkflowValidator.hasSurveyResult(job)) {
                        R.string.tech_survey_step_recorded
                    } else {
                        R.string.tech_survey_step_default
                    }
                )
            }
        }
    } else if (job.status == "WAITING_FOR_PARTS") {
        "Tạm hoãn · Chờ linh kiện (Mở chi tiết để tiếp tục)"
    } else {
        stringResource(
            when (nextAction) {
                "ARRIVED" -> R.string.tech_repair_step_arrived
                "DIAGNOSED" -> R.string.tech_repair_step_diagnosed
                "IN_PROGRESS" -> R.string.tech_repair_step_in_progress
                else -> R.string.tech_repair_step_finish
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(HcSpacing.base)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(HcRadius.sm))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 10.dp, vertical = HcSpacing.xs)
                ) {
                    Text(
                        text = if (job.purpose == "DIAGNOSTIC") {
                            stringResource(R.string.tech_badge_diagnostic_upper)
                        } else {
                            stringResource(
                                R.string.tech_badge_purpose_step,
                                jobPurposeLabel(job.purpose).uppercase(),
                                completedSteps
                            )
                        },
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = HcTypography.badgeLabel
                    )
                }
                Text(
                    text = "#${job.id.takeLast(6).uppercase()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Text(
                text = com.tanh.homecare_mobile.core.format.formatBookingServiceName(job.serviceName, job.purpose),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { (completedSteps.coerceAtLeast(1)) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
            )

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(HcSpacing.xs))
                Text(
                    text = job.address,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))

            if (job.purpose == "DIAGNOSTIC" && surveyAction == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(HcRadius.md),
                    color = MaterialTheme.hcSemanticColors.warningContainer
                ) {
                    Text(
                        text = nextLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            } else {
                HcPrimaryButton(
                    text = nextLabel,
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (showFieldActions) {
                Spacer(modifier = Modifier.height(HcSpacing.sm))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                ) {
                    TextButton(
                        onClick = { openMapsForBooking(context, job) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Dẫn đường",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    TextButton(
                        onClick = { dialCustomerForBooking(context, job) },
                        enabled = customerPhone.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Gọi khách",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AssignedJobCard(
    job: BookingDto,
    onClick: () -> Unit,
    onStart: () -> Unit,
    actionsEnabled: Boolean,
    showFieldActions: Boolean = false,
    onAcceptOffer: (() -> Unit)? = null,
    onDeclineOffer: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val customerPhone = job.addressSnapshot?.phoneNumber?.trim().orEmpty()
    val isPendingOffer = TechnicianWorkflowValidator.hasPendingOffer(job)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(HcSpacing.base)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(HcRadius.sm))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                    ) {
                        Text(
                            text = jobPurposeLabel(job.purpose).uppercase(),
                            color = MaterialTheme.colorScheme.secondary,
                            style = HcTypography.badgeLabel
                        )
                    }
                    if (job.isWarrantyClaim) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(HcRadius.sm))
                                .background(MaterialTheme.hcSemanticColors.successContainer)
                                .padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.hcSemanticColors.success,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.tech_badge_warranty),
                                    color = MaterialTheme.hcSemanticColors.success,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "#${job.id.takeLast(6).uppercase()}",
                    style = HcTypography.monoCode,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Text(
                text = com.tanh.homecare_mobile.core.format.formatBookingServiceName(job.serviceName, job.purpose),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!job.preferredStart.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(HcSpacing.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(HcSpacing.xs))
                    Text(
                        text = com.tanh.homecare_mobile.core.format.formatLocalBookingTime(job.preferredStart) ?: job.preferredStart,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(HcSpacing.xs))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(HcSpacing.xs))
                Text(
                    text = job.address,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))

            if (isPendingOffer) {
                Surface(
                    color = MaterialTheme.hcSemanticColors.warningContainer,
                    shape = RoundedCornerShape(HcRadius.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = HcSpacing.sm, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "LỆNH CHỜ BẠN XÁC NHẬN NHẬN VIỆC",
                            style = HcTypography.badgeLabel,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.hcSemanticColors.warning
                        )
                        job.offerExpiresAt?.takeIf { it.isNotBlank() }?.let { exp ->
                            Text(
                                text = "Hạn phản hồi: ${com.tanh.homecare_mobile.core.format.formatLocalBookingTime(exp) ?: exp}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(HcSpacing.sm))
            }

            HcAdaptiveButtonRow(
                horizontalSpacing = HcSpacing.sm,
                verticalSpacing = HcSpacing.sm,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isPendingOffer && onAcceptOffer != null) {
                    if (onDeclineOffer != null) {
                        HcOutlinedButton(
                            text = "Từ chối",
                            onClick = onDeclineOffer,
                            enabled = actionsEnabled
                        )
                    } else {
                        HcOutlinedButton(
                            text = stringResource(R.string.tech_action_detail),
                            onClick = onClick
                        )
                    }
                    HcPrimaryButton(
                        text = "Nhận việc",
                        onClick = onAcceptOffer,
                        enabled = actionsEnabled
                    )
                } else {
                    HcOutlinedButton(
                        text = stringResource(R.string.tech_action_detail),
                        onClick = onClick
                    )
                    if (TechnicianWorkflowValidator.canWorkOnAssignment(job)) {
                        HcPrimaryButton(
                            text = stringResource(
                                if (job.purpose == "DIAGNOSTIC") {
                                    R.string.tech_action_arrive_diagnostic
                                } else {
                                    R.string.tech_action_arrive_default
                                }
                            ),
                            onClick = onStart,
                            enabled = actionsEnabled
                        )
                    }
                }
            }
            if (showFieldActions) {
                Spacer(modifier = Modifier.height(HcSpacing.sm))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                HcAdaptiveButtonRow(
                    horizontalSpacing = HcSpacing.sm,
                    verticalSpacing = HcSpacing.xs,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = { openMapsForBooking(context, job) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        HcSingleLineText(
                            text = "Dẫn đường",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    TextButton(
                        onClick = { dialCustomerForBooking(context, job) },
                        enabled = customerPhone.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        HcSingleLineText(
                            text = "Gọi khách",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
