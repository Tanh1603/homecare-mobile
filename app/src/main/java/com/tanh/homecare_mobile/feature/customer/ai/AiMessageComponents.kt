package com.tanh.homecare_mobile.feature.customer.ai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.ui.components.HcImagePreviewDialog
import com.tanh.homecare_mobile.ui.components.HcInlineRatingBadge
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import java.text.NumberFormat
import java.util.Locale

private val vndFormatter: NumberFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))

internal fun formatAiVnd(amount: Long?): String? {
    if (amount == null || amount < 0L) return null
    return "${vndFormatter.format(amount)} đ"
}

internal fun resolveAiAttachmentUrl(rawUrl: String): String {
    val normalized = rawUrl.trim().replaceFirst("/api/gateway/media/", "/api/v1/media/")
    return resolveMediaUrl(normalized, BuildConfig.API_BASE_URL)
}

data class MaintenanceActionDraft(
    val title: String,
    val cadenceMonths: Int,
    val dueOn: String,
    val reminderEnabled: Boolean,
    val reminderLeadTimeDays: Int
)

fun maintenanceActionKey(messageId: String, block: AiUiBlockDto): String =
    "${messageId}:${block.action ?: "unknown"}:${block.resourceId ?: block.deviceId ?: "none"}"

@Composable
fun AiTurnItem(
    item: AiChatMessageItem,
    isActiveTurn: Boolean,
    runPhase: AiRunPhase,
    runStatusLabel: String? = null,
    confirmedDeviceId: String? = null,
    actionStates: Map<String, AiActionExecutionState> = emptyMap(),
    onSelectChoice: (selectionKind: String, selectionRef: String?, label: String, resourceId: String?) -> Unit,
    onSelectAddress: (addressId: String, label: String) -> Unit = { _, _ -> },
    onEditAction: (actionKey: String, editing: Boolean) -> Unit = { _, _ -> },
    onCancelAction: (actionKey: String) -> Unit = {},
    onConfirmAction: (actionKey: String, block: AiUiBlockDto, draft: MaintenanceActionDraft?) -> Unit = { _, _, _ -> },
    onNavigateNative: (AiNativeDestination) -> Unit,
    onOpenAddressBook: () -> Unit,
    onQuickPrompt: (String) -> Unit = {},
    onRetryFailedTurn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
    ) {
        // User message aligned to end: image thumbnails separate above text bubble
        var previewModel by remember { mutableStateOf<Any?>(null) }
        var signedUrlByMediaId by remember(item.attachments) { mutableStateOf<Map<String, String>>(emptyMap()) }
        LaunchedEffect(item.attachments) {
            val mediaIds = item.attachments.mapNotNull { it.mediaId?.takeIf { id -> id.isNotBlank() } }.distinct()
            if (mediaIds.isNotEmpty()) {
                val repo = com.tanh.homecare_mobile.feature.customer.CustomerDependencies.mediaUploadRepository
                val resolved = buildMap {
                    for (id in mediaIds) {
                        repo.getReadUrl(id).getOrNull()?.let { put(id, it) }
                    }
                }
                signedUrlByMediaId = resolved
            }
        }
        val resolvedImageModels: List<Any> = remember(item.attachments, item.localPreviewBytes, signedUrlByMediaId) {
            if (item.attachments.isNotEmpty()) {
                item.attachments.mapIndexedNotNull { idx, att ->
                    val signed = att.mediaId?.let { signedUrlByMediaId[it] }
                    when {
                        !signed.isNullOrBlank() -> signed
                        idx < item.localPreviewBytes.size -> item.localPreviewBytes[idx]
                        !att.url.endsWith("/read-url") -> resolveAiAttachmentUrl(att.url)
                        else -> null
                    }
                }
            } else {
                item.localPreviewBytes
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (resolvedImageModels.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    resolvedImageModels.take(AiChatViewModel.MAX_IMAGES_PER_TURN).forEachIndexed { idx, imgModel ->
                        val thumbSize = if (resolvedImageModels.size == 1) 148.dp else 88.dp
                        Surface(
                            shape = RoundedCornerShape(HcRadius.md),
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            shadowElevation = 1.dp
                        ) {
                            AsyncImage(
                                model = imgModel,
                                contentDescription = "Ảnh đính kèm ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(thumbSize)
                                    .clip(RoundedCornerShape(HcRadius.md))
                                    .background(scheme.surfaceVariant)
                                    .clickable { previewModel = imgModel }
                            )
                        }
                    }
                }
            } else if (item.hasImageAttachment) {
                Text(
                    text = "Đã đính kèm ảnh",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant
                )
            }
            Surface(
                modifier = Modifier.widthIn(max = 300.dp),
                shape = RoundedCornerShape(
                    topStart = HcRadius.lg,
                    topEnd = HcRadius.sm,
                    bottomStart = HcRadius.lg,
                    bottomEnd = HcRadius.lg
                ),
                color = scheme.primaryContainer
            ) {
                Text(
                    text = item.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = HcSpacing.base, vertical = HcSpacing.md)
                )
            }
        }
        if (previewModel != null) {
            HcImagePreviewDialog(
                model = previewModel!!,
                contentDescription = "Ảnh đính kèm",
                onDismiss = { previewModel = null }
            )
        }

        // Assistant response header + full-width readable content
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "HomeCare AI",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
            }

            if (isActiveTurn && item.reply.isBlank() && runPhase != AiRunPhase.IDLE) {
                AiRunStatusLabel(
                    runPhase = runPhase,
                    statusLabel = runStatusLabel,
                    hasImage = item.hasImageAttachment,
                    showSkeleton = true
                )
            }

            if (item.reply.isNotBlank() && item.status != "FAILED" && item.status != "TIMED_OUT") {
                val isStreaming = isActiveTurn && runPhase == AiRunPhase.STREAMING
                var showFullRawText by rememberSaveable(item.messageId) { mutableStateOf(false) }
                val hasRichCards = item.status == "COMPLETED" &&
                    item.uiBlocks.any { it.type in RICH_DATA_CARD_TYPES }
                val (conciseLead, hasExtraDetail) = remember(item.reply, item.leadText, hasRichCards, item.uiBlocks) {
                    val serverLead = item.leadText?.trim()
                    when {
                        !serverLead.isNullOrBlank() ->
                            serverLead to (hasRichCards && item.reply.trim().length > serverLead.length + 40)
                        !hasRichCards -> item.reply to false
                        else -> extractScannableAiLead(item.reply, item.uiBlocks)
                    }
                }
                val baseReply = if (!hasExtraDetail || showFullRawText) item.reply else conciseLead
                val displayReply = if (isStreaming) {
                    val blink = rememberInfiniteTransition(label = "stream_cursor")
                    val cursorAlpha by blink.animateFloat(
                        initialValue = 1f,
                        targetValue = 0f,
                        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
                        label = "cursor_alpha"
                    )
                    if (cursorAlpha > 0.4f) "$baseReply ▍" else "$baseReply  "
                } else {
                    baseReply
                }
                Text(
                    text = displayReply,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface
                )
                if (!isStreaming && hasExtraDetail) {
                    Text(
                        text = if (showFullRawText) "Thu gọn về dạng thẻ" else "Xem chi tiết dạng văn bản",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        modifier = Modifier.clickable { showFullRawText = !showFullRawText }
                    )
                }
            }

            if (isActiveTurn && item.reply.isNotBlank() && runPhase != AiRunPhase.IDLE) {
                AiRunStatusLabel(runPhase = runPhase)
            }

            if (item.isPartial || item.status == "CANCELLED") {
                Text(
                    text = if (item.status == "CANCELLED") {
                        "Đã dừng phản hồi. Nội dung trên có thể chưa đầy đủ."
                    } else {
                        "Phản hồi chưa hoàn tất."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }

            if (!item.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(HcRadius.md),
                    color = scheme.errorContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HcSpacing.md, vertical = HcSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        Text(
                            text = item.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        if (onRetryFailedTurn != null) {
                            OutlinedButton(onClick = onRetryFailedTurn) {
                                Text("Thử lại")
                            }
                        }
                    }
                }
            }

            if ("saved_address" in item.requestedFields) {
                OutlinedButton(
                    onClick = onOpenAddressBook,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Quản lý địa chỉ đã lưu")
                }
            }

            if (item.uiBlocks.isNotEmpty() && item.status == "COMPLETED") {
                Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                    item.uiBlocks.forEach { block ->
                        val aKey = when (block.type) {
                            "maintenance_action" -> maintenanceActionKey(item.messageId, block)
                            "maintenance_plan" -> maintenanceActionKey(
                                item.messageId,
                                block.copy(action = "create_maintenance_schedule")
                            )
                            else -> ""
                        }
                        AiUiBlockCard(
                            block = block,
                            confirmedDeviceId = confirmedDeviceId,
                            actionKey = aKey,
                            actionState = if (aKey.isNotEmpty()) actionStates[aKey] else null,
                            onSelectChoice = onSelectChoice,
                            onSelectAddress = onSelectAddress,
                            onEditAction = onEditAction,
                            onCancelAction = onCancelAction,
                            onConfirmAction = onConfirmAction,
                            onNavigateNative = onNavigateNative,
                            onQuickPrompt = onQuickPrompt
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiRunStatusLabel(
    runPhase: AiRunPhase,
    modifier: Modifier = Modifier,
    statusLabel: String? = null,
    hasImage: Boolean = false,
    showSkeleton: Boolean = false
) {
    if (runPhase == AiRunPhase.IDLE) return
    val scheme = MaterialTheme.colorScheme
    val fallbackLabel = when (runPhase) {
        AiRunPhase.SUBMITTING -> if (hasImage) "Đang gửi & phân tích hình ảnh…" else "Đang gửi yêu cầu…"
        AiRunPhase.QUEUED -> "Đang tiếp nhận yêu cầu…"
        AiRunPhase.RUNNING -> "Đang suy nghĩ & tra cứu…"
        AiRunPhase.STREAMING -> "Đang phản hồi…"
        AiRunPhase.RECONNECTING -> "Đang kết nối lại…"
        AiRunPhase.CANCELLING -> "Đang dừng…"
        AiRunPhase.IDLE -> return
    }
    val label = statusLabel?.takeIf { it.isNotBlank() } ?: fallbackLabel
    val transition = rememberInfiniteTransition(label = "ai_thinking")
    val pulseScale by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_scale"
    )
    val shimmerAlpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing), RepeatMode.Reverse),
        label = "shimmer_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.scale(pulseScale)
            ) {
                repeat(3) { idx ->
                    val dotAlpha by transition.animateFloat(
                        initialValue = 0.3f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 600, delayMillis = idx * 150),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(scheme.primary.copy(alpha = dotAlpha))
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.alpha(0.75f + 0.25f * shimmerAlpha)
            )
        }
        if (showSkeleton && runPhase != AiRunPhase.CANCELLING) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(HcRadius.sm))
                        .background(scheme.surfaceVariant.copy(alpha = shimmerAlpha))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(HcRadius.sm))
                        .background(scheme.surfaceVariant.copy(alpha = shimmerAlpha))
                )
            }
        }
    }
}

@Composable
private fun AiUiBlockCard(
    block: AiUiBlockDto,
    confirmedDeviceId: String?,
    actionKey: String = "",
    actionState: AiActionExecutionState? = null,
    onSelectChoice: (selectionKind: String, selectionRef: String?, label: String, resourceId: String?) -> Unit,
    onSelectAddress: (addressId: String, label: String) -> Unit,
    onEditAction: (actionKey: String, editing: Boolean) -> Unit = { _, _ -> },
    onCancelAction: (actionKey: String) -> Unit = {},
    onConfirmAction: (actionKey: String, block: AiUiBlockDto, draft: MaintenanceActionDraft?) -> Unit = { _, _, _ -> },
    onNavigateNative: (AiNativeDestination) -> Unit,
    onQuickPrompt: (String) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    when (block.type) {
        "device_choice" -> {
            val clickableModifier = if (!block.selectionRef.isNullOrBlank()) {
                Modifier.clickable {
                    onSelectChoice("device", block.selectionRef, block.title, block.resourceId)
                }
            } else if (!block.resourceId.isNullOrBlank()) {
                Modifier.clickable {
                    onNavigateNative(AiNativeDestination.DeviceDetail(block.resourceId))
                }
            } else {
                Modifier
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(clickableModifier),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base, vertical = HcSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.md)
                ) {
                    Icon(
                        imageVector = Icons.Default.Devices,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!block.subtitle.isNullOrBlank()) {
                            Text(
                                text = block.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Chọn thiết bị",
                        tint = scheme.onSurfaceVariant
                    )
                }
            }
        }

        "service_card" -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    if (!block.subtitle.isNullOrBlank()) {
                        Text(
                            text = block.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if ((block.reviewCount ?: 0) > 0 && (block.ratingAvg ?: 0.0) > 0.0) {
                        HcInlineRatingBadge(
                            ratingAvg = block.ratingAvg,
                            reviewCount = block.reviewCount ?: 0,
                            scopeLabel = "Đánh giá đơn vị cung cấp"
                        )
                    }
                    val priceLabel = when {
                        block.priceType == "FIXED" && block.priceVnd != null -> formatAiVnd(block.priceVnd)
                        block.priceVnd != null -> "Từ ${formatAiVnd(block.priceVnd)}"
                        block.inspectionFee != null -> "Phí khảo sát: ${formatAiVnd(block.inspectionFee)}"
                        else -> "Khảo sát báo giá"
                    }
                    if (!priceLabel.isNullOrBlank()) {
                        Text(
                            text = priceLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                    }
                    block.durationMinutes?.takeIf { it > 0 }?.let { minutes ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Thời lượng dự kiến: $minutes phút",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                    val isBookable = block.bookable != false && block.coverageMatched != false
                    when (block.coverageMatched) {
                        true -> {
                            Surface(
                                shape = RoundedCornerShape(HcRadius.sm),
                                color = scheme.primaryContainer
                            ) {
                                Text(
                                    text = "Phục vụ khu vực bạn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        false -> {
                            Surface(
                                shape = RoundedCornerShape(HcRadius.sm),
                                color = scheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "Ngoài khu vực phục vụ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        null -> Unit
                    }
                    if (block.slotVerified == false) {
                        Text(
                            text = "Chưa xác nhận lịch trống theo giờ cụ thể — vui lòng chọn khung giờ phù hợp khi đặt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (!block.resourceId.isNullOrBlank()) {
                        Spacer(Modifier.height(HcSpacing.xs))
                        if (isBookable) {
                            Button(
                                onClick = {
                                    onNavigateNative(
                                        AiNativeDestination.ServiceBooking(
                                            serviceId = block.resourceId,
                                            providerId = block.providerId,
                                            deviceId = confirmedDeviceId
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(HcTouchTarget.buttonHeight),
                                shape = RoundedCornerShape(HcRadius.md),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                )
                            ) {
                                Text("Đặt lịch ngay")
                            }
                        } else {
                            Text(
                                text = "Ngoài khu vực phục vụ — chỉ hiển thị tham khảo",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onNavigateNative(AiNativeDestination.ServiceDetail(block.resourceId)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HcTouchTarget.buttonHeight),
                            shape = RoundedCornerShape(HcRadius.md)
                        ) {
                            Text("Xem chi tiết dịch vụ")
                        }
                    }
                }
            }
        }

        "product_card" -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(HcSpacing.sm))
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!block.subtitle.isNullOrBlank()) {
                        Text(
                            text = block.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if ((block.reviewCount ?: 0) > 0 && (block.ratingAvg ?: 0.0) > 0.0) {
                        HcInlineRatingBadge(
                            ratingAvg = block.ratingAvg,
                            reviewCount = block.reviewCount ?: 0,
                            scopeLabel = "Đánh giá sản phẩm"
                        )
                    }
                    formatAiVnd(block.priceVnd)?.let { price ->
                        Text(
                            text = price,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                    }
                    block.availableQty?.let { qty ->
                        Text(
                            text = if (qty > 0) "Còn $qty sản phẩm" else "Hết hàng",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (qty > 0) scheme.onSurfaceVariant else scheme.error
                        )
                    }
                    if (!block.resourceId.isNullOrBlank()) {
                        Spacer(Modifier.height(HcSpacing.xs))
                        Button(
                            onClick = { onNavigateNative(AiNativeDestination.ProductDetail(block.resourceId)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HcTouchTarget.buttonHeight),
                            shape = RoundedCornerShape(HcRadius.md)
                        ) {
                            Text("Xem sản phẩm")
                        }
                    }
                }
            }
        }

        "saved_address_choice" -> {
            val addrId = block.resourceId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!addrId.isNullOrBlank()) {
                            Modifier.clickable { onSelectAddress(addrId, block.title) }
                        } else {
                            Modifier
                        }
                    ),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base, vertical = HcSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.md)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (block.status == "DEFAULT") "${block.title} · Mặc định" else block.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!block.subtitle.isNullOrBlank()) {
                            Text(
                                text = block.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Chọn địa chỉ",
                        tint = scheme.onSurfaceVariant
                    )
                }
            }
        }

        "order_card", "quotation_card" -> {
            val icon = if (block.type == "order_card") Icons.AutoMirrored.Filled.ReceiptLong else Icons.Default.RequestQuote
            val metaLine = listOfNotNull(
                humanizeAiStatus(block.subtitle),
                humanizeAiStatus(block.status)
            ).joinToString(" · ")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(HcSpacing.sm))
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    formatAiVnd(block.priceVnd)?.let { price ->
                        Text(
                            text = price,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                    }
                    if (block.type == "order_card" || block.type == "quotation_card") {
                        Spacer(Modifier.height(HcSpacing.xs))
                        val targetDest = if (block.type == "quotation_card" && !block.requestId.isNullOrBlank()) {
                            AiNativeDestination.QuotationReview(block.requestId)
                        } else {
                            AiNativeDestination.ActivityOrders
                        }
                        OutlinedButton(
                            onClick = { onNavigateNative(targetDest) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (block.type == "order_card") "Xem đơn hàng của tôi" else "Xem & duyệt báo giá")
                        }
                    }
                }
            }
        }

        "diagnostic_card" -> {
            val isHazard = block.safetyStatus == "hazard"
            val safetyBadge = when (block.safetyStatus?.lowercase()) {
                "hazard" -> "Cảnh báo nguy hiểm" to scheme.error
                "needs_professional_inspection" -> "Cần kỹ thuật viên" to scheme.tertiary
                "caution" -> "Cần lưu ý" to scheme.secondary
                "safe" -> "An toàn cơ bản" to scheme.primary
                else -> null
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HcRadius.md),
                color = if (isHazard) scheme.errorContainer.copy(alpha = 0.4f) else scheme.surface,
                border = BorderStroke(if (isHazard) 2.dp else 1.dp, if (isHazard) scheme.error else scheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = block.title.ifBlank { "Đánh giá sơ bộ thiết bị" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isHazard) scheme.onErrorContainer else scheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (safetyBadge != null) {
                            Spacer(Modifier.width(HcSpacing.xs))
                            Surface(
                                shape = RoundedCornerShape(HcRadius.sm),
                                color = safetyBadge.second.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = safetyBadge.first,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = safetyBadge.second,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    if (block.observations.isNotEmpty()) {
                        Text("Triệu chứng ghi nhận:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        block.observations.forEach { obs ->
                            Text("• $obs", style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
                        }
                    }
                    if (block.possibleCauses.isNotEmpty()) {
                        Text("Nguyên nhân giả định:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        block.possibleCauses.forEach { cause ->
                            Text("• $cause", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                    block.uncertainty?.let { u ->
                        val uncLabel = when (u.lowercase()) {
                            "low" -> "Thấp"
                            "medium" -> "Trung bình"
                            "high" -> "Cao"
                            else -> u
                        }
                        Text(
                            text = "Mức độ chưa chắc chắn: $uncLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (block.missingInformation.isNotEmpty()) {
                        Text(
                            text = "Cần bổ sung: ${block.missingInformation.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    block.recommendedNextStep?.let { step ->
                        Text(
                            text = "Bước khuyến nghị: $step",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isHazard) scheme.error else scheme.primary
                        )
                    }
                    val validSources = block.sources.filter {
                        it.url.startsWith("https://", ignoreCase = true) ||
                            it.url.startsWith("http://", ignoreCase = true)
                    }
                    if (validSources.isNotEmpty()) {
                        var showSources by remember(block.title, validSources.size) { mutableStateOf(false) }
                        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                        OutlinedButton(
                            onClick = { showSources = !showSources },
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(if (showSources) "Ẩn nguồn tham khảo" else "Nguồn tham khảo (${validSources.size})")
                        }
                        if (showSources) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                validSources.forEach { src ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { runCatching { uriHandler.openUri(src.url) } }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = src.title.ifBlank { src.url },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.primary
                                        )
                                        src.publisher?.takeIf { it.isNotBlank() }?.let { pub ->
                                            Text(
                                                text = "Nguồn: $pub",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                        src.excerpt?.takeIf { it.isNotBlank() }?.let { ex ->
                                            Text(
                                                text = ex,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 3
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "Đây là đánh giá sơ bộ, không thay thế kiểm tra trực tiếp của kỹ thuật viên.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        "maintenance_action" -> {
            val state = actionState ?: AiActionExecutionState()
            val isCreate = block.action == "create_maintenance_schedule"
            var draftTitle by rememberSaveable(actionKey, block.title) { mutableStateOf(block.title) }
            var draftCadence by rememberSaveable(actionKey, block.cadenceMonths) { mutableStateOf((block.cadenceMonths ?: 6).toString()) }
            var draftDueOn by rememberSaveable(actionKey, block.dueOn) { mutableStateOf(block.dueOn.orEmpty()) }
            var draftEnabled by rememberSaveable(actionKey, block.desiredEnabled) { mutableStateOf(block.desiredEnabled ?: true) }
            var draftLeadDays by rememberSaveable(actionKey, block.reminderLeadTimeDays) { mutableStateOf((block.reminderLeadTimeDays ?: 7).toString()) }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, if (state.status == AiActionStatus.SUCCEEDED) scheme.primary else scheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                        Icon(
                            imageVector = if (state.status == AiActionStatus.SUCCEEDED) Icons.Default.CheckCircle else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isCreate) "Xác nhận tạo lịch bảo dưỡng" else block.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                    }
                    if (!block.deviceLabel.isNullOrBlank()) {
                        Text(
                            text = "Thiết bị: ${block.deviceLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (!isCreate) {
                        if (!block.subtitle.isNullOrBlank()) {
                            Text(text = "Lịch: ${block.subtitle}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
                        }
                        val desiredLabel = if (block.desiredEnabled == true) "Bật nhắc nhở" else "Tắt nhắc nhở"
                        val currentLabel = when (block.currentEnabled) {
                            true -> "Đang bật"
                            false -> "Đang tắt"
                            null -> "Chưa rõ"
                        }
                        Text(
                            text = "Trạng thái: $currentLabel → $desiredLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurface
                        )
                    } else if (state.status == AiActionStatus.EDITING) {
                        OutlinedTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it },
                            label = { Text("Tên lịch bảo dưỡng") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = draftCadence,
                                onValueChange = { draftCadence = it.filter(Char::isDigit).take(2) },
                                label = { Text("Chu kỳ (tháng)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draftLeadDays,
                                onValueChange = { draftLeadDays = it.filter(Char::isDigit).take(2) },
                                label = { Text("Nhắc trước (ngày)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = draftDueOn,
                            onValueChange = { draftDueOn = it.take(10) },
                            label = { Text("Ngày đến hạn (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bật nhắc nhở", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = draftEnabled, onCheckedChange = { draftEnabled = it })
                        }
                    } else {
                        Text(text = "Nội dung: $draftTitle", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                        Text(
                            text = "Chu kỳ: ${draftCadence.ifBlank { "6" }} tháng · Hạn đầu: $draftDueOn · Nhắc trước ${draftLeadDays.ifBlank { "7" }} ngày",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        Text(
                            text = if (draftEnabled) "Nhắc nhở: Bật" else "Nhắc nhở: Tắt",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    if (!state.message.isNullOrBlank()) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = when (state.status) {
                                AiActionStatus.SUCCEEDED -> scheme.primary
                                AiActionStatus.FAILED, AiActionStatus.RESULT_UNKNOWN -> scheme.error
                                else -> scheme.onSurfaceVariant
                            }
                        )
                    }

                    when (state.status) {
                        AiActionStatus.EXECUTING -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Đang xử lý yêu cầu…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        AiActionStatus.SUCCEEDED, AiActionStatus.CANCELLED -> Unit
                        AiActionStatus.AWAITING_CONFIRMATION, AiActionStatus.EDITING, AiActionStatus.FAILED, AiActionStatus.RESULT_UNKNOWN, AiActionStatus.STALE -> {
                            val canSubmit = !isCreate || (draftTitle.isNotBlank() && Regex("""\d{4}-\d{2}-\d{2}""").matches(draftDueOn))
                            Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val draft = if (isCreate) {
                                            MaintenanceActionDraft(
                                                title = draftTitle.trim(),
                                                cadenceMonths = (draftCadence.toIntOrNull() ?: 6).coerceIn(1, 60),
                                                dueOn = draftDueOn.trim(),
                                                reminderEnabled = draftEnabled,
                                                reminderLeadTimeDays = (draftLeadDays.toIntOrNull() ?: 7).coerceIn(0, 30)
                                            )
                                        } else {
                                            null
                                        }
                                        onConfirmAction(actionKey, block, draft)
                                    },
                                    enabled = canSubmit,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (state.status == AiActionStatus.FAILED || state.status == AiActionStatus.RESULT_UNKNOWN) "Thử lại" else "Xác nhận")
                                }
                                if (isCreate && state.status != AiActionStatus.RESULT_UNKNOWN && state.status != AiActionStatus.STALE) {
                                    OutlinedButton(onClick = { onEditAction(actionKey, state.status != AiActionStatus.EDITING) }) {
                                        Text(if (state.status == AiActionStatus.EDITING) "Xong" else "Sửa")
                                    }
                                }
                                if (state.status != AiActionStatus.RESULT_UNKNOWN) {
                                    OutlinedButton(onClick = { onCancelAction(actionKey) }) {
                                        Text("Hủy")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        "maintenance_plan" -> {
            val hasExisting = !block.resourceId.isNullOrBlank()
            val canCreate = !hasExisting && !block.deviceId.isNullOrBlank()
            val state = actionState ?: AiActionExecutionState()
            var selected by rememberSaveable(actionKey) { mutableStateOf(canCreate) }
            var editing by rememberSaveable(actionKey) {
                mutableStateOf(canCreate && (block.dueOn.isNullOrBlank() || block.cadenceMonths == null))
            }
            var draftTitle by rememberSaveable(actionKey) { mutableStateOf(block.title) }
            var draftDueOn by rememberSaveable(actionKey) { mutableStateOf(block.dueOn.orEmpty()) }
            var draftCadence by rememberSaveable(actionKey) { mutableStateOf(block.cadenceMonths?.toString().orEmpty()) }
            val priority = block.status?.uppercase()
            val priorityLabel = when (priority) {
                "HIGH" -> "Ưu tiên cao"
                "MEDIUM" -> "Trung bình"
                "LOW" -> "Thấp"
                "UNVERIFIED" -> "Chưa xác minh"
                else -> null
            }
            val priorityColor = when (priority) {
                "HIGH" -> scheme.error
                "MEDIUM" -> scheme.primary
                else -> scheme.onSurfaceVariant
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (selected && canCreate) scheme.primary.copy(alpha = 0.5f) else scheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        if (canCreate) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = { selected = it },
                                enabled = state.status != AiActionStatus.EXECUTING &&
                                    state.status != AiActionStatus.SUCCEEDED &&
                                    state.status != AiActionStatus.RESULT_UNKNOWN
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Đã có lịch",
                                tint = scheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                            if (!block.deviceLabel.isNullOrBlank()) {
                                Text(
                                    text = block.deviceLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        if (priorityLabel != null) {
                            Spacer(Modifier.width(HcSpacing.xs))
                            Surface(
                                shape = RoundedCornerShape(HcRadius.sm),
                                color = priorityColor.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = priorityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = priorityColor,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    val meta = listOfNotNull(
                        block.subtitle,
                        block.dueOn?.let { "Hạn: $it" },
                        block.cadenceMonths?.let { "Chu kỳ: $it tháng" },
                        if (hasExisting) "Đã có lịch" else null
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    if (canCreate && selected && state.status != AiActionStatus.SUCCEEDED && state.status != AiActionStatus.CANCELLED) {
                        val needsInput = draftDueOn.isBlank() || draftCadence.isBlank()
                        if (needsInput && !editing) {
                            Text(
                                text = "Cần chọn ngày đến hạn và chu kỳ trước khi tạo lịch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.error
                            )
                        }
                        if (editing) {
                            OutlinedTextField(
                                value = draftTitle,
                                onValueChange = { draftTitle = it },
                                label = { Text("Tên lịch bảo dưỡng") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = draftDueOn,
                                    onValueChange = { draftDueOn = it.take(10) },
                                    label = { Text("Ngày (YYYY-MM-DD)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draftCadence,
                                    onValueChange = { draftCadence = it.filter(Char::isDigit).take(2) },
                                    label = { Text("Chu kỳ (tháng)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (!state.message.isNullOrBlank()) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = when (state.status) {
                                    AiActionStatus.SUCCEEDED -> scheme.primary
                                    AiActionStatus.FAILED, AiActionStatus.RESULT_UNKNOWN, AiActionStatus.STALE -> scheme.error
                                    else -> scheme.onSurfaceVariant
                                }
                            )
                        }

                        if (state.status == AiActionStatus.EXECUTING) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Đang tạo lịch…", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            val cadenceInt = draftCadence.toIntOrNull()
                            val valid = draftTitle.isNotBlank() &&
                                Regex("""\d{4}-\d{2}-\d{2}""").matches(draftDueOn.trim()) &&
                                cadenceInt != null && cadenceInt in 1..60
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        val draft = MaintenanceActionDraft(
                                            title = draftTitle.trim(),
                                            cadenceMonths = cadenceInt!!.coerceIn(1, 60),
                                            dueOn = draftDueOn.trim(),
                                            reminderEnabled = true,
                                            reminderLeadTimeDays = (block.reminderLeadTimeDays ?: 7).coerceIn(0, 30)
                                        )
                                        onConfirmAction(
                                            actionKey,
                                            block.copy(action = "create_maintenance_schedule"),
                                            draft
                                        )
                                    },
                                    enabled = valid,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (state.status == AiActionStatus.FAILED || state.status == AiActionStatus.RESULT_UNKNOWN) "Thử lại" else "Tạo lịch")
                                }
                                if (state.status != AiActionStatus.RESULT_UNKNOWN && state.status != AiActionStatus.STALE) {
                                    OutlinedButton(onClick = { editing = !editing }) {
                                        Text(if (editing) "Xong" else "Sửa")
                                    }
                                }
                            }
                        }
                    } else if (state.status == AiActionStatus.SUCCEEDED && !state.message.isNullOrBlank()) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.primary
                        )
                    }
                }
            }
        }

        "warranty_card", "maintenance_card", "booking_card" -> {
            val icon = when (block.type) {
                "warranty_card" -> Icons.Default.VerifiedUser
                "maintenance_card" -> Icons.Default.CalendarMonth
                else -> Icons.Default.Build
            }
            val metaLine = listOfNotNull(
                humanizeAiStatus(block.subtitle),
                block.endsOn?.let { "Hạn đến: $it" },
                block.dueOn?.let { "Hạn bảo dưỡng: $it" },
                block.cadenceMonths?.let { "Chu kỳ $it tháng" },
                block.scheduledStart?.let { "Lịch hẹn: $it" },
                humanizeAiStatus(block.status)
            ).joinToString(" · ")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(HcSpacing.sm))
                        Text(
                            text = humanizeAiStatus(block.title).orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                    }
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (block.type == "booking_card" && !block.resourceId.isNullOrBlank()) {
                        Spacer(Modifier.height(HcSpacing.xs))
                        OutlinedButton(
                            onClick = { onNavigateNative(AiNativeDestination.BookingDetail(block.resourceId)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Xem chi tiết lịch hẹn")
                        }
                    }
                }
            }
        }

        "quick_replies" -> {
            if (block.items.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                    if (block.title.isNotBlank()) {
                        Text(
                            text = "${block.title}:",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                        items(block.items) { suggestion ->
                            AssistChip(
                                onClick = { onQuickPrompt(suggestion) },
                                label = {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private val RICH_DATA_CARD_TYPES = setOf(
    "service_card",
    "product_card",
    "warranty_card",
    "maintenance_card",
    "booking_card",
    "order_card",
    "quotation_card",
    "diagnostic_card",
    "maintenance_plan"
)

private val AI_VI_STATUS_LABELS = mapOf(
    "PENDING" to "Chờ xử lý",
    "PENDING_CONFIRMATION" to "Chờ xác nhận",
    "CONFIRMED" to "Đã xác nhận",
    "PROCESSING" to "Đang xử lý",
    "SHIPPING" to "Đang giao hàng",
    "SHIPPED" to "Đã xuất kho",
    "DELIVERED" to "Đã giao hàng",
    "FULFILLED" to "Đã hoàn tất giao hàng",
    "COMPLETED" to "Hoàn tất",
    "CANCELLED" to "Đã hủy",
    "REFUNDED" to "Đã hoàn tiền",
    "RETURN_REQUESTED" to "Đang yêu cầu trả hàng",
    "ASSIGNED" to "Đã điều phối",
    "IN_PROGRESS" to "Đang thực hiện",
    "ACTIVE" to "Đang hoạt động",
    "INACTIVE" to "Ngừng hoạt động",
    "EXPIRED" to "Đã hết hạn",
    "VALID" to "Còn hiệu lực",
    "PRODUCT_MANUFACTURER" to "Bảo hành nhà sản xuất",
    "SERVICE_WARRANTY" to "Bảo hành dịch vụ",
    "MANUFACTURER" to "Nhà sản xuất",
    "PROVIDER" to "Đơn vị dịch vụ",
    "VERIFIED" to "Đã xác minh",
    "UNVERIFIED" to "Chưa xác minh"
)

private fun humanizeAiStatus(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return AI_VI_STATUS_LABELS[trimmed] ?: trimmed
}

private fun extractScannableAiLead(
    rawReply: String,
    blocks: List<AiUiBlockDto>
): Pair<String, Boolean> {
    val paragraphs = rawReply.trim().split(Regex("\\n{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
    val bulletPrefixes = listOf(
        "Dịch vụ", "Đơn hàng", "Chi tiết đơn hàng", "Lịch hẹn", "Báo giá",
        "Hồ sơ bảo hành", "Lịch bảo dưỡng", "Sản phẩm", "Thiết bị", "Đánh giá sơ bộ thiết bị"
    )
    val leadParagraphs = mutableListOf<String>()
    for (para in paragraphs) {
        val isBulletDump = para.contains("\n• ") ||
            para.startsWith("• ") ||
            para.startsWith("- ") ||
            para.matches(Regex("^Trang\\s+\\d+/\\d+\\.?$", RegexOption.IGNORE_CASE)) ||
            bulletPrefixes.any { para.startsWith(it, ignoreCase = true) } ||
            para.startsWith("Bạn có thể mở thẻ bên dưới", ignoreCase = true)
        if (isBulletDump) {
            if (leadParagraphs.isNotEmpty()) break
            continue
        }
        leadParagraphs.add(para)
        if (leadParagraphs.size >= 2) break
    }
    if (leadParagraphs.isEmpty()) {
        val isHazard = blocks.any { it.type == "diagnostic_card" && it.safetyStatus == "hazard" }
        val fallback = if (isHazard) {
            "Cảnh báo an toàn: vui lòng thực hiện ngay các bước bảo vệ bên dưới trước khi tiếp tục."
        } else {
            "Dưới đây là thông tin chi tiết được truy xuất từ hệ thống HomeCare:"
        }
        return fallback to (rawReply.length > 80)
    }
    val lead = leadParagraphs.joinToString("\n\n")
    return lead to (rawReply.length > lead.length + 40)
}
