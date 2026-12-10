package com.tanh.homecare_mobile.feature.customer.household

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import com.tanh.homecare_mobile.ui.components.HcErrorView
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.HcTypography
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Modifier.ApplianceDetailScreen(
    deviceId: String,
    viewModel: HouseholdViewModel,
    onBackClick: () -> Unit,
    onClaimWarrantyClick: (deviceId: String, warrantyId: String) -> Unit,
    onBookMaintenanceClick: (deviceId: String) -> Unit,
    onBuyCompatiblePartClick: (
        product: ProductDto,
        deviceId: String
    ) -> Unit = { _, _ -> }
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTabIndex by rememberSaveable(deviceId) { mutableIntStateOf(0) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showEditDeviceSheet by remember { mutableStateOf(false) }
    var showAddCareRecordSheet by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<MaintenanceScheduleDto?>(null) }
    var showCreateScheduleSheet by remember { mutableStateOf(false) }
    var completingScheduleId by rememberSaveable(deviceId) { mutableStateOf<String?>(null) }
    var completionMode by rememberSaveable(deviceId) { mutableStateOf("SELF_REPORTED") }
    var completionBookingId by rememberSaveable(deviceId) { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(deviceId) {
        showRemoveDialog = false
        showOverflowMenu = false
        showEditDeviceSheet = false
        showAddCareRecordSheet = false
        editingSchedule = null
        showCreateScheduleSheet = false
        completingScheduleId = null
        completionBookingId = null
        viewModel.loadDeviceDetail(deviceId)
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    val rawDevice = uiState.selectedDevice
    val matchesRouteDevice = rawDevice != null &&
        rawDevice.id == deviceId &&
        uiState.activeDeviceId == deviceId
    val device = if (matchesRouteDevice) rawDevice else null
    val warranties = if (matchesRouteDevice) uiState.warranties else emptyList()
    val careRecords = if (matchesRouteDevice) uiState.careRecords else emptyList()
    val schedules = if (matchesRouteDevice) uiState.maintenanceSchedules else emptyList()
    val lifecycle = if (matchesRouteDevice) uiState.lifecycle else null
    val compatibleParts = if (matchesRouteDevice) uiState.compatibleParts else emptyList()

    if (showRemoveDialog && device != null && !device.isArchived) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = { Text("Lưu trữ hoặc xóa thiết bị?") },
            text = {
                Text(
                    "Nếu thiết bị đã có lịch đặt, nhật ký chăm sóc hoặc bảo hành, HomeCare sẽ chuyển sang trạng thái Đã lưu trữ (chỉ đọc) để giữ nguyên lịch sử. Nếu thiết bị chưa có lịch sử, thiết bị sẽ được xóa hẳn."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveDialog = false
                    viewModel.removeDevice(device.id) { outcome ->
                        if (outcome.equals("DELETED", ignoreCase = true)) {
                            onBackClick()
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Đã chuyển thiết bị sang Đã lưu trữ (lịch sử được giữ nguyên).")
                            }
                        }
                    }
                }) {
                    Text("Xác nhận", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    if (showEditDeviceSheet && device != null && !device.isArchived) {
        EditDeviceBottomSheet(
            device = device,
            isSubmitting = uiState.isSavingDeviceDetail,
            onDismiss = { showEditDeviceSheet = false },
            onConfirm = { req ->
                viewModel.updateDevice(device.id, req) {
                    showEditDeviceSheet = false
                    scope.launch { snackbarHostState.showSnackbar("Đã cập nhật thông tin thiết bị.") }
                }
            }
        )
    }

    if (showAddCareRecordSheet && device != null && !device.isArchived) {
        AddManualCareRecordBottomSheet(
            isSubmitting = uiState.isSavingDeviceDetail,
            onDismiss = { showAddCareRecordSheet = false },
            onConfirm = { kind, title, notes ->
                viewModel.createManualCareRecord(device.id, kind, title, notes) {
                    showAddCareRecordSheet = false
                    scope.launch { snackbarHostState.showSnackbar("Đã thêm ghi chú chăm sóc.") }
                }
            }
        )
    }

    if ((showCreateScheduleSheet || editingSchedule != null) && device != null && !device.isArchived) {
        MaintenanceScheduleEditorBottomSheet(
            existing = editingSchedule,
            isSubmitting = uiState.isSavingDeviceDetail,
            onDismiss = {
                showCreateScheduleSheet = false
                editingSchedule = null
            },
            onConfirm = { title, cadenceMonths, dueOn, reminderLeadTimeDays ->
                val targetId = editingSchedule?.id
                viewModel.saveMaintenanceSchedule(
                    device.id, targetId, title, cadenceMonths, dueOn, reminderLeadTimeDays
                ) {
                    showCreateScheduleSheet = false
                    editingSchedule = null
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (targetId == null) "Đã tạo lịch bảo dưỡng mới." else "Đã cập nhật chu kỳ bảo dưỡng."
                        )
                    }
                }
            }
        )
    }

    val completingSchedule = if (matchesRouteDevice) {
        schedules.firstOrNull { it.id == completingScheduleId }
    } else null
    if (completingSchedule != null && device != null && !device.isArchived) {
        val selectCompletionMode: (String) -> Unit = { mode ->
            completionMode = mode
            completionBookingId = null
        }
        AlertDialog(
            onDismissRequest = { if (!uiState.isCompletingMaintenance) completingScheduleId = null },
            title = { Text("Xác nhận hoàn tất kỳ bảo dưỡng") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                    Text(
                        "Lịch: ${completingSchedule.title} · kỳ đến hạn ${formatIsoDateVi(completingSchedule.dueOn) ?: completingSchedule.dueOn ?: "---"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Tự báo chỉ cập nhật lịch sử và lịch tiếp theo; không xác nhận rằng kỹ thuật viên đã thực hiện dịch vụ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectCompletionMode("SELF_REPORTED") },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = completionMode == "SELF_REPORTED",
                            onClick = { selectCompletionMode("SELF_REPORTED") }
                        )
                        Text("Tôi tự báo đã bảo dưỡng", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectCompletionMode("BOOKING_VERIFIED") },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = completionMode == "BOOKING_VERIFIED",
                            onClick = { selectCompletionMode("BOOKING_VERIFIED") }
                        )
                        Text("Dùng Booking đã nghiệm thu", style = MaterialTheme.typography.bodyMedium)
                    }
                    val isSelfReported = completionMode == "SELF_REPORTED"
                    if (isSelfReported) {
                        Text(
                            "Có thể liên kết Booking chưa nghiệm thu (không bắt buộc).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { completionBookingId = null },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = completionBookingId == null,
                                onClick = { completionBookingId = null }
                            )
                            Text("Không liên kết Booking", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    val visibleBookings = uiState.completionBookings.filter {
                        val isAccepted = it.status.equals("ACCEPTED", ignoreCase = true)
                        if (isSelfReported) !isAccepted else isAccepted
                    }
                    when {
                        uiState.isLoadingCompletionBookings -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        uiState.completionBookingsError != null -> Column {
                            Text(
                                uiState.completionBookingsError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            TextButton(onClick = { viewModel.loadCompletionBookingsForDevice(deviceId) }) {
                                Text("Tải lại danh sách Booking")
                            }
                        }
                        visibleBookings.isEmpty() -> Text(
                            text = if (isSelfReported) {
                                "Không có Booking chưa nghiệm thu cho thiết bị này."
                            } else {
                                "Không có Booking đã nghiệm thu cho thiết bị này."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        else -> LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                        ) {
                            items(visibleBookings, key = { it.id }) { booking ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { completionBookingId = booking.id },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = completionBookingId == booking.id,
                                        onClick = { completionBookingId = booking.id }
                                    )
                                    Column {
                                        Text(
                                            booking.serviceName ?: "Dịch vụ",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        val details = if (isSelfReported) {
                                            "${booking.id.take(8)} · ${booking.statusVi}"
                                        } else {
                                            booking.id.take(8)
                                        }
                                        Text(
                                            details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !uiState.isCompletingMaintenance && !completingSchedule.dueOn.isNullOrBlank()
                        && (completionMode == "SELF_REPORTED" || completionBookingId != null),
                    onClick = {
                        viewModel.completeMaintenanceSchedule(
                            deviceId = deviceId,
                            scheduleId = completingSchedule.id,
                            occurrenceDueOn = completingSchedule.dueOn.orEmpty(),
                            mode = completionMode,
                            bookingId = completionBookingId
                        ) {
                            completingScheduleId = null
                            completionBookingId = null
                            scope.launch { snackbarHostState.showSnackbar("Đã cập nhật lịch sử bảo dưỡng.") }
                        }
                    }
                ) {
                    if (uiState.isCompletingMaintenance) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Xác nhận")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isCompletingMaintenance,
                    onClick = { completingScheduleId = null }
                ) { Text("Để sau") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = device?.name ?: "Chi tiết thiết bị",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    if (device != null && !device.isArchived) {
                        IconButton(onClick = { showEditDeviceSheet = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Chỉnh sửa thiết bị")
                        }
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Tùy chọn thiết bị")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Lưu trữ / Xóa thiết bị") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Archive, contentDescription = null)
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showRemoveDialog = true
                                    }
                                )
                            }
                        }
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = this
    ) { paddingValues ->
        val scheme = MaterialTheme.colorScheme
        when {
            !matchesRouteDevice && uiState.deviceDetailError != null && !uiState.isLoadingDeviceDetail -> {
                HcErrorView(
                    message = uiState.deviceDetailError.orEmpty(),
                    onRetry = { viewModel.loadDeviceDetail(deviceId) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                )
            }

            !matchesRouteDevice -> {
                HcDetailSkeleton(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                )
            }

            else -> {
                val safeDevice = device!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scheme.background)
                        .padding(paddingValues)
                ) {
                    if (uiState.deviceDetailError != null) {
                        DetailInlineErrorBanner(
                            message = uiState.deviceDetailError.orEmpty(),
                            onRetry = { viewModel.loadDeviceDetail(deviceId) }
                        )
                    }

                    // Device header summary card
                    Surface(
                        color = scheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Card(
                                shape = RoundedCornerShape(HcRadius.lg),
                                colors = CardDefaults.cardColors(containerColor = scheme.surface),
                                border = BorderStroke(1.dp, scheme.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = HcSpacing.base, vertical = HcSpacing.md)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(HcSpacing.base),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(HcRadius.md))
                                            .background(
                                                if (safeDevice.isArchived) scheme.surfaceVariant
                                                else scheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = deviceCategoryIcon(safeDevice.deviceType),
                                            contentDescription = null,
                                            tint = if (safeDevice.isArchived) scheme.onSurfaceVariant else scheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Spacer(Modifier.width(HcSpacing.md))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                                    ) {
                                        Text(
                                            text = safeDevice.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = scheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val modelSuffix = safeDevice.model?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                                        Text(
                                            text = "${safeDevice.displayTypeVi} · ${safeDevice.brand}$modelSuffix",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        HcStatusBadge(status = safeDevice.status)
                                    }
                                }
                            }

                            if (safeDevice.isArchived) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(scheme.surfaceVariant)
                                        .padding(horizontal = HcSpacing.base, vertical = HcSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(HcSpacing.sm))
                                    Text(
                                        text = "Thiết bị đã lưu trữ (chỉ đọc). Lịch sử chăm sóc và bảo hành được giữ nguyên, không thể chỉnh sửa hoặc đặt lịch mới.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }

                            val tabs = listOf("Thông tin", "Bảo hành", "Nhật ký", "Định kỳ")
                            PrimaryScrollableTabRow(
                                selectedTabIndex = selectedTabIndex,
                                edgePadding = HcSpacing.sm,
                                containerColor = scheme.surface,
                                contentColor = scheme.primary
                            ) {
                                tabs.forEachIndexed { index, title ->
                                    Tab(
                                        selected = selectedTabIndex == index,
                                        onClick = { selectedTabIndex = index },
                                        text = {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    when (selectedTabIndex) {
                        0 -> ApplianceInfoTab(
                            device = safeDevice,
                            warranties = warranties,
                            lifecycle = lifecycle,
                            compatibleParts = compatibleParts,
                            isLoadingCompatibleParts = uiState.isLoadingCompatibleParts,
                            onRebookClick = { onBookMaintenanceClick(safeDevice.id) },
                            onBuyCompatiblePartClick = { product ->
                                onBuyCompatiblePartClick(product, safeDevice.id)
                            }
                        )
                        1 -> ApplianceWarrantyTab(
                            deviceId = safeDevice.id,
                            warranties = warranties,
                            isLoading = uiState.isLoadingWarranties,
                            errorMessage = uiState.warrantiesError,
                            isArchived = safeDevice.isArchived,
                            onClaimWarrantyClick = onClaimWarrantyClick,
                            onRetry = { viewModel.loadDeviceDetail(safeDevice.id) }
                        )
                        2 -> ApplianceCareRecordsTab(
                            careRecords = careRecords,
                            isLoading = uiState.isLoadingCareHistory,
                            errorMessage = uiState.careHistoryError,
                            isArchived = safeDevice.isArchived,
                            onAddManualRecordClick = { showAddCareRecordSheet = true },
                            onBookRepairClick = { onBookMaintenanceClick(safeDevice.id) },
                            onRetry = { viewModel.loadDeviceDetail(safeDevice.id) }
                        )
                        3 -> ApplianceMaintenanceTab(
                            schedules = schedules,
                            isLoading = uiState.isLoadingMaintenanceSchedules,
                            errorMessage = uiState.maintenanceSchedulesError,
                            isArchived = safeDevice.isArchived,
                            onAddScheduleClick = { showCreateScheduleSheet = true },
                            onEditScheduleClick = { schedule -> editingSchedule = schedule },
                            onSkipSchedule = { scheduleId ->
                                viewModel.skipMaintenanceSchedule(safeDevice.id, scheduleId)
                            },
                            onCompleteSchedule = { schedule ->
                                completionMode = "SELF_REPORTED"
                                completionBookingId = null
                                completingScheduleId = schedule.id
                                viewModel.loadCompletionBookingsForDevice(safeDevice.id)
                            },
                            onToggleReminder = { scheduleId, enabled ->
                                viewModel.toggleMaintenanceReminder(safeDevice.id, scheduleId, enabled)
                            },
                            onBookMaintenanceClick = { onBookMaintenanceClick(safeDevice.id) },
                            onRetry = { viewModel.loadDeviceDetail(safeDevice.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInlineErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HcSpacing.base, vertical = HcSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onErrorContainer,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = HcSpacing.sm)
            )
            TextButton(onClick = onRetry) {
                Text("Thử lại", color = scheme.onErrorContainer)
            }
        }
    }
}

@Composable
private fun ApplianceInfoTab(
    device: DeviceDto,
    warranties: List<WarrantyDto>,
    lifecycle: DeviceLifecycleDto?,
    compatibleParts: List<CompatiblePartRecommendationDto>,
    isLoadingCompatibleParts: Boolean,
    onRebookClick: () -> Unit,
    onBuyCompatiblePartClick: (ProductDto) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.hcSemanticColors
    val autoWarranty = warranties.firstOrNull { it.isAutoActivated }
    val knownSpecs = remember(device.specs) { formatKnownDeviceSpecs(device.specs) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(HcSpacing.base),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
    ) {
        if (lifecycle != null) {
            item {
                Card(
                    shape = RoundedCornerShape(HcRadius.lg),
                    colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(HcSpacing.base),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        Text(
                            text = "Vòng đời thiết bị",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(HcSpacing.xs))
                        InfoRow(
                            label = "Lắp đặt",
                            value = formatInstallationStatusVi(lifecycle.installationStatus),
                            labelColor = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                            valueColor = scheme.onPrimaryContainer
                        )
                        InfoRow(
                            label = "Nguồn bảo hành",
                            value = formatWarrantySourceVi(lifecycle.warrantySource),
                            labelColor = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                            valueColor = scheme.onPrimaryContainer
                        )
                        InfoRow(
                            label = "Đăng ký hãng",
                            value = formatManufacturerStatusVi(lifecycle.manufacturerRegistrationStatus),
                            labelColor = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                            valueColor = scheme.onPrimaryContainer
                        )
                        if (lifecycle.linkedPartOrders.isNotEmpty()) {
                            InfoRow(
                                label = "Đơn linh kiện liên kết",
                                value = lifecycle.linkedPartOrders.joinToString(),
                                labelColor = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                                valueColor = scheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onRebookClick) {
                            Text("Đặt lại dịch vụ")
                        }
                    }
                }
            }
        }

        if (compatibleParts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Linh kiện tương thích", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        compatibleParts.forEach { rec ->
                            val isVerified = rec.compatibilityStatus == "VERIFIED_COMPATIBLE"
                            val isIncompatible = rec.compatibilityStatus == "INCOMPATIBLE"
                            val badgeText = when (rec.compatibilityStatus) {
                                "VERIFIED_COMPATIBLE" -> "Tương thích đã xác minh"
                                "INCOMPATIBLE" -> "Không tương thích"
                                else -> "Chưa xác minh tương thích"
                            }
                            val badgeColor = when (rec.compatibilityStatus) {
                                "VERIFIED_COMPATIBLE" -> MaterialTheme.hcSemanticColors.success
                                "INCOMPATIBLE" -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.hcSemanticColors.warning
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rec.product.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = rec.product.formattedPrice,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                        if (!device.isArchived) {
                            Spacer(Modifier.height(HcSpacing.sm))
                            OutlinedButton(
                                onClick = onRebookClick,
                                shape = RoundedCornerShape(HcRadius.md),
                                border = BorderStroke(1.dp, scheme.onPrimaryContainer.copy(alpha = 0.45f)),
                                modifier = Modifier.heightIn(min = HcTouchTarget.buttonHeight)
                            ) {
                                Text(
                                    text = "Đặt lại dịch vụ",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        if (autoWarranty != null) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.hcSemanticColors.successContainer),
                    shape = RoundedCornerShape(HcRadius.lg),
                    colors = CardDefaults.cardColors(containerColor = semantic.successContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(HcSpacing.base),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.hcSemanticColors.success,
                            modifier = Modifier.size(24.dp)
                            tint = semantic.success,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(HcSpacing.md))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Nguồn gốc: Kích hoạt tự động từ đơn hàng",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.hcSemanticColors.success,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Thiết bị mua từ đơn hàng trên HomeCare và đã được kích hoạt bảo hành điện tử chính hãng.",
                                fontSize = 12.sp,
                                color = MaterialTheme.hcSemanticColors.success
                                text = "Bảo hành điện tử tự kích hoạt",
                                style = MaterialTheme.typography.titleSmall,
                                color = semantic.success
                            )
                            Text(
                                text = "Thiết bị từ đơn hàng trên HomeCare và đã được ghi nhận hồ sơ bảo hành.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.success
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(HcRadius.lg),
                colors = CardDefaults.cardColors(containerColor = scheme.surface),
                border = BorderStroke(1.dp, scheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(HcSpacing.base)) {
                    Text(
                        text = "Thông số & nhận diện",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(HcSpacing.sm))
                    InfoRow("Loại thiết bị", device.displayTypeVi)
                    InfoRow("Hãng sản xuất", device.brand)
                    InfoRow("Mã Model", device.model?.takeIf { it.isNotBlank() } ?: "Chưa cập nhật")
                    InfoRow("Số Serial (S/N)", device.serialNumber?.takeIf { it.isNotBlank() } ?: "Chưa cập nhật")
                    InfoRow("Ngày mua", formatIsoDateVi(device.purchaseDate) ?: device.purchaseDate ?: "Chưa rõ")
                    knownSpecs.forEach { (specLabel, specValue) ->
                        InfoRow(specLabel, specValue)
                    }
                    InfoRow("Trạng thái", if (device.isArchived) "Đã lưu trữ (chỉ đọc)" else "Đang sử dụng")
                }
            }
        }

        if (isLoadingCompatibleParts && compatibleParts.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(HcRadius.lg),
                    colors = CardDefaults.cardColors(containerColor = scheme.surface),
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(HcSpacing.base),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        Text("Linh kiện tương thích", style = MaterialTheme.typography.titleMedium)
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }
        } else if (compatibleParts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(HcRadius.lg),
                    colors = CardDefaults.cardColors(containerColor = scheme.surface),
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(HcSpacing.base),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
                    ) {
                        Text(
                            text = "Linh kiện tương thích",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface
                        )
                        compatibleParts.forEach { rec ->
                            val isVerified = rec.compatibilityStatus == "VERIFIED_COMPATIBLE"
                            val isIncompatible = rec.compatibilityStatus == "INCOMPATIBLE"
                            val (badgeText, badgeFg, badgeBg) = when (rec.compatibilityStatus) {
                                "VERIFIED_COMPATIBLE" -> Triple("Tương thích đã xác minh", semantic.success, semantic.successContainer)
                                "INCOMPATIBLE" -> Triple("Không tương thích", scheme.onErrorContainer, scheme.errorContainer)
                                else -> Triple("Chưa xác minh tương thích", semantic.warning, semantic.warningContainer)
                            }
                            Surface(
                                shape = RoundedCornerShape(HcRadius.md),
                                color = scheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(HcSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                                ) {
                                    Text(
                                        text = rec.product.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = rec.product.formattedPrice,
                                        style = HcTypography.priceLarge,
                                        color = scheme.secondary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(HcRadius.sm),
                                        color = badgeBg
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = HcTypography.badgeLabel,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                                        )
                                    }
                                    if (!isIncompatible && !device.isArchived) {
                                        OutlinedButton(
                                            onClick = { onBuyCompatiblePartClick(rec.product) },
                                            enabled = rec.product.isAvailableInStock,
                                            shape = RoundedCornerShape(HcRadius.md),
                                            modifier = Modifier.heightIn(min = HcTouchTarget.buttonHeight)
                                        ) {
                                            Text(
                                                text = if (isVerified) "Mua cho thiết bị này" else "Đặt mua (chưa xác minh)",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplianceWarrantyTab(
    deviceId: String,
    warranties: List<WarrantyDto>,
    isLoading: Boolean,
    errorMessage: String?,
    isArchived: Boolean,
    onClaimWarrantyClick: (deviceId: String, warrantyId: String) -> Unit,
    onRetry: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.hcSemanticColors

    when {
        isLoading && warranties.isEmpty() -> {
            Column(modifier = Modifier.fillMaxSize().padding(HcSpacing.base)) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(warranties, key = { it.id }) { war ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (war.isActive) MaterialTheme.hcSemanticColors.successContainer else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically

        errorMessage != null && warranties.isEmpty() -> {
            HcErrorView(
                message = errorMessage,
                onRetry = onRetry
            )
        }

        warranties.isEmpty() -> {
            HcEmptyState(
                icon = Icons.Default.Security,
                title = "Chưa có hồ sơ bảo hành",
                description = "Hồ sơ bảo hành từ đơn hàng hoặc đăng ký hãng sẽ hiển thị tại đây."
            )
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(HcSpacing.base),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
            ) {
                if (errorMessage != null) {
                    item(key = "warranty-refresh-error") {
                        DetailInlineErrorBanner(message = errorMessage, onRetry = onRetry)
                    }
                }

                items(warranties, key = { it.id }) { war ->
                    Card(
                        shape = RoundedCornerShape(HcRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (war.isActive) semantic.success.copy(alpha = 0.45f) else scheme.outlineVariant
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(HcSpacing.base),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = war.providerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = HcSpacing.sm)
                                )
                                Surface(
                                    shape = RoundedCornerShape(HcRadius.sm),
                                    color = if (war.isActive) semantic.successContainer else scheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (war.isActive) "Còn hạn bảo hành" else "Hết hạn",
                                        style = HcTypography.badgeLabel,
                                        color = if (war.isActive) semantic.success else scheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                                    )
                                }
                            }

                            val startText = formatIsoDateVi(war.startsOn) ?: war.startsOn ?: "---"
                            val endText = formatIsoDateVi(war.endsOn) ?: war.endsOn ?: "---"
                            Text(
                                text = war.providerName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (war.isActive) MaterialTheme.hcSemanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (war.isActive) "CÒN HẠN BẢO HÀNH" else "HẾT HẠN",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (war.isActive) MaterialTheme.hcSemanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                                text = "Thời hạn: Từ $startText đến $endText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )

                            if (!war.notes.isNullOrBlank()) {
                                Text(
                                    text = "Ghi chú: ${war.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }

                        Text(
                            text = "Thời hạn: Từ ${war.startsOn ?: "---"} đến ${war.endsOn ?: "---"}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!war.notes.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Ghi chú: ${war.notes}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        // Nút yêu cầu bảo hành 0 ₫
                        Button(
                            onClick = { onClaimWarrantyClick(deviceId, war.id) },
                            enabled = war.isActive,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Yêu cầu bảo hành miễn phí 0 ₫", fontWeight = FontWeight.Bold)
                            if (!isArchived) {
                                Spacer(Modifier.height(HcSpacing.xs))
                                Button(
                                    onClick = { onClaimWarrantyClick(deviceId, war.id) },
                                    enabled = war.isActive,
                                    shape = RoundedCornerShape(HcRadius.md),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = HcTouchTarget.buttonHeight)
                                ) {
                                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(HcSpacing.sm))
                                    Text(
                                        text = "Yêu cầu bảo hành",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Text(
                                    text = "Chi phí áp dụng theo điều kiện bảo hành của thiết bị.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApplianceCareRecordsTab(
    careRecords: List<CareRecordDto>,
    isLoading: Boolean,
    errorMessage: String?,
    isArchived: Boolean,
    onAddManualRecordClick: () -> Unit,
    onBookRepairClick: () -> Unit,
    onRetry: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.hcSemanticColors

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HcSpacing.base, vertical = HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Text(
                text = "Lịch sử chăm sóc & sửa chữa",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface
            )
            if (!isArchived) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    OutlinedButton(
                        onClick = onAddManualRecordClick,
                        shape = RoundedCornerShape(HcRadius.md),
                        modifier = Modifier.heightIn(min = HcTouchTarget.buttonHeight)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(HcSpacing.xs))
                        Text("Thêm ghi chú", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onBookRepairClick,
                        shape = RoundedCornerShape(HcRadius.md),
                        modifier = Modifier.heightIn(min = HcTouchTarget.buttonHeight)
                    ) {
                        Icon(Icons.Default.Handyman, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(HcSpacing.xs))
                        Text("Đặt thợ", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when {
            isLoading && careRecords.isEmpty() -> {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base)
                )
            }

            errorMessage != null && careRecords.isEmpty() -> {
                HcErrorView(
                    message = errorMessage,
                    onRetry = onRetry
                )
            }

            careRecords.isEmpty() -> {
                HcEmptyState(
                    icon = Icons.Default.Handyman,
                    title = "Chưa có ghi nhận chăm sóc nào",
                    description = "Lịch sử sửa chữa, lắp đặt hoặc ghi chú bảo dưỡng sẽ hiển thị tại đây."
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = HcSpacing.base,
                        end = HcSpacing.base,
                        bottom = HcSpacing.base
                    ),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
                ) {
                    if (errorMessage != null) {
                        item(key = "care-refresh-error") {
                            DetailInlineErrorBanner(message = errorMessage, onRetry = onRetry)
                        }
                    }

                    items(careRecords, key = { it.id }) { cr ->
                        Card(
                            shape = RoundedCornerShape(HcRadius.lg),
                            colors = CardDefaults.cardColors(containerColor = scheme.surface),
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(HcSpacing.base),
                                verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = cr.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = HcSpacing.sm)
                                    )
                                    val (sourceLabel, sourceFg, sourceBg) = when {
                                        cr.isVerifiedFromBooking -> Triple("Đã xác nhận", semantic.success, semantic.successContainer)
                                        cr.source.equals("SELF_REPORTED", ignoreCase = true) -> Triple("Khách tự báo", semantic.info, semantic.infoContainer)
                                        else -> Triple("Ghi chú thủ công", scheme.onSurfaceVariant, scheme.surfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(HcRadius.sm),
                                        color = sourceBg
                                    ) {
                                        Text(
                                            text = sourceLabel,
                                            style = HcTypography.badgeLabel,
                                            color = sourceFg,
                                            modifier = Modifier.padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                                        )
                                    }
                                }

                                Text(
                                    text = cr.displayKindVi,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.secondary
                                )
                                listOfNotNull(cr.serviceCategoryName, cr.providerName)
                                    .filter { it.isNotBlank() }
                                    .takeIf { it.isNotEmpty() }
                                    ?.joinToString(" · ")
                                    ?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                if (!cr.notes.isNullOrBlank()) {
                                    Text(
                                        text = cr.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Ngày thực hiện: ${formatIsoDateVi(cr.occurredAt) ?: cr.occurredAt ?: "---"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                                if (cr.selfReportedAt != null) {
                                    Text(
                                        text = "Ngày khách báo: ${formatIsoDateVi(cr.selfReportedAt) ?: cr.selfReportedAt}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApplianceMaintenanceTab(
    schedules: List<MaintenanceScheduleDto>,
    isLoading: Boolean,
    errorMessage: String?,
    isArchived: Boolean,
    onAddScheduleClick: () -> Unit,
    onEditScheduleClick: (MaintenanceScheduleDto) -> Unit,
    onSkipSchedule: (scheduleId: String) -> Unit,
    onCompleteSchedule: (MaintenanceScheduleDto) -> Unit,
    onToggleReminder: (scheduleId: String, enabled: Boolean) -> Unit,
    onBookMaintenanceClick: () -> Unit,
    onRetry: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(HcSpacing.base),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
    ) {
        item(key = "maintenance-header") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
            ) {
                Text(
                    text = "Lịch bảo dưỡng định kỳ (${schedules.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                if (!isArchived) {
                    OutlinedButton(
                        onClick = onAddScheduleClick,
                        shape = RoundedCornerShape(HcRadius.md),
                        modifier = Modifier.heightIn(min = HcTouchTarget.buttonHeight)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(HcSpacing.xs))
                        Text("Thêm lịch", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (isLoading && schedules.isEmpty()) {
            item(key = "maintenance-loading") {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        } else if (errorMessage != null && schedules.isEmpty()) {
            item(key = "maintenance-error") {
                HcErrorView(message = errorMessage, onRetry = onRetry)
            }
        } else {
            if (errorMessage != null) {
                item(key = "maintenance-refresh-error") {
                    DetailInlineErrorBanner(message = errorMessage, onRetry = onRetry)
                }
            }

            if (schedules.isEmpty()) {
                item(key = "maintenance-empty") {
                    Card(
                        shape = RoundedCornerShape(HcRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(HcSpacing.base),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                        ) {
                            Text(
                                text = "Chưa có lịch bảo dưỡng định kỳ",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Tạo lịch định kỳ để nhận nhắc nhở vệ sinh, kiểm tra máy đúng hạn.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(schedules, key = { it.id }) { ms ->
                    Card(
                        shape = RoundedCornerShape(HcRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(HcSpacing.base),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = ms.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = HcSpacing.sm)
                                )
                                HcStatusBadge(status = ms.status)
                            }

                            val formattedDue = formatIsoDateVi(ms.dueOn) ?: ms.dueOn ?: "---"
                            Text(
                                text = "Chu kỳ: ${ms.cadenceMonths ?: 6} tháng · Hạn tiếp theo: $formattedDue",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "Nhắc trước ${ms.reminderLeadTimeDays} ngày",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )

                            if (!isArchived && ms.status != "CANCELLED") {
                                HorizontalDivider(color = scheme.outlineVariant)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = HcTouchTarget.minSize),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Nhắc lịch bảo dưỡng",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = HcSpacing.sm)
                                    )
                                    Switch(
                                        checked = ms.reminderEnabled,
                                        onCheckedChange = { enabled -> onToggleReminder(ms.id, enabled) }
                                    )
                                }

                                if (ms.status == "SCHEDULED") {
                                    Button(
                                        onClick = { onCompleteSchedule(ms) },
                                        shape = RoundedCornerShape(HcRadius.md),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = HcTouchTarget.buttonHeight)
                                    ) {
                                        Text("Đã bảo dưỡng", style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    TextButton(
                                        onClick = { onEditScheduleClick(ms) },
                                        modifier = Modifier.heightIn(min = HcTouchTarget.buttonHeight)
                                    ) {
                                        Text(
                                            text = "Sửa chu kỳ",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = scheme.secondary
                                        )
                                    }
                                    TextButton(
                                        onClick = { onSkipSchedule(ms.id) },
                                        modifier = Modifier.heightIn(min = HcTouchTarget.buttonHeight)
                                    ) {
                                        Text(
                                            text = "Bỏ qua kỳ này",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "maintenance-reminder-note") {
            Card(
                shape = RoundedCornerShape(HcRadius.lg),
                colors = CardDefaults.cardColors(containerColor = scheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = scheme.onSecondaryContainer
                    )
                    Spacer(Modifier.width(HcSpacing.md))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Nhắc lịch bảo dưỡng chủ động",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSecondaryContainer
                        )
                        Text(
                            text = "Bạn nhận tối đa một lời nhắc mỗi kỳ theo thời gian nhắc đã thiết lập. Hệ thống không tự động đặt lịch thay bạn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (!isArchived) {
            item(key = "maintenance-book-cta") {
                Button(
                    onClick = onBookMaintenanceClick,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = HcTouchTarget.buttonHeight)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(HcSpacing.sm))
                    Text("Đặt lịch bảo dưỡng ngay", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    labelColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    if (value.length > 28 || value.contains(',')) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = labelColor)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = valueColor
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = labelColor,
                modifier = Modifier
                    .weight(0.45f)
                    .padding(end = HcSpacing.sm)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = valueColor,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.55f)
            )
        }
    }
}

private fun formatInstallationStatusVi(status: String?): String = when (status) {
    "COMPLETED" -> "Đã hoàn tất lắp đặt"
    "PENDING", "SCHEDULED" -> "Đang chờ lắp đặt"
    else -> status ?: "Chưa cập nhật"
}

private fun formatWarrantySourceVi(source: String?): String = when (source) {
    "INSTALLATION_COMPLETED" -> "Hoàn tất lắp đặt"
    "ORDER_LINE_DELIVERED" -> "Giao hàng đơn hàng"
    "ORDER_AUTO_ACTIVATED" -> "Tự động từ đơn hàng"
    "MANUAL" -> "Tạo thủ công"
    else -> source ?: "Chưa xác định"
}

private fun formatManufacturerStatusVi(status: String?): String = when (status) {
    "VERIFIED" -> "Đã xác minh hãng"
    "EXTERNAL_REQUIRED" -> "Cần đăng ký hãng ngoài"
    "NOT_VERIFIED", null -> "Chưa xác minh hãng"
    else -> status
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditDeviceBottomSheet(
    device: DeviceDto,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (UpdateDeviceRequest) -> Unit
) {
    val initialSpecs = remember(device) { editableSpecsFromDevice(device.specs) }
    var name by remember(device) { mutableStateOf(device.name) }
    var brand by remember(device) { mutableStateOf(device.brand) }
    var model by remember(device) { mutableStateOf(device.model.orEmpty()) }
    var serialNumber by remember(device) { mutableStateOf(device.serialNumber.orEmpty()) }
    var purchaseDate by remember(device) { mutableStateOf(device.purchaseDate.orEmpty()) }
    var capacityBtuText by remember(device) { mutableStateOf(initialSpecs.capacityBtuText) }
    var refrigerantText by remember(device) { mutableStateOf(initialSpecs.refrigerantText) }
    var loadKgText by remember(device) { mutableStateOf(initialSpecs.loadKgText) }
    var inverterChoice by remember(device) { mutableStateOf(initialSpecs.inverterChoice) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var brandError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var btuError by remember { mutableStateOf<String?>(null) }
    var refrigerantError by remember { mutableStateOf<String?>(null) }
    var loadKgError by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges = name != device.name ||
        brand != device.brand ||
        model != device.model.orEmpty() ||
        serialNumber != device.serialNumber.orEmpty() ||
        purchaseDate != device.purchaseDate.orEmpty() ||
        capacityBtuText != initialSpecs.capacityBtuText ||
        refrigerantText != initialSpecs.refrigerantText ||
        loadKgText != initialSpecs.loadKgText ||
        inverterChoice != initialSpecs.inverterChoice

    val typeUpper = device.deviceType.trim().uppercase(Locale.ROOT)
    val scheme = MaterialTheme.colorScheme

    HcFormBottomSheet(
        title = "Chỉnh sửa thiết bị",
        subtitle = "Cập nhật thông tin và thông số kỹ thuật thiết bị.",
        isSubmitting = isSubmitting,
        hasUnsavedChanges = hasUnsavedChanges,
        confirmLabel = "Lưu thay đổi",
        onDismiss = onDismiss,
        onConfirm = {
            val trimmedName = name.trim()
            val trimmedBrand = brand.trim()
            nameError = if (trimmedName.isEmpty()) "Tên thiết bị không được để trống." else null
            brandError = if (trimmedBrand.isEmpty()) "Hãng sản xuất không được để trống." else null

            val normalizedDate = purchaseDate.trim()
            dateError = if (normalizedDate.isNotEmpty() && parseStrictIsoDateUtcMillis(normalizedDate) == null) {
                "Ngày mua không hợp lệ."
            } else null

            val specsResult = buildMergedDeviceSpecs(
                deviceType = typeUpper,
                originalSpecs = device.specs,
                input = EditableSpecsInput(
                    capacityBtuText = capacityBtuText,
                    refrigerantText = refrigerantText,
                    loadKgText = loadKgText,
                    inverterChoice = inverterChoice
                ),
                isEdit = true
            )
            btuError = specsResult.capacityBtuError
            refrigerantError = specsResult.refrigerantError
            loadKgError = specsResult.loadKgError

            if (nameError == null && brandError == null && dateError == null && !specsResult.hasError) {
                val nextPurchaseDate = normalizedDate.takeIf { it.isNotEmpty() }
                onConfirm(
                    UpdateDeviceRequest(
                        name = trimmedName,
                        brand = trimmedBrand,
                        model = model.trim(),
                        serialNumber = serialNumber.trim(),
                        purchaseDate = nextPurchaseDate,
                        specs = specsResult.specs,
                        clearSpecs = if (specsResult.clearSpecs) true else null
                    )
                )
            }
        }
    ) {
        HcTextField(
            value = name,
            onValueChange = {
                name = it
                nameError = null
            },
            label = "Tên thiết bị *",
            errorMessage = nameError
        )
        HcTextField(
            value = brand,
            onValueChange = {
                brand = it
                brandError = null
            },
            label = "Hãng sản xuất *",
            errorMessage = brandError
        )
        HcTextField(
            value = model,
            onValueChange = { model = it },
            label = "Mã Model"
        )
        HcTextField(
            value = serialNumber,
            onValueChange = { serialNumber = it },
            label = "Số Serial / S/N"
        )
        HouseholdDatePickerField(
            label = "Ngày mua",
            isoDate = purchaseDate,
            placeholder = "Chọn ngày mua trên lịch",
            allowClear = device.purchaseDate.isNullOrBlank(),
            enabled = !isSubmitting,
            supportingText = if (!device.purchaseDate.isNullOrBlank()) {
                "Ngày mua đã lưu có thể chọn đổi sang ngày khác."
            } else null,
            errorText = dateError,
            onDateSelected = { picked ->
                purchaseDate = picked
                dateError = null
            }
        )

        if (typeUpper == "AIR_CONDITIONER" || typeUpper == "WASHING_MACHINE") {
            Text(
                text = "Thông số kỹ thuật",
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface
            )
            if (typeUpper == "AIR_CONDITIONER") {
                HcTextField(
                    value = capacityBtuText,
                    onValueChange = {
                        capacityBtuText = it
                        btuError = null
                    },
                    label = "Công suất làm lạnh (BTU)",
                    placeholder = "VD: 12000",
                    errorMessage = btuError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                HcTextField(
                    value = refrigerantText,
                    onValueChange = {
                        refrigerantText = it
                        refrigerantError = null
                    },
                    label = "Loại gas",
                    placeholder = "VD: R32",
                    errorMessage = refrigerantError
                )
            } else {
                HcTextField(
                    value = loadKgText,
                    onValueChange = {
                        loadKgText = it
                        loadKgError = null
                    },
                    label = "Khối lượng giặt (kg)",
                    placeholder = "VD: 9",
                    errorMessage = loadKgError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                Text(
                    text = "Công nghệ Inverter",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    FilterChip(
                        selected = inverterChoice == null,
                        onClick = { inverterChoice = null },
                        label = { Text("Chưa rõ", style = MaterialTheme.typography.labelMedium) }
                    )
                    FilterChip(
                        selected = inverterChoice == true,
                        onClick = { inverterChoice = true },
                        label = { Text("Có Inverter", style = MaterialTheme.typography.labelMedium) }
                    )
                    FilterChip(
                        selected = inverterChoice == false,
                        onClick = { inverterChoice = false },
                        label = { Text("Không Inverter", style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddManualCareRecordBottomSheet(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (kind: String, title: String, notes: String?) -> Unit
) {
    var kind by remember { mutableStateOf("MAINTENANCE") }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val kinds = listOf(
        "MAINTENANCE" to "Bảo dưỡng",
        "PAID_REPAIR" to "Sửa chữa",
        "INSPECTION" to "Kiểm tra"
    )

    HcFormBottomSheet(
        title = "Thêm ghi chú chăm sóc",
        subtitle = "Lưu lại lịch sử vệ sinh, thay linh kiện hoặc sửa chữa ngoài hệ thống.",
        isSubmitting = isSubmitting,
        hasUnsavedChanges = title.isNotBlank() || notes.isNotBlank(),
        confirmLabel = "Lưu ghi chú",
        onDismiss = onDismiss,
        onConfirm = {
            if (title.isBlank()) {
                validationError = "Vui lòng nhập tiêu đề công việc đã thực hiện."
            } else {
                validationError = null
                onConfirm(kind, title.trim(), notes.trim().ifEmpty { null })
            }
        }
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
        ) {
            kinds.forEach { (code, label) ->
                FilterChip(
                    selected = kind == code,
                    onClick = { kind = code },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                validationError = null
            },
            label = { Text("Tiêu đề *") },
            placeholder = { Text("VD: Vệ sinh lưới lọc dàn lạnh") },
            singleLine = true,
            shape = RoundedCornerShape(HcRadius.md),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Ghi chú chi tiết (tùy chọn)") },
            minLines = 3,
            shape = RoundedCornerShape(HcRadius.md),
            modifier = Modifier.fillMaxWidth()
        )
        if (!validationError.isNullOrBlank()) {
            Text(
                text = validationError!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaintenanceScheduleEditorBottomSheet(
    existing: MaintenanceScheduleDto?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, cadenceMonths: Int, dueOn: String?, reminderLeadTimeDays: Int) -> Unit
) {
    val initialTitle = existing?.title ?: "Bảo dưỡng định kỳ"
    val initialCadence = (existing?.cadenceMonths ?: 6).toString()
    val initialDueOn = existing?.dueOn ?: defaultMaintenanceDueOn()
    val initialReminderLeadTime = (existing?.reminderLeadTimeDays ?: 7).toString()

    var title by remember(existing) { mutableStateOf(initialTitle) }
    var cadenceText by remember(existing) { mutableStateOf(initialCadence) }
    var dueOn by remember(existing) { mutableStateOf(initialDueOn) }
    var reminderLeadTimeText by remember(existing) { mutableStateOf(initialReminderLeadTime) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var cadenceError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var leadTimeError by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges = title != initialTitle || cadenceText != initialCadence || dueOn != initialDueOn
        || reminderLeadTimeText != initialReminderLeadTime

    HcFormBottomSheet(
        title = if (existing == null) "Thêm lịch bảo dưỡng" else "Chỉnh sửa chu kỳ bảo dưỡng",
        subtitle = "Tùy chỉnh chu kỳ và thời gian nhắc trước hạn.",
        isSubmitting = isSubmitting,
        hasUnsavedChanges = hasUnsavedChanges,
        confirmLabel = if (existing == null) "Tạo lịch" else "Cập nhật",
        onDismiss = onDismiss,
        onConfirm = {
            val cadence = cadenceText.trim().toIntOrNull()
            val reminderLeadTime = reminderLeadTimeText.trim().toIntOrNull()
            val trimmedDueOn = dueOn.trim()

            titleError = if (title.isBlank()) "Vui lòng nhập tên lịch bảo dưỡng." else null
            cadenceError = if (cadence == null || cadence !in 1..60) "Chu kỳ phải là số nguyên từ 1 đến 60 tháng." else null
            dateError = when {
                existing == null && trimmedDueOn.isEmpty() -> "Vui lòng chọn ngày đến hạn tiếp theo."
                trimmedDueOn.isNotEmpty() && parseStrictIsoDateUtcMillis(trimmedDueOn) == null -> "Ngày đến hạn không hợp lệ."
                else -> null
            }
            leadTimeError = if (reminderLeadTime == null || reminderLeadTime !in 1..365) {
                "Thời gian nhắc phải từ 1 đến 365 ngày."
            } else null

            if (titleError == null && cadenceError == null && dateError == null && leadTimeError == null) {
                onConfirm(title.trim(), cadence!!, trimmedDueOn.ifEmpty { null }, reminderLeadTime!!)
            }
        }
    ) {
        HcTextField(
            value = title,
            onValueChange = {
                title = it
                titleError = null
            },
            label = "Tên lịch bảo dưỡng *",
            errorMessage = titleError
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
        ) {
            listOf(3, 6, 12).forEach { months ->
                FilterChip(
                    selected = cadenceText.trim() == months.toString(),
                    onClick = {
                        cadenceText = months.toString()
                        cadenceError = null
                    },
                    label = { Text("$months tháng", style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
        HcTextField(
            value = cadenceText,
            onValueChange = {
                cadenceText = it.filter(Char::isDigit)
                cadenceError = null
            },
            label = "Chu kỳ (tháng, 1–60) *",
            errorMessage = cadenceError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        HouseholdDatePickerField(
            label = "Ngày đến hạn tiếp theo",
            isoDate = dueOn,
            placeholder = "Chọn ngày đến hạn",
            allowClear = false,
            enabled = !isSubmitting,
            errorText = dateError,
            onDateSelected = { picked ->
                dueOn = picked
                dateError = null
            }
        )
        HcTextField(
            value = reminderLeadTimeText,
            onValueChange = {
                reminderLeadTimeText = it.filter(Char::isDigit)
                leadTimeError = null
            },
            label = "Nhắc trước (ngày, 1–365)",
            errorMessage = leadTimeError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}

private fun defaultMaintenanceDueOn(monthsAhead: Int = 6): String {
    val calendar = Calendar.getInstance().apply {
        add(Calendar.MONTH, monthsAhead)
    }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(calendar.time)
}
