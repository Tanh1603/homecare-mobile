package com.tanh.homecare_mobile.feature.customer.household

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcStatusDanger
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess
import com.tanh.homecare_mobile.ui.theme.HcStatusWarning
import com.tanh.homecare_mobile.ui.theme.HcWarrantyGreen
import com.tanh.homecare_mobile.ui.theme.HcWarrantyGreenBg
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto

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
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showEditDeviceSheet by remember { mutableStateOf(false) }
    var showAddCareRecordSheet by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<MaintenanceScheduleDto?>(null) }
    var showCreateScheduleSheet by remember { mutableStateOf(false) }
    var completingScheduleId by rememberSaveable { mutableStateOf<String?>(null) }
    var completionMode by rememberSaveable { mutableStateOf("SELF_REPORTED") }
    var completionBookingId by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(deviceId) {
        completingScheduleId = null
        viewModel.loadDeviceDetail(deviceId)
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    val device = uiState.selectedDevice
    val warranties = uiState.warranties
    val careRecords = uiState.careRecords
    val schedules = uiState.maintenanceSchedules

    if (showRemoveDialog && device != null) {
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
                    Text("Xác nhận", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    if (showEditDeviceSheet && device != null) {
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

    if (showAddCareRecordSheet && device != null) {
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

    if ((showCreateScheduleSheet || editingSchedule != null) && device != null) {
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

    val completingSchedule = schedules.firstOrNull { it.id == completingScheduleId }
    if (completingSchedule != null) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isCompletingMaintenance) completingScheduleId = null },
            title = { Text("Xác nhận hoàn tất kỳ bảo dưỡng") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lịch: ${completingSchedule.title} • kỳ đến hạn ${completingSchedule.dueOn ?: "---"}")
                    Text(
                        "Tự báo chỉ cập nhật lịch sử và lịch tiếp theo; không xác nhận rằng kỹ thuật viên đã thực hiện dịch vụ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            completionMode = "SELF_REPORTED"
                            completionBookingId = null
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = completionMode == "SELF_REPORTED",
                            onClick = {
                                completionMode = "SELF_REPORTED"
                                completionBookingId = null
                            }
                        )
                        Text("Tôi tự báo đã bảo dưỡng")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            completionMode = "BOOKING_VERIFIED"
                            completionBookingId = null
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = completionMode == "BOOKING_VERIFIED",
                            onClick = {
                                completionMode = "BOOKING_VERIFIED"
                                completionBookingId = null
                            }
                        )
                        Text("Dùng Booking đã nghiệm thu")
                    }
                    if (completionMode == "SELF_REPORTED") {
                        Text(
                            "Có thể liên kết Booking chưa nghiệm thu (không bắt buộc).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { completionBookingId = null },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = completionBookingId == null,
                                onClick = { completionBookingId = null }
                            )
                            Text("Không liên kết Booking")
                        }
                        val unacceptedBookings = uiState.completionBookings.filterNot {
                            it.status.equals("ACCEPTED", ignoreCase = true)
                        }
                        when {
                            uiState.isLoadingCompletionBookings -> LinearProgressIndicator(Modifier.fillMaxWidth())
                            uiState.completionBookingsError != null -> Column {
                                Text(uiState.completionBookingsError.orEmpty(), color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { viewModel.loadCompletionBookingsForDevice(deviceId) }) {
                                    Text("Tải lại danh sách Booking")
                                }
                            }
                            unacceptedBookings.isEmpty() -> Text(
                                "Không có Booking chưa nghiệm thu cho thiết bị này.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            else -> androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)
                            ) {
                                items(unacceptedBookings, key = { it.id }) { booking ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            completionBookingId = booking.id
                                        },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = completionBookingId == booking.id,
                                            onClick = { completionBookingId = booking.id }
                                        )
                                        Column {
                                            Text(booking.serviceName ?: "Dịch vụ", style = MaterialTheme.typography.bodyMedium)
                                            Text("${booking.id.take(8)} · ${booking.statusVi}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        when {
                            uiState.isLoadingCompletionBookings -> LinearProgressIndicator(Modifier.fillMaxWidth())
                            uiState.completionBookingsError != null -> Column {
                                Text(uiState.completionBookingsError.orEmpty(), color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { viewModel.loadCompletionBookingsForDevice(deviceId) }) {
                                    Text("Tải lại danh sách Booking")
                                }
                            }
                            uiState.completionBookings.none { it.status.equals("ACCEPTED", ignoreCase = true) } -> Text(
                                "Không có Booking đã nghiệm thu cho thiết bị này.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            else -> androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)
                            ) {
                                items(uiState.completionBookings.filter { it.status.equals("ACCEPTED", ignoreCase = true) }, key = { it.id }) { booking ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            completionBookingId = booking.id
                                        },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = completionBookingId == booking.id,
                                            onClick = { completionBookingId = booking.id }
                                        )
                                        Column {
                                            Text(booking.serviceName ?: "Dịch vụ", style = MaterialTheme.typography.bodyMedium)
                                            Text(booking.id.take(8), style = MaterialTheme.typography.bodySmall)
                                        }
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
                    if (uiState.isCompletingMaintenance) CircularProgressIndicator(Modifier.size(18.dp))
                    else Text("Xác nhận")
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
                title = { Text(device?.name ?: "Chi tiết thiết bị") },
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
                        IconButton(onClick = { showRemoveDialog = true }) {
                            Icon(Icons.Default.Archive, contentDescription = "Lưu trữ / Xóa thiết bị")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = this
    ) { paddingValues ->
        if (device == null) {
            HcDetailSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Header tóm tắt thiết bị
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = device.brand.take(2).uppercase(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = device.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        val modelSuffix = device.model?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                        Text(
                            text = "${device.brand}$modelSuffix",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HcStatusBadge(status = device.status)
                }

                if (device.isArchived) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Thiết bị đã lưu trữ (chỉ đọc). Lịch sử chăm sóc và bảo hành được giữ nguyên, không thể đặt lịch mới.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Thông tin", fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Bảo hành", fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTabIndex == 2,
                        onClick = { selectedTabIndex = 2 },
                        text = { Text("Nhật ký", fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTabIndex == 3,
                        onClick = { selectedTabIndex = 3 },
                        text = { Text("Định kỳ", fontSize = 13.sp) }
                    )
                }

                when (selectedTabIndex) {
                    0 -> ApplianceInfoTab(
                        device = device,
                        warranties = warranties,
                        lifecycle = uiState.lifecycle,
                        compatibleParts = uiState.compatibleParts,
                        onRebookClick = { onBookMaintenanceClick(device.id) },
                        onBuyCompatiblePartClick = { product ->
                            onBuyCompatiblePartClick(product, device.id)
                        }
                    )
                    1 -> ApplianceWarrantyTab(
                        deviceId = device.id,
                        warranties = warranties,
                        onClaimWarrantyClick = onClaimWarrantyClick
                    )
                    2 -> ApplianceCareRecordsTab(
                        careRecords = careRecords,
                        isLoading = uiState.isLoadingCareHistory,
                        errorMessage = uiState.careHistoryError,
                        isArchived = device.isArchived,
                        onAddManualRecordClick = { showAddCareRecordSheet = true },
                        onBookRepairClick = { onBookMaintenanceClick(device.id) },
                        onRetry = { viewModel.loadDeviceDetail(device.id) }
                    )
                    3 -> ApplianceMaintenanceTab(
                        schedules = schedules,
                        isLoading = uiState.isLoadingMaintenanceSchedules,
                        errorMessage = uiState.maintenanceSchedulesError,
                        isArchived = device.isArchived,
                        onAddScheduleClick = { showCreateScheduleSheet = true },
                        onEditScheduleClick = { schedule -> editingSchedule = schedule },
                        onSkipSchedule = { scheduleId ->
                            viewModel.skipMaintenanceSchedule(device.id, scheduleId)
                        },
                        onCompleteSchedule = { schedule ->
                            completionMode = "SELF_REPORTED"
                            completionBookingId = null
                            completingScheduleId = schedule.id
                            viewModel.loadCompletionBookingsForDevice(device.id)
                        },
                        onToggleReminder = { scheduleId, enabled ->
                            viewModel.toggleMaintenanceReminder(device.id, scheduleId, enabled)
                        },
                        onBookMaintenanceClick = { onBookMaintenanceClick(device.id) },
                        onRetry = { viewModel.loadDeviceDetail(device.id) }
                    )
                }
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
    onRebookClick: () -> Unit,
    onBuyCompatiblePartClick: (ProductDto) -> Unit
) {
    val autoWarranty = warranties.firstOrNull { it.isAutoActivated }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (lifecycle != null) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Vòng đời thiết bị", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        InfoRow("Lắp đặt", formatInstallationStatusVi(lifecycle.installationStatus))
                        InfoRow("Nguồn kích hoạt bảo hành", formatWarrantySourceVi(lifecycle.warrantySource))
                        InfoRow("Đăng ký hãng", formatManufacturerStatusVi(lifecycle.manufacturerRegistrationStatus))
                        if (lifecycle.linkedPartOrders.isNotEmpty()) {
                            InfoRow("Đơn linh kiện liên kết", lifecycle.linkedPartOrders.joinToString())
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
                                "VERIFIED_COMPATIBLE" -> HcStatusSuccess
                                "INCOMPATIBLE" -> HcStatusDanger
                                else -> HcStatusWarning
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
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = badgeText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = badgeColor
                                )
                                if (!isIncompatible) {
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { onBuyCompatiblePartClick(rec.product) },
                                        enabled = rec.product.inStock
                                    ) {
                                        Text(if (isVerified) "Mua cho thiết bị này" else "Đặt mua (chưa xác minh)")
                                    }
                                }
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
                    colors = CardDefaults.cardColors(containerColor = HcWarrantyGreenBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = HcWarrantyGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Nguồn gốc: ORDER_AUTO_ACTIVATED",
                                fontWeight = FontWeight.Bold,
                                color = HcWarrantyGreen,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Thiết bị mua từ đơn hàng trên HomeCare và đã được kích hoạt bảo hành điện tử chính hãng.",
                                fontSize = 12.sp,
                                color = HcWarrantyGreen
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Thông số kỹ thuật", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(12.dp))
                    InfoRow(label = "Loại thiết bị", value = device.displayTypeVi)
                    InfoRow(label = "Hãng sản xuất", value = device.brand)
                    InfoRow(label = "Mã Model", value = device.model?.takeIf { it.isNotBlank() } ?: "Chưa cập nhật")
                    InfoRow(label = "Số Serial (S/N)", value = device.serialNumber ?: "Chưa cập nhật")
                    InfoRow(label = "Ngày mua", value = device.purchaseDate ?: "Chưa rõ")
                    InfoRow(label = "Trạng thái", value = if (device.isArchived) "Đã lưu trữ (chỉ đọc)" else "Đang sử dụng")
                }
            }
        }
    }
}

@Composable
private fun ApplianceWarrantyTab(
    deviceId: String,
    warranties: List<WarrantyDto>,
    onClaimWarrantyClick: (deviceId: String, warrantyId: String) -> Unit
) {
    if (warranties.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(60.dp), tint = Color.LightGray)
                Spacer(Modifier.height(16.dp))
                Text("Chưa có hồ sơ bảo hành cho thiết bị này", color = Color.Gray, fontWeight = FontWeight.Medium)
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
                        containerColor = if (war.isActive) HcWarrantyGreenBg else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = war.providerName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (war.isActive) HcWarrantyGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (war.isActive) "CÒN HẠN BẢO HÀNH" else "HẾT HẠN",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (war.isActive) HcWarrantyGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(8.dp))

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
                            colors = ButtonDefaults.buttonColors(containerColor = HcWarrantyGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Yêu cầu bảo hành miễn phí 0 ₫", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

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
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Lịch sử chăm sóc & sửa chữa", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (!isArchived) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAddManualRecordClick, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ghi chú", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onBookRepairClick, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Handyman, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Đặt thợ", fontSize = 12.sp)
                    }
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        } else if (errorMessage != null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry) { Text("Thử tải lại") }
            }
        } else if (careRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Chưa có ghi nhận sửa chữa nào", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(careRecords, key = { it.id }) { cr ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cr.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        cr.isVerifiedFromBooking -> "Đã xác nhận từ dịch vụ"
                                        cr.source.equals("SELF_REPORTED", ignoreCase = true) -> "Khách tự báo"
                                        else -> "Ghi chú thủ công"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (cr.isVerifiedFromBooking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (cr.isVerifiedFromBooking) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(cr.displayKindVi, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            listOfNotNull(cr.serviceCategoryName, cr.providerName)
                                .filter { it.isNotBlank() }
                                .takeIf { it.isNotEmpty() }
                                ?.joinToString(" • ")
                                ?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            if (!cr.notes.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(cr.notes, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Ngày thực hiện: ${cr.occurredAt ?: "---"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                            if (cr.selfReportedAt != null) {
                                Text("Ngày khách báo: ${cr.selfReportedAt}", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }
        }
    }
}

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
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lịch bảo dưỡng định kỳ (${schedules.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (!isArchived) {
                    OutlinedButton(onClick = onAddScheduleClick, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Thêm lịch", fontSize = 12.sp)
                    }
                }
            }
        }
        if (isLoading) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        } else if (errorMessage != null) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text("Thử tải lại") }
                }
            }
        } else if (schedules.isNotEmpty()) {
            items(schedules, key = { it.id }) { ms ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ms.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            HcStatusBadge(status = ms.status)
                        }
                        Text(
                            text = "Chu kỳ: ${ms.cadenceMonths ?: 6} tháng • Hạn tiếp theo: ${ms.dueOn ?: "---"}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Nhắc trước ${ms.reminderLeadTimeDays} ngày",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!isArchived && ms.status != "CANCELLED") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Nhắc lịch", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = ms.reminderEnabled,
                                        onCheckedChange = { enabled -> onToggleReminder(ms.id, enabled) }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (ms.status == "SCHEDULED") {
                                        OutlinedButton(
                                            onClick = { onCompleteSchedule(ms) },
                                            shape = RoundedCornerShape(8.dp)
                                        ) { Text("Đã bảo dưỡng", fontSize = 12.sp) }
                                    }
                                    TextButton(onClick = { onEditScheduleClick(ms) }) {
                                        Text("Sửa chu kỳ", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onSkipSchedule(ms.id) },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Bỏ qua kỳ này", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nhắc lịch bảo dưỡng chủ động",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Bạn nhận tối đa một lời nhắc mỗi kỳ theo thời gian nhắc đã thiết lập. Hệ thống không tự động đặt lịch thay bạn.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (!isArchived) {
            item {
                Button(
                    onClick = onBookMaintenanceClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Đặt lịch bảo dưỡng ngay")
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = Color.Gray)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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

@Composable
private fun EditDeviceBottomSheet(
    device: DeviceDto,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (UpdateDeviceRequest) -> Unit
) {
    var name by remember(device) { mutableStateOf(device.name) }
    var brand by remember(device) { mutableStateOf(device.brand) }
    var model by remember(device) { mutableStateOf(device.model.orEmpty()) }
    var serialNumber by remember(device) { mutableStateOf(device.serialNumber.orEmpty()) }
    var purchaseDate by remember(device) { mutableStateOf(device.purchaseDate.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges = name != device.name ||
        brand != device.brand ||
        model != device.model.orEmpty() ||
        serialNumber != device.serialNumber.orEmpty() ||
        purchaseDate != device.purchaseDate.orEmpty()

    HcFormBottomSheet(
        title = "Chỉnh sửa thiết bị",
        subtitle = "Cập nhật tên gợi nhớ, hãng sản xuất, model hoặc số serial.",
        isSubmitting = isSubmitting,
        hasUnsavedChanges = hasUnsavedChanges,
        confirmLabel = "Lưu thay đổi",
        onDismiss = onDismiss,
        onConfirm = {
            if (name.isBlank() || brand.isBlank()) {
                validationError = "Tên thiết bị và Hãng sản xuất không được để trống."
            } else {
                validationError = null
                onConfirm(
                    UpdateDeviceRequest(
                        name = name.trim(),
                        brand = brand.trim(),
                        model = model.trim().ifEmpty { null },
                        serialNumber = serialNumber.trim().ifEmpty { null },
                        purchaseDate = purchaseDate.trim().ifEmpty { null }
                    )
                )
            }
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tên thiết bị *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text("Hãng sản xuất *") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = serialNumber,
            onValueChange = { serialNumber = it },
            label = { Text("Số Serial / S/N") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = purchaseDate,
            onValueChange = { purchaseDate = it },
            label = { Text("Ngày mua (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (!validationError.isNullOrBlank()) {
            Text(validationError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }
}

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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kinds.forEach { (code, label) ->
                FilterChip(
                    selected = kind == code,
                    onClick = { kind = code },
                    label = { Text(label, fontSize = 12.sp) }
                )
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Tiêu đề *") },
            placeholder = { Text("VD: Vệ sinh lưới lọc dàn lạnh") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Ghi chú chi tiết (tùy chọn)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        if (!validationError.isNullOrBlank()) {
            Text(validationError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }
}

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
    var validationError by remember { mutableStateOf<String?>(null) }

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
            when {
                title.isBlank() -> validationError = "Vui lòng nhập tên lịch bảo dưỡng."
                cadence == null || cadence !in 1..60 -> validationError = "Chu kỳ phải là số nguyên từ 1 đến 60 tháng."
                existing == null && dueOn.isBlank() -> validationError = "Vui lòng nhập ngày đến hạn (YYYY-MM-DD)."
                reminderLeadTime == null || reminderLeadTime !in 1..365 -> validationError = "Thời gian nhắc phải từ 1 đến 365 ngày."
                else -> {
                    validationError = null
                    onConfirm(title.trim(), cadence, dueOn.trim().ifEmpty { null }, reminderLeadTime)
                }
            }
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Tên lịch bảo dưỡng *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 6, 12).forEach { months ->
                FilterChip(
                    selected = cadenceText.trim() == months.toString(),
                    onClick = { cadenceText = months.toString() },
                    label = { Text("$months tháng", fontSize = 12.sp) }
                )
            }
        }
        OutlinedTextField(
            value = cadenceText,
            onValueChange = { cadenceText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Chu kỳ (tháng, 1–60) *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = dueOn,
            onValueChange = { dueOn = it },
            label = { Text("Ngày đến hạn tiếp theo (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = reminderLeadTimeText,
            onValueChange = { reminderLeadTimeText = it.filter(Char::isDigit) },
            label = { Text("Nhắc trước (ngày, 1–365)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (!validationError.isNullOrBlank()) {
            Text(validationError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }
}

private fun defaultMaintenanceDueOn(monthsAhead: Int = 6): String {
    val calendar = java.util.Calendar.getInstance().apply {
        add(java.util.Calendar.MONTH, monthsAhead)
    }
    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(calendar.time)
}
