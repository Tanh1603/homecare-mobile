package com.tanh.homecare_mobile.feature.customer.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.feature.customer.household.DeviceDto
import com.tanh.homecare_mobile.feature.customer.household.UserAddressDto
import java.text.NumberFormat
import java.util.Locale
import com.tanh.homecare_mobile.feature.customer.service_booking.AvailabilityPreviewDto
import com.tanh.homecare_mobile.feature.customer.service_booking.AvailabilityPreviewRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingTimeSlot
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateServiceRequestInput
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestDto
import com.tanh.homecare_mobile.feature.customer.service_booking.availableHourSlotsForDay
import com.tanh.homecare_mobile.feature.customer.service_booking.buildUpcomingBookingDays
import com.tanh.homecare_mobile.feature.customer.service_booking.computeCustomBookingWindow
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import java.util.UUID
import kotlinx.coroutines.launch

private fun formatInlineVnd(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
    return "${nf.format(amount)} đ"
}

private fun formatInspectionPolicyVi(policy: String?): String? = when (policy?.uppercase()) {
    "NO_FEE", "FREE" -> "Miễn phí khảo sát"
    "CREDIT_FULL", "DEDUCTED_FROM_TOTAL" -> "Khấu trừ 100% vào tổng chi phí khi thi công"
    "WAIVED_ON_PROCEED", "WAIVED_IF_ACCEPTED" -> "Miễn phí khảo sát khi đồng ý thi công"
    "NON_CREDITABLE" -> "Không khấu trừ vào chi phí thi công"
    null, "" -> null
    else -> policy
}

private fun formatBookingStatusVi(status: String?): String = when (status?.uppercase()) {
    "PENDING" -> "Chờ xác nhận"
    "OPEN" -> "Đang chờ báo giá"
    "QUOTED" -> "Đã có báo giá"
    "CONFIRMED" -> "Đã xác nhận"
    "PLANNED" -> "Đã lên lịch"
    "OFFERED" -> "Đang điều phối KTV"
    "COMMITTED" -> "KTV đã nhận ca"
    "EN_ROUTE" -> "KTV đang di chuyển"
    "ARRIVED" -> "KTV đã đến nơi"
    "IN_PROGRESS" -> "Đang thực hiện"
    "WAITING_FOR_PARTS" -> "Chờ linh kiện"
    "COMPLETED_PENDING_ACCEPTANCE" -> "Chờ nghiệm thu"
    "ACCEPTED" -> "Đã nghiệm thu"
    "COMPLETED" -> "Hoàn tất"
    "CANCELLED" -> "Đã hủy"
    else -> status ?: "Chờ xác nhận"
}

private fun inferPresetFromPrompt(prompt: String?): BookingTimeSlot {
    val lower = (prompt ?: "").lowercase()
    return when {
        lower.contains("chiều mai") || lower.contains("chieu mai") -> BookingTimeSlot.TOMORROW_AFTERNOON
        lower.contains("sáng mai") || lower.contains("sang mai") -> BookingTimeSlot.TOMORROW_MORNING
        lower.contains("ngay") || lower.contains("gấp") || lower.contains("hôm nay") -> BookingTimeSlot.NEXT_TWO_HOURS
        else -> BookingTimeSlot.TOMORROW_MORNING
    }
}

@Composable
fun AiInlineServiceDetailCard(
    serviceId: String,
    bookingRepository: BookingRepository,
    onCollapse: () -> Unit,
    onStartBooking: () -> Unit,
    onOpenFullPage: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var detail by remember(serviceId) { mutableStateOf<ServiceOfferingDto?>(null) }
    var loading by remember(serviceId) { mutableStateOf(true) }
    var errorMsg by remember(serviceId) { mutableStateOf<String?>(null) }

    LaunchedEffect(serviceId) {
        loading = true
        errorMsg = null
        bookingRepository.getService(serviceId)
            .onSuccess { detail = it }
            .onFailure { errorMsg = it.message ?: "Không tải được chi tiết dịch vụ." }
        loading = false
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.md),
        color = scheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
        ) {
            Text(
                text = "Chi tiết dịch vụ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface
            )
            when {
                loading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                errorMsg != null -> Text(errorMsg!!, color = scheme.error, style = MaterialTheme.typography.bodySmall)
                detail != null -> {
                    val svc = detail!!
                    val desc = svc.description?.takeIf { it.isNotBlank() } ?: svc.shortDescription
                    if (!desc.isNullOrBlank()) {
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    svc.basePrice?.let {
                        Text(
                            text = "Giá dự kiến: ${formatInlineVnd(it)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary
                        )
                    }
                    Text(
                        text = "Thời lượng dự kiến: ${svc.estimatedDurationMinutes} phút",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    formatInspectionPolicyVi(svc.inspectionFeePolicy)?.let {
                        Text("Khảo sát: $it", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    if (svc.workmanshipDurationDays > 0) {
                        Text(
                            "Bảo hành tay nghề: ${svc.workmanshipDurationDays} ngày",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (svc.coverageAreas.isNotEmpty()) {
                        val activeCount = svc.coverageAreas.count { it.active }
                        if (activeCount > 0) {
                            Text(
                                "Phạm vi phục vụ: $activeCount khu vực đang hoạt động",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onCollapse) { Text("Thu gọn") }
                Button(onClick = onStartBooking) { Text("Đặt lịch ngay") }
                TextButton(onClick = onOpenFullPage) { Text("Trang đầy đủ") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiInlineBookingFormCard(
    cardKey: String,
    serviceId: String,
    initialDeviceId: String?,
    initialPrompt: String?,
    bookingRepository: BookingRepository,
    savedAddresses: List<UserAddressDto>,
    availableDevices: List<DeviceDto>,
    onCancel: () -> Unit,
    onSuccess: (AiInChatBookingResult) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val nowMillis = remember(cardKey) { System.currentTimeMillis() }
    val idempotencyKey = rememberSaveable(cardKey) { UUID.randomUUID().toString() }

    var service by remember(serviceId) { mutableStateOf<ServiceOfferingDto?>(null) }
    var loadingService by remember(serviceId) { mutableStateOf(true) }
    var selectedAddressId by rememberSaveable(cardKey) {
        mutableStateOf(savedAddresses.firstOrNull { it.defaultShipping }?.id ?: savedAddresses.firstOrNull()?.id.orEmpty())
    }
    var selectedDeviceId by rememberSaveable(cardKey) { mutableStateOf(initialDeviceId.orEmpty()) }
    var useCustomSlot by rememberSaveable(cardKey) { mutableStateOf(false) }
    var preset by rememberSaveable(cardKey) { mutableStateOf(inferPresetFromPrompt(initialPrompt)) }
    var customDayOffset by rememberSaveable(cardKey) { mutableIntStateOf(1) }
    var customSlotIndex by rememberSaveable(cardKey) { mutableIntStateOf(2) }
    var notes by rememberSaveable(cardKey) { mutableStateOf((initialPrompt ?: "").trim().take(500)) }

    var availability by remember(cardKey) { mutableStateOf<AvailabilityPreviewDto?>(null) }
    var checkingAvail by remember(cardKey) { mutableStateOf(false) }
    var submitting by remember(cardKey) { mutableStateOf(false) }
    var submitError by remember(cardKey) { mutableStateOf<String?>(null) }

    LaunchedEffect(savedAddresses) {
        if (selectedAddressId.isBlank() && savedAddresses.isNotEmpty()) {
            selectedAddressId = savedAddresses.firstOrNull { it.defaultShipping }?.id ?: savedAddresses.first().id
        }
    }

    LaunchedEffect(serviceId) {
        loadingService = true
        bookingRepository.getService(serviceId)
            .onSuccess { service = it }
            .onFailure { submitError = it.message ?: "Không tải được dịch vụ." }
        loadingService = false
    }

    val isQuoteRequired = service?.priceType?.equals("QUOTE_REQUIRED", ignoreCase = true) == true
    val durationMinutes = service?.estimatedDurationMinutes ?: 60
    val upcomingDays = remember(nowMillis) { buildUpcomingBookingDays(nowMillis, 6) }
    val customSlots = remember(nowMillis, customDayOffset, isQuoteRequired) {
        availableHourSlotsForDay(nowMillis, customDayOffset, isQuoteRequired)
    }
    val selectedWindow = remember(useCustomSlot, preset, customDayOffset, customSlotIndex, isQuoteRequired, durationMinutes, customSlots) {
        if (!useCustomSlot) {
            if (isQuoteRequired) preset.window(nowMillis) else preset.appointment(nowMillis, durationMinutes)
        } else {
            val slot = customSlots.getOrNull(customSlotIndex) ?: customSlots.firstOrNull()
            slot?.let { computeCustomBookingWindow(nowMillis, customDayOffset, it, isQuoteRequired, durationMinutes) }
        }
    }

    LaunchedEffect(serviceId, selectedAddressId, selectedDeviceId, selectedWindow?.start, selectedWindow?.end) {
        if (selectedAddressId.isBlank() || selectedWindow == null) return@LaunchedEffect
        checkingAvail = true
        bookingRepository.previewAvailability(
            AvailabilityPreviewRequest(
                serviceId = serviceId,
                serviceAddressId = selectedAddressId,
                deviceId = selectedDeviceId.takeIf { it.isNotBlank() },
                preferredStart = selectedWindow.start,
                preferredEnd = selectedWindow.end
            )
        ).onSuccess { availability = it }
            .onFailure { availability = null }
        checkingAvail = false
    }

    val isAvailable = availability == null ||
        availability!!.status.equals("AVAILABLE", ignoreCase = true) ||
        availability!!.status.equals("OK", ignoreCase = true)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.md),
        color = scheme.surface,
        border = BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isQuoteRequired) "Thông tin yêu cầu báo giá" else "Thông tin đặt lịch",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
            }

            if (loadingService) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else if (service != null) {
                val svc = service!!
                Text(
                    text = buildString {
                        append(svc.name)
                        svc.providerName?.let { append(" · $it") }
                        svc.basePrice?.let { append(" · ${formatInlineVnd(it)}") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface
                )

                // Address selection
                Text("Địa chỉ thực hiện", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                if (savedAddresses.isEmpty()) {
                    Text(
                        "Chưa có địa chỉ đã lưu. Vui lòng thêm địa chỉ trong sổ địa chỉ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        savedAddresses.take(4).forEach { addr ->
                            FilterChip(
                                selected = selectedAddressId == addr.id,
                                onClick = { selectedAddressId = addr.id },
                                label = { Text(addr.label.ifBlank { addr.addressLine }.take(28), maxLines = 1) }
                            )
                        }
                    }
                }

                // Optional device selection
                if (availableDevices.isNotEmpty()) {
                    Text("Thiết bị (không bắt buộc)", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        FilterChip(
                            selected = selectedDeviceId.isBlank(),
                            onClick = { selectedDeviceId = "" },
                            label = { Text("Không chọn") }
                        )
                        availableDevices.take(4).forEach { dev ->
                            FilterChip(
                                selected = selectedDeviceId == dev.id,
                                onClick = { selectedDeviceId = dev.id },
                                label = { Text((dev.name ?: dev.model ?: dev.deviceType ?: "Thiết bị").take(24), maxLines = 1) }
                            )
                        }
                    }
                }

                // Time slot selection
                Text("Ngày & khung giờ", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    BookingTimeSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = !useCustomSlot && preset == slot,
                            onClick = {
                                useCustomSlot = false
                                preset = slot
                            },
                            label = { Text(slot.label) }
                        )
                    }
                    FilterChip(
                        selected = useCustomSlot,
                        onClick = { useCustomSlot = true },
                        label = { Text("Chọn giờ khác") }
                    )
                }

                if (useCustomSlot) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        upcomingDays.forEach { day ->
                            FilterChip(
                                selected = customDayOffset == day.dayOffset,
                                onClick = {
                                    customDayOffset = day.dayOffset
                                    customSlotIndex = 0
                                },
                                label = { Text(day.label) }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        customSlots.take(12).forEachIndexed { idx, hSlot ->
                            FilterChip(
                                selected = customSlotIndex == idx,
                                onClick = { customSlotIndex = idx },
                                label = { Text(hSlot.label) }
                            )
                        }
                    }
                }

                // Availability status
                if (checkingAvail) {
                    Text("Đang kiểm tra khung giờ trống...", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                } else if (availability != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        Icon(
                            imageVector = if (isAvailable) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (isAvailable) scheme.primary else scheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isAvailable) {
                                "Khung giờ khả dụng, sẵn sàng tiếp nhận."
                            } else {
                                availability?.messages?.firstOrNull() ?: "Khung giờ hoặc khu vực này hiện chưa khả dụng."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isAvailable) scheme.primary else scheme.error
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("Ghi chú tình trạng") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                submitError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.error)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onCancel, enabled = !submitting) {
                        Text("Hủy")
                    }
                    Spacer(Modifier.size(HcSpacing.sm))
                    Button(
                        enabled = !submitting && selectedAddressId.isNotBlank() && selectedWindow != null && isAvailable,
                        onClick = {
                            val win = selectedWindow ?: return@Button
                            submitting = true
                            submitError = null
                            scope.launch {
                                if (isQuoteRequired) {
                                    bookingRepository.createServiceRequest(
                                        CreateServiceRequestInput(
                                            requestType = "DIAGNOSTIC_QUOTE",
                                            serviceCategory = svc.category,
                                            serviceOfferingId = svc.id,
                                            priceType = svc.priceType ?: "QUOTE_REQUIRED",
                                            requiresOnsiteSurvey = true,
                                            inspectionFee = svc.inspectionFee ?: 0L,
                                            inspectionFeePolicy = svc.inspectionFeePolicy,
                                            deviceId = selectedDeviceId.takeIf { it.isNotBlank() },
                                            preferredProviderId = svc.providerId,
                                            preferredStart = win.start,
                                            preferredEnd = win.end,
                                            serviceAddressId = selectedAddressId,
                                            issueDescription = notes.trim().takeIf { it.isNotBlank() }
                                        ),
                                        idempotencyKey = idempotencyKey
                                    ).onSuccess { req ->
                                        onSuccess(
                                            AiInChatBookingResult(
                                                id = req.id,
                                                cardKey = cardKey,
                                                isQuoteRequest = true,
                                                title = svc.name,
                                                status = req.status
                                            )
                                        )
                                    }.onFailure { err ->
                                        submitError = err.message ?: "Không thể gửi yêu cầu báo giá."
                                    }
                                } else {
                                    bookingRepository.createBooking(
                                        CreateBookingRequest(
                                            serviceId = svc.id,
                                            deviceId = selectedDeviceId.takeIf { it.isNotBlank() },
                                            preferredStart = win.start,
                                            preferredEnd = win.end,
                                            serviceAddressId = selectedAddressId,
                                            notes = notes.trim().takeIf { it.isNotBlank() },
                                            clientRequestId = idempotencyKey
                                        ),
                                        idempotencyKey = idempotencyKey
                                    ).onSuccess { bk ->
                                        onSuccess(
                                            AiInChatBookingResult(
                                                id = bk.id,
                                                cardKey = cardKey,
                                                isQuoteRequest = false,
                                                title = svc.name,
                                                status = bk.status
                                            )
                                        )
                                    }.onFailure { err ->
                                        submitError = err.message ?: "Không thể tạo lịch hẹn."
                                    }
                                }
                                submitting = false
                            }
                        }
                    ) {
                        if (submitting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = scheme.onPrimary)
                        } else {
                            Text(if (isQuoteRequired) "Xác nhận gửi yêu cầu" else "Xác nhận đặt lịch")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiInlineBookingResultCard(
    result: AiInChatBookingResult,
    bookingRepository: BookingRepository?,
    onOpenFullPage: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var trackingOpen by rememberSaveable(result.id) { mutableStateOf(false) }
    var liveBooking by remember(result.id) { mutableStateOf<BookingDto?>(null) }
    var liveRequest by remember(result.id) { mutableStateOf<ServiceRequestDto?>(null) }
    var refreshing by remember(result.id) { mutableStateOf(false) }

    fun refreshTracking() {
        val repo = bookingRepository ?: return
        refreshing = true
        scope.launch {
            if (result.isQuoteRequest) {
                repo.getServiceRequest(result.id).onSuccess { liveRequest = it }
            } else {
                repo.getBooking(result.id).onSuccess { liveBooking = it }
            }
            refreshing = false
        }
    }

    LaunchedEffect(trackingOpen) {
        if (trackingOpen && liveBooking == null && liveRequest == null) {
            refreshTracking()
        }
    }

    val currentStatus = liveBooking?.status ?: liveRequest?.status ?: result.status

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.md),
        color = scheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = if (result.isQuoteRequest) "Đã gửi yêu cầu khảo sát & báo giá" else "Đặt lịch dịch vụ thành công",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary
                )
            }
            Text(result.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = "Mã: ${result.id.take(8).uppercase()} · Trạng thái: ${formatBookingStatusVi(currentStatus)}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )

            if (trackingOpen) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(HcRadius.sm),
                    color = scheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(HcSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Trạng thái trực tiếp", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { refreshTracking() }, enabled = !refreshing) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("Làm mới")
                            }
                        }
                        Text("Trạng thái: ${formatBookingStatusVi(currentStatus)}", style = MaterialTheme.typography.bodySmall)
                        liveBooking?.address?.takeIf { it.isNotBlank() }?.let {
                            Text("Địa chỉ: $it", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        liveBooking?.assignedTechnicianName?.takeIf { it.isNotBlank() }?.let {
                            Text("Kỹ thuật viên: $it", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        TextButton(onClick = onOpenFullPage) {
                            Text("Mở trang đầy đủ")
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                OutlinedButton(onClick = { trackingOpen = !trackingOpen }) {
                    Text(if (trackingOpen) "Ẩn theo dõi" else "Theo dõi lịch hẹn")
                }
            }
        }
    }
}
