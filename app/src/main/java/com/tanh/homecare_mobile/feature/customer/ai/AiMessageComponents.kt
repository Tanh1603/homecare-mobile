package com.tanh.homecare_mobile.feature.customer.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

@Composable
fun AiTurnItem(
    item: AiChatMessageItem,
    isActiveTurn: Boolean,
    runPhase: AiRunPhase,
    confirmedDeviceId: String? = null,
    onSelectChoice: (selectionKind: String, selectionRef: String?, label: String, resourceId: String?) -> Unit,
    onSelectAddress: (addressId: String, label: String) -> Unit = { _, _ -> },
    onNavigateNative: (AiNativeDestination) -> Unit,
    onOpenAddressBook: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
    ) {
        // User message bubble aligned to end
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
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
                AiRunStatusLabel(runPhase = runPhase)
            }

            if (item.reply.isNotBlank()) {
                Text(
                    text = item.reply,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface
                )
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
                    Text(
                        text = item.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onErrorContainer,
                        modifier = Modifier.padding(HcSpacing.md)
                    )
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
                        AiUiBlockCard(
                            block = block,
                            confirmedDeviceId = confirmedDeviceId,
                            onSelectChoice = onSelectChoice,
                            onSelectAddress = onSelectAddress,
                            onNavigateNative = onNavigateNative
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiRunStatusLabel(runPhase: AiRunPhase, modifier: Modifier = Modifier) {
    val label = when (runPhase) {
        AiRunPhase.SUBMITTING -> "Đang gửi yêu cầu…"
        AiRunPhase.QUEUED -> "Đang chuẩn bị phản hồi…"
        AiRunPhase.RUNNING -> "Đang xử lý yêu cầu…"
        AiRunPhase.STREAMING -> "Đang phản hồi…"
        AiRunPhase.RECONNECTING -> "Đang kết nối lại…"
        AiRunPhase.CANCELLING -> "Đang dừng…"
        AiRunPhase.IDLE -> return
    }
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { contentDescription = label }
    )
}

@Composable
private fun AiUiBlockCard(
    block: AiUiBlockDto,
    confirmedDeviceId: String?,
    onSelectChoice: (selectionKind: String, selectionRef: String?, label: String, resourceId: String?) -> Unit,
    onSelectAddress: (addressId: String, label: String) -> Unit,
    onNavigateNative: (AiNativeDestination) -> Unit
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
                    if (!block.resourceId.isNullOrBlank()) {
                        Spacer(Modifier.height(HcSpacing.xs))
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
            val metaLine = listOfNotNull(block.subtitle, block.status).joinToString(" · ")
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
                    if (block.type == "order_card") {
                        Spacer(Modifier.height(HcSpacing.xs))
                        OutlinedButton(
                            onClick = { onNavigateNative(AiNativeDestination.ActivityOrders) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Xem đơn hàng của tôi")
                        }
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
                block.subtitle,
                block.endsOn?.let { "Hạn đến: $it" },
                block.dueOn?.let { "Hạn bảo dưỡng: $it" },
                block.cadenceMonths?.let { "Chu kỳ $it tháng" },
                block.scheduledStart?.let { "Lịch hẹn: $it" },
                block.status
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
    }
}
