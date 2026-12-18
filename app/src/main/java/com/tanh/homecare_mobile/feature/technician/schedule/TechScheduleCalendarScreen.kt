package com.tanh.homecare_mobile.feature.technician.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.technician.CalendarDayDto
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.feature.technician.CalendarSlotDto
import com.tanh.homecare_mobile.feature.technician.ScheduleChangeRequestDto
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechScheduleCalendarScreen(
    viewModel: TechnicianScheduleViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showRequestSheet by remember { mutableStateOf(false) }

    LifecycleResumeEffect(viewModel) {
        viewModel.loadCurrentWeek()
        viewModel.loadMyRequests()
        onPauseOrDispose {}
    }

    LaunchedEffect(uiState.errorMessage, uiState.successMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val selectedDayData: CalendarDayDto? = uiState.selectedDayData

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Read-only Organization-managed banner + Week Strip
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(HcSpacing.md),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(HcSpacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Apartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Lịch do tổ chức phân công",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Thay đổi cần quản lý duyệt.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = {
                            viewModel.loadCurrentWeek()
                            viewModel.loadMyRequests()
                        }) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Làm mới",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(HcSpacing.sm))

                    // Week navigation bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.previousWeek() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Tuần trước"
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ScheduleDateHelper.formatWeekRangeHeader(uiState.weekStartDate),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            TextButton(onClick = { viewModel.jumpToToday() }) {
                                Text(
                                    text = "Hôm nay",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.nextWeek() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Tuần sau"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(HcSpacing.xs))

                    // 7-day strip with real dates + shift indicators
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        uiState.weekDates.forEach { isoDate ->
                            val isSelected = uiState.selectedDate == isoDate
                            val dayInfo = uiState.daysByDate[isoDate]
                            val hasShift = dayInfo?.dayStatus == "WORKING" || dayInfo?.dayStatus == "BOOKED"
                            val isOff = dayInfo?.dayStatus == "OFF"
                            val dotColor = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                hasShift -> MaterialTheme.hcSemanticColors.success
                                isOff -> MaterialTheme.hcSemanticColors.warning
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { viewModel.selectDate(isoDate) }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = ScheduleDateHelper.shortDowLabel(isoDate),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ScheduleDateHelper.dayNumber(isoDate),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = uiState.isLoading,
                onRefresh = {
                    viewModel.loadCurrentWeek()
                    viewModel.loadMyRequests()
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = HcSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                ) {
                    item {
                        Text(
                            text = ScheduleDateHelper.fullVietnameseDate(uiState.selectedDate),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = HcSpacing.xs)
                        )
                    }

                    val scheduleNow = ScheduleDateHelper.currentScheduleTime()
                    val isPastSlot: (CalendarSlotDto) -> Boolean = { slot ->
                        uiState.selectedDate < scheduleNow.first ||
                            (uiState.selectedDate == scheduleNow.first && slot.localEndTime.take(5) <= scheduleNow.second)
                    }
                    val appliedException = when (selectedDayData?.exceptionType) {
                        "CUSTOM_HOURS" -> "Đã đổi giờ ca"
                        "EXTRA_HOURS" -> "Đã thêm giờ"
                        "UNAVAILABLE" -> "Có ngoại lệ nghỉ"
                        else -> null
                    }
                    if (appliedException != null) {
                        item {
                            val reason = selectedDayData?.exceptionReason?.takeIf { it.isNotBlank() }
                            Text(
                                text = listOfNotNull(appliedException, reason).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (appliedException != null && selectedDayData?.slots?.any(isPastSlot) == true) {
                        item {
                            Text(
                                text = stringResource(R.string.schedule_exception_history),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (uiState.isLoading && uiState.daysByDate.isEmpty()) {
                        item {
                            HcListSkeleton(itemCount = 2, itemHeight = 96.dp)
                        }
                    } else if (selectedDayData == null || selectedDayData.slots.isEmpty()) {
                        item {
                            if (selectedDayData?.dayStatus == "OFF") {
                                HcEmptyState(
                                    icon = Icons.Default.EventBusy,
                                    title = "Ngày nghỉ",
                                    description = ""
                                )
                            } else {
                                HcEmptyState(
                                    icon = Icons.Default.CalendarMonth,
                                    title = "Chưa có ca làm việc",
                                    description = ""
                                )
                            }
                        }
                    } else {
                        if (selectedDayData.bookingCount > 0) {
                            item {
                                Text(stringResource(R.string.schedule_booking_count, selectedDayData.bookingCount))
                            }
                        }
                        items(
                            selectedDayData.slots,
                            key = { it.windowId ?: "${it.startsAt}-${it.endsAt}" }
                        ) { slot ->
                            ReadOnlyShiftCard(
                                slot = slot,
                                isPast = isPastSlot(slot)
                            )
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRequestSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(HcSpacing.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EditCalendar,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Yêu cầu điều chỉnh lịch",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Gửi yêu cầu nghỉ phép hoặc đổi ca đến quản lý tổ chức",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (uiState.scheduleRequests.isNotEmpty()) {
                        item {
                            Text(
                                text = "Yêu cầu đã gửi (${uiState.scheduleRequests.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = HcSpacing.sm)
                            )
                        }
                        items(uiState.scheduleRequests.take(5), key = { it.id }) { req ->
                            ScheduleRequestStatusCard(
                                request = req,
                                onCancel = { viewModel.cancelScheduleRequest(req.id) }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(32.dp)) }
                }
            }
        }
    }

    if (showRequestSheet) {
        ScheduleChangeRequestSheet(
            initialDate = uiState.selectedDate,
            isSubmitting = uiState.isSubmittingRequest,
            onDismiss = { showRequestSheet = false },
            onSubmit = { type, fromDate, toDate, startTime, endTime, reason ->
                viewModel.submitScheduleRequest(
                    requestType = type,
                    fromDate = fromDate,
                    toDate = toDate,
                    startTime = startTime,
                    endTime = endTime,
                    reason = reason
                ) {
                    showRequestSheet = false
                }
            }
        )
    }
}

@Composable
private fun ScheduleRequestStatusCard(
    request: ScheduleChangeRequestDto,
    onCancel: () -> Unit
) {
    val typeLabel = when (request.requestType) {
        "LEAVE" -> "Xin nghỉ phép"
        "SHIFT_CHANGE" -> "Đổi giờ ca"
        "EXTRA_HOURS" -> "Đăng ký thêm giờ"
        else -> request.requestType
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = typeLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                HcStatusBadge(status = request.status, domain = com.tanh.homecare_mobile.ui.theme.StatusDomain.SCHEDULE)
            }
            Text(
                text = if (request.fromDate == request.toDate) request.fromDate else "${request.fromDate} → ${request.toDate}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!request.requestedStartTime.isNullOrBlank() && !request.requestedEndTime.isNullOrBlank()) {
                Text(
                    text = "Khung giờ đề xuất: ${request.requestedStartTime.take(5)} – ${request.requestedEndTime.take(5)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (!request.reviewNote.isNullOrBlank()) {
                Text(
                    text = "Phản hồi quản lý: ${request.reviewNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (request.status == "PENDING") {
                TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
                    Text("Hủy yêu cầu", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleChangeRequestSheet(
    initialDate: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String?, String?, String?, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var requestType by remember { mutableStateOf("LEAVE") }
    var fromDate by remember { mutableStateOf(initialDate) }
    var toDate by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("08:00") }
    var endTime by remember { mutableStateOf("17:00") }
    var reason by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var activeDateTarget by remember { mutableStateOf<String?>(null) } // "FROM" | "TO"
    var activeTimeTarget by remember { mutableStateOf<String?>(null) } // "START" | "END"

    val isoDateRegex = remember { Regex("^\\d{4}-\\d{2}-\\d{2}$") }
    val isoTimeRegex = remember { Regex("^([01]\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?$") }

    if (activeDateTarget != null) {
        val currentIso = if (activeDateTarget == "FROM") fromDate else toDate.ifBlank { fromDate }
        val initialMillis = remember(activeDateTarget, currentIso) {
            isoDateToUtcMillis(currentIso)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedIso = utcMillisToIsoDate(millis)
                            if (activeDateTarget == "FROM") {
                                fromDate = pickedIso
                                if (toDate.isNotBlank() && toDate < pickedIso) {
                                    toDate = pickedIso
                                }
                            } else {
                                toDate = pickedIso
                            }
                        }
                        activeDateTarget = null
                    }
                ) {
                    Text("Chọn")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDateTarget = null }) {
                    Text("Hủy")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (activeTimeTarget != null) {
        val currentHm = parseHourMinute(if (activeTimeTarget == "START") startTime else endTime)
        val timePickerState = rememberTimePickerState(
            initialHour = currentHm.first,
            initialMinute = currentHm.second,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { activeTimeTarget = null },
            title = {
                Text(if (activeTimeTarget == "START") "Chọn giờ bắt đầu" else "Chọn giờ kết thúc")
            },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val formatted = String.format(
                            Locale.US,
                            "%02d:%02d",
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        if (activeTimeTarget == "START") startTime = formatted else endTime = formatted
                        activeTimeTarget = null
                    }
                ) {
                    Text("Xong")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTimeTarget = null }) {
                    Text("Hủy")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HcSpacing.lg, vertical = HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Gửi yêu cầu điều chỉnh lịch",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = requestType == "LEAVE",
                    onClick = { requestType = "LEAVE" },
                    label = { Text("Nghỉ phép") }
                )
                FilterChip(
                    selected = requestType == "SHIFT_CHANGE",
                    onClick = { requestType = "SHIFT_CHANGE" },
                    label = { Text("Đổi giờ ca") }
                )
                FilterChip(
                    selected = requestType == "EXTRA_HOURS",
                    onClick = { requestType = "EXTRA_HOURS" },
                    label = { Text("Thêm giờ") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SchedulePickerButton(
                    label = "Từ ngày",
                    value = fromDate,
                    icon = Icons.Default.CalendarMonth,
                    onClick = { activeDateTarget = "FROM" },
                    modifier = Modifier.weight(1f)
                )
                SchedulePickerButton(
                    label = "Đến ngày",
                    value = toDate.ifBlank { "Cùng ngày" },
                    icon = Icons.Default.CalendarMonth,
                    onClick = { activeDateTarget = "TO" },
                    modifier = Modifier.weight(1f)
                )
            }

            if (requestType != "LEAVE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SchedulePickerButton(
                        label = "Giờ bắt đầu",
                        value = startTime,
                        icon = Icons.Default.Schedule,
                        onClick = { activeTimeTarget = "START" },
                        modifier = Modifier.weight(1f)
                    )
                    SchedulePickerButton(
                        label = "Giờ kết thúc",
                        value = endTime,
                        icon = Icons.Default.Schedule,
                        onClick = { activeTimeTarget = "END" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HcTextField(
                value = reason,
                onValueChange = { reason = it },
                label = "Lý do gửi quản lý",
                placeholder = "Nhập lý do ngắn gọn...",
                modifier = Modifier.fillMaxWidth()
            )

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            HcPrimaryButton(
                text = "Gửi yêu cầu",
                isLoading = isSubmitting,
                onClick = {
                    val trimmedFrom = fromDate.trim()
                    val trimmedTo = toDate.trim().ifBlank { trimmedFrom }
                    val trimmedStart = startTime.trim().let { if (it.length == 5) "$it:00" else it }
                    val trimmedEnd = endTime.trim().let { if (it.length == 5) "$it:00" else it }
                    val needsTimes = requestType != "LEAVE"

                    when {
                        !isoDateRegex.matches(trimmedFrom) -> {
                            validationError = "Ngày bắt đầu phải đúng định dạng YYYY-MM-DD (ví dụ 2026-12-28)."
                        }
                        !isoDateRegex.matches(trimmedTo) -> {
                            validationError = "Ngày kết thúc phải đúng định dạng YYYY-MM-DD (ví dụ 2026-12-28)."
                        }
                        trimmedFrom < ScheduleDateHelper.todayIso() -> {
                            validationError = "Chọn từ hôm nay trở đi."
                        }
                        trimmedTo < trimmedFrom -> {
                            validationError = "Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu."
                        }
                        needsTimes && (!isoTimeRegex.matches(trimmedStart) || !isoTimeRegex.matches(trimmedEnd)) -> {
                            validationError = "Giờ bắt đầu/kết thúc phải đúng định dạng HH:mm (ví dụ 08:00)."
                        }
                        needsTimes && trimmedEnd <= trimmedStart -> {
                            validationError = "Giờ kết thúc phải sau giờ bắt đầu."
                        }
                        else -> {
                            validationError = null
                            onSubmit(
                                requestType,
                                trimmedFrom,
                                trimmedTo,
                                if (needsTimes) trimmedStart else null,
                                if (needsTimes) trimmedEnd else null,
                                reason
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(HcSpacing.lg))
        }
    }
}

@Composable
private fun SchedulePickerButton(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun isoDateToUtcMillis(iso: String): Long? = runCatching {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    fmt.parse(iso.trim())?.time
}.getOrNull()

private fun utcMillisToIsoDate(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(millis)
}

private fun parseHourMinute(raw: String): Pair<Int, Int> {
    val parts = raw.trim().split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    return hour to minute
}

@Composable
private fun ReadOnlyShiftCard(
    slot: CalendarSlotDto,
    isPast: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.hcSemanticColors.success,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(when {
                            isPast -> R.string.schedule_past_window
                            slot.projected -> R.string.schedule_planned_window
                            else -> R.string.schedule_work_window
                        }),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!isPast && !slot.projected) {
                    HcStatusBadge(status = slot.status)
                }
            }

            Text(
                text = "${slot.localStartTime} – ${slot.localEndTime}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
