package com.tanh.homecare_mobile.feature.customer.activity

import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import com.tanh.homecare_mobile.core.format.formatPartSourceLabel
import com.tanh.homecare_mobile.core.format.formatPartsWarrantyStatusLabel
import com.tanh.homecare_mobile.core.format.formatWarrantyCategoryLabel
import com.tanh.homecare_mobile.core.format.formatWarrantyClaimStatusLabel
import com.tanh.homecare_mobile.core.tracking.HcTrackingTimelineCard
import com.tanh.homecare_mobile.core.tracking.resolveServiceTrackingSummary

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcStatusBadgeColors
import com.tanh.homecare_mobile.ui.theme.StatusDomain
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingTimeWindow
import com.tanh.homecare_mobile.feature.customer.service_booking.QuotationDto
import com.tanh.homecare_mobile.feature.customer.service_booking.RepairAppointmentSheet
import com.tanh.homecare_mobile.feature.customer.service_booking.formatQuotationPrice
import com.tanh.homecare_mobile.feature.customer.household.HouseholdViewModel
import com.tanh.homecare_mobile.feature.customer.review.ReviewDto
import com.tanh.homecare_mobile.feature.customer.review.ReviewRepository
import com.tanh.homecare_mobile.ui.components.HcAdaptiveButtonRow
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcSingleLineText
import androidx.compose.material3.OutlinedTextField
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDetailScreen(
    bookingId: String,
    viewModel: CustomerActivityViewModel,
    onBackClick: () -> Unit,
    onNavigateToReview: (bookingId: String) -> Unit,
    householdViewModel: HouseholdViewModel? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val householdState = householdViewModel?.uiState?.collectAsState()?.value
    val activeDevices = remember(householdState?.allDevices, householdState?.devices) {
        val source = householdState?.allDevices?.ifEmpty { householdState.devices }.orEmpty()
        source.filter { !it.isArchived }
    }
    val reviewRepo = remember { ReviewRepository() }
    var existingReview by remember { mutableStateOf<ReviewDto?>(null) }
    var showLinkDeviceSheet by remember { mutableStateOf(false) }
    var showNoShowSheet by remember { mutableStateOf(false) }
    var noShowReason by remember { mutableStateOf("") }
    var showRevisionSheet by remember { mutableStateOf(false) }
    var revisionReason by remember { mutableStateOf("") }
    var showDisputeSheet by remember { mutableStateOf(false) }
    var disputeDescription by remember { mutableStateOf("") }
    var showWarrantyClaimSheet by remember { mutableStateOf(false) }
    var claimCategory by remember { mutableStateOf("WORKMANSHIP") }
    var claimDescription by remember { mutableStateOf("") }
    var showRescheduleSheet by remember { mutableStateOf(false) }
    var showFreeRescheduleSheet by remember { mutableStateOf(false) }
    var rejectingRevisedQuote by remember { mutableStateOf<QuotationDto?>(null) }
    var revisedQuoteRejectReason by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(bookingId) {
        viewModel.loadBookingDetail(bookingId)
    }

    LaunchedEffect(showLinkDeviceSheet) {
        if (showLinkDeviceSheet) {
            householdViewModel?.loadAllOwnerDevices()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    val booking = uiState.selectedBooking

    if (showWarrantyClaimSheet && booking != null) {
        HcFormBottomSheet(
            title = "Gửi yêu cầu bảo hành (0 đ)",
            subtitle = "Chọn loại bảo hành và mô tả sự cố tái phát. Đối tác phải phản hồi trong vòng 48 giờ.",
            hasUnsavedChanges = claimDescription.isNotBlank(),
            confirmLabel = "Gửi yêu cầu bảo hành",
            onDismiss = {
                showWarrantyClaimSheet = false
                claimDescription = ""
            },
            onConfirm = {
                viewModel.submitWarrantyClaim(
                    bookingId = booking.id,
                    warrantyCategory = claimCategory,
                    issueDescription = claimDescription.trim().ifBlank { "Lỗi tái phát sau sửa chữa" }
                ) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Đã gửi yêu cầu bảo hành tới đối tác")
                    }
                }
                showWarrantyClaimSheet = false
                claimDescription = ""
            }
        ) {
            HcAdaptiveButtonRow(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { claimCategory = "WORKMANSHIP" }
                ) {
                    HcSingleLineText(if (claimCategory == "WORKMANSHIP") "✓ Tay nghề" else "Tay nghề")
                }
                OutlinedButton(
                    onClick = { claimCategory = "PARTS" }
                ) {
                    HcSingleLineText(if (claimCategory == "PARTS") "✓ Linh kiện" else "Linh kiện")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = claimDescription,
                onValueChange = { claimDescription = it },
                label = { Text("Mô tả sự cố tái phát") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showNoShowSheet && booking != null) {
        HcFormBottomSheet(
            title = "Báo thợ không đến",
            subtitle = "Phí khảo sát (nếu có) sẽ được miễn và yêu cầu sẽ mở lại để chọn đơn vị khác.",
            hasUnsavedChanges = noShowReason.isNotBlank(),
            confirmLabel = "Xác nhận báo cáo",
            onDismiss = {
                showNoShowSheet = false
                noShowReason = ""
            },
            onConfirm = {
                viewModel.reportTechnicianNoShow(
                    booking.id,
                    "REOPEN_FALLBACK",
                    noShowReason.trim().ifBlank { "Thợ không đến đúng hẹn" }
                )
                showNoShowSheet = false
                noShowReason = ""
            }
        ) {
            OutlinedTextField(
                value = noShowReason,
                onValueChange = { noShowReason = it },
                label = { Text("Ghi chú (tùy chọn)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
        }
    }

    if (showRevisionSheet && booking != null) {
        HcFormBottomSheet(
            title = "Yêu cầu chỉnh sửa lại",
            subtitle = "Tối đa 2 lần yêu cầu chỉnh sửa; đồng hồ tự nghiệm thu 7 ngày sẽ tạm dừng (D-11.3).",
            hasUnsavedChanges = revisionReason.isNotBlank(),
            confirmEnabled = revisionReason.isNotBlank(),
            confirmLabel = "Gửi yêu cầu sửa lại",
            onDismiss = {
                showRevisionSheet = false
                revisionReason = ""
            },
            onConfirm = {
                viewModel.requestRevision(booking.id, revisionReason.trim())
                showRevisionSheet = false
                revisionReason = ""
            }
        ) {
            OutlinedTextField(
                value = revisionReason,
                onValueChange = { revisionReason = it },
                label = { Text("Mô tả lỗi cần khắc phục *") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }
    }

    if (showDisputeSheet && booking != null) {
        HcFormBottomSheet(
            title = "Mở tranh chấp dịch vụ",
            subtitle = "Toàn bộ bằng chứng sẽ được bảo toàn để Admin HomeCare đối chiếu và hỗ trợ xử lý (D-07, D-11.4).",
            hasUnsavedChanges = disputeDescription.isNotBlank(),
            confirmEnabled = disputeDescription.isNotBlank(),
            confirmLabel = "Gửi tranh chấp",
            onDismiss = {
                showDisputeSheet = false
                disputeDescription = ""
            },
            onConfirm = {
                viewModel.openDispute(booking.id, "QUALITY_ISSUE", disputeDescription.trim())
                showDisputeSheet = false
                disputeDescription = ""
            }
        ) {
            OutlinedTextField(
                value = disputeDescription,
                onValueChange = { disputeDescription = it },
                label = { Text("Nội dung tranh chấp *") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }
    }

    if (showLinkDeviceSheet && booking != null) {
        ModalBottomSheet(onDismissRequest = { showLinkDeviceSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Chọn thiết bị để gắn lịch sử dịch vụ",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                if (householdState?.isLoadingAllDevices == true && activeDevices.isEmpty()) {
                    HcListSkeleton(itemCount = 2, itemHeight = 64.dp)
                } else if (activeDevices.isEmpty()) {
                    Text(
                        text = "Bạn chưa có thiết bị đang sử dụng nào. Hãy thêm thiết bị trong mục Thiết bị rồi quay lại gắn nhé.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    activeDevices.forEach { dev ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showLinkDeviceSheet = false
                                    viewModel.linkDeviceToBooking(booking.id, dev.id) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Đã gắn lịch dịch vụ vào ${dev.name}.")
                                        }
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(dev.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    val modelPart = dev.model?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                                    Text("${dev.brand}$modelPart", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showFreeRescheduleSheet && booking != null) {
        val initialWindow = if (!booking.preferredStart.isNullOrBlank() && !booking.preferredEnd.isNullOrBlank()) {
            BookingTimeWindow(booking.preferredStart, booking.preferredEnd)
        } else null
        RepairAppointmentSheet(
            minimumRepairTime = null,
            initialWindow = initialWindow,
            onDismiss = { showFreeRescheduleSheet = false },
            onSelect = { window ->
                showFreeRescheduleSheet = false
                viewModel.freeReschedule(booking.id, window.start, window.end, "Khách chọn đổi lịch miễn phí")
            }
        )
    }

    if (showRescheduleSheet && booking != null) {
        val initialWindow = if (!booking.preferredStart.isNullOrBlank() && !booking.preferredEnd.isNullOrBlank()) {
            BookingTimeWindow(booking.preferredStart, booking.preferredEnd)
        } else null
        RepairAppointmentSheet(
            minimumRepairTime = null,
            initialWindow = initialWindow,
            onDismiss = { showRescheduleSheet = false },
            onSelect = { window ->
                showRescheduleSheet = false
                viewModel.requestReschedule(booking.id, window.start, window.end)
            }
        )
    }

    val targetRejectRevised = rejectingRevisedQuote
    if (targetRejectRevised != null && booking != null) {
        HcFormBottomSheet(
            title = stringResource(R.string.booking_revised_quote_reject_title),
            hasUnsavedChanges = revisedQuoteRejectReason.isNotBlank(),
            confirmEnabled = revisedQuoteRejectReason.isNotBlank() && !uiState.isSubmittingRevisedQuote,
            confirmLabel = stringResource(R.string.quotation_confirm_reject),
            onDismiss = {
                rejectingRevisedQuote = null
                revisedQuoteRejectReason = ""
            },
            onConfirm = {
                viewModel.rejectRevisedQuotation(booking.id, targetRejectRevised.id, revisedQuoteRejectReason.trim())
                rejectingRevisedQuote = null
                revisedQuoteRejectReason = ""
            }
        ) {
            OutlinedTextField(
                value = revisedQuoteRejectReason,
                onValueChange = { revisedQuoteRejectReason = it },
                label = { Text(stringResource(R.string.booking_revised_quote_reject_reason)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }
    }

    LaunchedEffect(bookingId, booking?.status) {
        if (booking?.purpose != "DIAGNOSTIC" && (booking?.status == "ACCEPTED" || booking?.status == "COMPLETED")) {
            reviewRepo.getServiceReviewByBooking(bookingId).onSuccess { found ->
                existingReview = found?.takeIf { it.status != "DELETED" }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.activity_booking_detail)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        if (booking == null) {
            HcDetailSkeleton(modifier = Modifier.fillMaxSize().padding(paddingValues))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Tiến trình tracking liên mạch
                item {
                    val trackingSummary = resolveServiceTrackingSummary(
                        priceType = if (booking.purpose == "DIAGNOSTIC" || uiState.revisedQuotations.isNotEmpty()) "QUOTE_REQUIRED" else "FIXED",
                        requiresOnsiteSurvey = booking.purpose == "DIAGNOSTIC",
                        requestStatus = null,
                        diagnosticStatus = if (booking.purpose == "DIAGNOSTIC") booking.status else null,
                        bookingStatus = booking.status,
                        hasDiagnosticBooking = booking.purpose == "DIAGNOSTIC",
                        pendingRescheduleBy = booking.pendingRescheduleBy
                    )
                    HcTrackingTimelineCard(summary = trackingSummary)
                }

                // Trạng thái đơn đặt
                item {
                    Card(
                        shape = RoundedCornerShape(HcRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = HcStatusBadgeColors.forStatus(
                                        booking.status, StatusDomain.BOOKING
                                    ).labelVi,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                if (booking.isWarrantyClaim) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.hcSemanticColors.success, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.booking_warranty_zero_badge), color = MaterialTheme.hcSemanticColors.success, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text(text = com.tanh.homecare_mobile.core.format.formatBookingServiceName(booking.serviceName, booking.purpose), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(text = booking.displayAddress, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                uiState.payment?.takeIf { it.bookingId == booking.id }?.let { payment ->
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Thanh toán trực tiếp", style = MaterialTheme.typography.titleSmall)
                            Text("Chi phí của lịch · ${formatQuotationPrice(payment.expected)}")
                            Text("Đã ghi nhận thu · ${formatQuotationPrice(payment.collected)}")
                            if (payment.refunded > 0) Text("Đã hoàn · ${formatQuotationPrice(payment.refunded)}")
                            Text("Còn phải trả · ${formatQuotationPrice(payment.outstanding)}", fontWeight = FontWeight.SemiBold)
                            payment.entries.forEach { entry ->
                                val action = if (entry.refundOf == null) "Thu tiền" else "Hoàn tiền"
                                val method = if (entry.method == "CASH") "Tiền mặt" else "Chuyển khoản"
                                Text("$action · $method · ${formatQuotationPrice(entry.amount)}",
                                    style = MaterialTheme.typography.bodySmall)
                                formatLocalBookingTime(entry.confirmedAt)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }

                booking.completionSummary?.takeIf { it.isNotBlank() }?.let { summary ->
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Tóm tắt nghiệm thu", style = MaterialTheme.typography.titleSmall)
                                Text(summary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                if (booking.status in PARTS_VISIBLE_BOOKING_STATUSES) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Linh kiện đã sử dụng", style = MaterialTheme.typography.titleSmall)
                            when {
                                uiState.isLoadingPartsUsage -> CircularProgressIndicator(Modifier.size(22.dp))
                                uiState.partsUsageError != null -> Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Không thể tải danh sách linh kiện", color = MaterialTheme.colorScheme.error)
                                    IconButton(onClick = { viewModel.loadBookingDetail(booking.id) }) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Tải lại linh kiện")
                                    }
                                }
                                uiState.partsUsage.isEmpty() -> Text(
                                    "Chưa ghi nhận linh kiện cho lịch này.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                else -> uiState.partsUsage.forEach { part ->
                                    val sourceLabel = formatPartSourceLabel(part.partSource)
                                    Text("${part.partName} · SL ${part.quantity}${sourceLabel?.let { " · $it" }.orEmpty()}")
                                    formatPartsWarrantyStatusLabel(part.partsWarrantyStatus)?.let { warrantyText ->
                                        Text("Bảo hành linh kiện: $warrantyText", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                if (booking.status in listOf("ACCEPTED", "COMPLETED")) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Yêu cầu bảo hành", style = MaterialTheme.typography.titleSmall)
                            when {
                                uiState.isLoadingWarrantyClaims -> CircularProgressIndicator(Modifier.size(22.dp))
                                uiState.warrantyClaimsError != null -> Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Không thể tải trạng thái bảo hành", color = MaterialTheme.colorScheme.error)
                                    IconButton(onClick = { viewModel.loadBookingDetail(booking.id) }) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Tải lại bảo hành")
                                    }
                                }
                                uiState.warrantyClaims.isEmpty() -> Text(
                                    "Chưa có yêu cầu bảo hành cho lịch này.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                else -> uiState.warrantyClaims.forEach { claim ->
                                    Text(
                                        text = "${formatWarrantyCategoryLabel(claim.warrantyCategory)} · ${formatWarrantyClaimStatusLabel(claim.claimStatus)}",
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(claim.issueDescription, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // Thông tin thợ kỹ thuật nếu đã được gán
                item {
                    Text("Kỹ thuật viên phụ trách", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val confirmedTechName = booking.assignedTechnicianName?.takeIf { booking.isTechnicianConfirmed }
                                Text(
                                    text = when {
                                        confirmedTechName != null -> confirmedTechName
                                        booking.assignmentStatus.equals("UNFULFILLABLE", ignoreCase = true) ->
                                            "Chưa tìm được kỹ thuật viên thay thế"
                                        booking.status == "ASSIGNED" ->
                                            "Đang chờ kỹ thuật viên xác nhận"
                                        else -> "Đang chờ đơn vị điều phối kỹ thuật viên"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = when {
                                        confirmedTechName != null -> "Kỹ thuật viên đã xác nhận nhận việc"
                                        booking.assignmentStatus.equals("REASSIGNING", ignoreCase = true) ->
                                            "Hệ thống đang tìm kỹ thuật viên thay thế phù hợp"
                                        booking.assignmentStatus.equals("UNFULFILLABLE", ignoreCase = true) ->
                                            booking.reassignmentReason ?: "Bạn có thể đổi lịch miễn phí hoặc hủy lịch"
                                        booking.status == "ASSIGNED" ->
                                            "Tên kỹ thuật viên sẽ được xác nhận ngay khi thợ chấp nhận lịch"
                                        else -> "Đơn vị tiếp nhận sẽ phân công kỹ thuật viên phù hợp"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Tiến độ công việc (Work Updates)
                item {
                    Text("Tiến độ công việc tại nhà", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                if (booking.workUpdates.isEmpty()) {
                    item {
                        Text("Chưa có cập nhật mới từ thợ kỹ thuật.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(booking.workUpdates, key = { it.id }) { wu ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.hcSemanticColors.success, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(text = wu.displayKindVi, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        if (!wu.note.isNullOrBlank()) {
                                            Text(text = wu.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                if (wu.evidence.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        wu.evidence.forEach { ev ->
                                            val previewUrl = ev.signedUrl?.takeIf { it.isNotBlank() }
                                            if (previewUrl != null) {
                                                EvidenceThumbnail(
                                                    signedUrl = previewUrl,
                                                    onRetry = { viewModel.loadBookingDetail(booking.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                                val extraCost = wu.extraCost
                                if (extraCost != null && extraCost > 0L) {
                                    val formattedExtra = String.format(java.util.Locale.GERMANY, "%,d ₫", extraCost)
                                    Text(
                                        text = stringResource(R.string.activity_extra_cost, formattedExtra),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (wu.extraCostStatus == "PENDING_APPROVAL") {
                                        HcAdaptiveButtonRow(modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = { viewModel.approveExtraCost(booking.id, wu.id, true) }
                                            ) {
                                                HcSingleLineText("Đồng ý")
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.approveExtraCost(booking.id, wu.id, false, "Khách hàng từ chối") }
                                            ) {
                                                HcSingleLineText("Từ chối")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.revisedQuotations.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.booking_revised_quote_section),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    items(uiState.revisedQuotations, key = { "rq-${it.id}" }) { quote ->
                        val statusLabelRes = when (quote.status) {
                            "SENT" -> R.string.quotation_pending
                            "ACCEPTED" -> R.string.quotation_accepted
                            "REJECTED" -> R.string.quotation_rejected
                            "EXPIRED" -> R.string.quotation_expired
                            else -> R.string.quotation_unavailable
                        }
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${stringResource(R.string.quotation_revised)} v${quote.version}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = stringResource(statusLabelRes),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                quote.revisionReason?.takeIf { it.isNotBlank() }?.let { reason ->
                                    Text(reason, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                quote.items.forEach { line ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.quotation_line_quantity, line.description, line.quantity),
                                            fontSize = 13.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = formatQuotationPrice(line.lineTotal),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.quotation_total),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = formatQuotationPrice(quote.totalDueAfterCredit),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (quote.status == "SENT") {
                                    HcAdaptiveButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { viewModel.acceptRevisedQuotation(booking.id, quote.id, quote.version) },
                                            enabled = !uiState.isSubmittingRevisedQuote
                                        ) { HcSingleLineText("Đồng ý") }
                                        OutlinedButton(
                                            onClick = { rejectingRevisedQuote = quote },
                                            enabled = !uiState.isSubmittingRevisedQuote
                                        ) { HcSingleLineText("Từ chối") }
                                    }
                                }
                            }
                        }
                    }
                }

                // Đổi lịch hẹn (REQUESTED, ASSIGNED, WAITING_FOR_PARTS)
                if (booking.status in listOf("REQUESTED", "ASSIGNED", "WAITING_FOR_PARTS") &&
                    booking.workUpdates.none { it.kind.equals("ARRIVED", ignoreCase = true) } &&
                    !booking.pendingRescheduleStart.isNullOrBlank()
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.activity_reschedule, formatLocalBookingTime(booking.pendingRescheduleStart).orEmpty()),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                if (booking.pendingRescheduleBy == "CUSTOMER") {
                                    Text(
                                        text = stringResource(R.string.booking_reschedule_waiting_partner),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                } else {
                                    HcAdaptiveButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { viewModel.confirmReschedule(booking.id, true) }
                                        ) { HcSingleLineText("Đồng ý") }
                                        OutlinedButton(
                                            onClick = { viewModel.confirmReschedule(booking.id, false, "Không phù hợp") }
                                        ) { HcSingleLineText("Từ chối") }
                                    }
                                }
                            }
                        }
                    }
                }

                val isUnfulfillable = booking.freeRescheduleAvailable ||
                    booking.assignmentStatus.equals("UNFULFILLABLE", ignoreCase = true)
                if (isUnfulfillable) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Không có kỹ thuật viên thay thế cho khung giờ hiện tại",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                booking.reassignmentReason?.takeIf { it.isNotBlank() }?.let { reason ->
                                    Text(
                                        text = reason,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Button(
                                    onClick = { showFreeRescheduleSheet = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Đổi lịch miễn phí", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else if (com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator.canCustomerReschedule(booking) &&
                    booking.pendingRescheduleStart.isNullOrBlank()
                ) {
                    item {
                        OutlinedButton(
                            onClick = { showRescheduleSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(stringResource(R.string.booking_reschedule_action), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Nút Hủy lịch đặt nếu đang chờ / mới phân công (chưa check-in arrived)
                if (com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator.canCustomerCancel(booking)) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        if (booking.status == "ASSIGNED") {
                            OutlinedButton(
                                onClick = { showNoShowSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Báo thợ không đến (Miễn phí khảo sát)", fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        OutlinedButton(
                            onClick = { viewModel.cancelBooking(booking.id) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Hủy lịch đặt dịch vụ", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Nghiệm thu / Chỉnh sửa / Tranh chấp (Feature 4: D-11, D-27)
                if (booking.status == "COMPLETED_PENDING_ACCEPTANCE") {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Chờ bạn xác nhận nghiệm thu (7 ngày)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Button(
                                    onClick = { viewModel.acceptBooking(booking.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.activity_accept_work))
                                }
                                HcAdaptiveButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { showRevisionSheet = true }
                                    ) { HcSingleLineText("Yêu cầu sửa lại") }
                                    OutlinedButton(
                                        onClick = { showDisputeSheet = true },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) { HcSingleLineText("Mở tranh chấp") }
                                }
                            }
                        }
                    }
                }

                if (booking.status == "ACCEPTED") {
                    item {
                        val activation = uiState.warrantySnapshots?.activationSnapshot
                        val latestCommit = uiState.warrantySnapshots?.commitmentSnapshots?.lastOrNull()
                        if (activation != null || latestCommit != null) {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Chế độ bảo hành đã kích hoạt",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    val workDays = activation?.workmanshipDurationDays ?: latestCommit?.workmanshipDurationDays ?: 0
                                    Text(
                                        text = "Bảo hành tay nghề: $workDays ngày",
                                        fontSize = 13.sp
                                    )
                                    activation?.endsAt?.let { ends ->
                                        Text(
                                            text = "Hiệu lực đến: ${formatLocalBookingTime(ends) ?: ends}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (activation?.materialDiscrepancy == true) {
                                        Text(
                                            text = "Cảnh báo chênh lệch bảo hành: ${activation.discrepancySummary ?: "Thời hạn thực tế thấp hơn cam kết ban đầu"}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { showWarrantyClaimSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Yêu cầu hỗ trợ bảo hành", fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showDisputeSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Mở tranh chấp sau nghiệm thu (trong 30 ngày)", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Gắn bù thiết bị cho booking đã nghiệm thu (BR-CARE-02, D-31)
                if (booking.status == "ACCEPTED" && booking.deviceId.isNullOrBlank() && householdViewModel != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Chưa gắn thiết bị vào nhật ký chăm sóc",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Gắn lịch dịch vụ đã nghiệm thu này vào một thiết bị đang sử dụng để lưu nhật ký chăm sóc tự động.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Button(
                                    onClick = { showLinkDeviceSheet = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Gắn vào thiết bị")
                                }
                            }
                        }
                    }
                }

                // Nút Đánh giá nếu đã nghiệm thu / hoàn thành
                if (booking.purpose != "DIAGNOSTIC" && (booking.status == "ACCEPTED" || booking.status == "COMPLETED")) {
                    item {
                        Spacer(Modifier.height(10.dp))
                        if (existingReview != null) {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.hcSemanticColors.warningContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Đánh giá của bạn: ${existingReview!!.rating}/5 sao",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    if (existingReview!!.comment.isNotBlank()) {
                                        Text(
                                            text = existingReview!!.comment,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Button(
                            onClick = { onNavigateToReview(booking.id) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (existingReview != null) "Chỉnh sửa / xóa đánh giá" else "Đánh giá chất lượng dịch vụ"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvidenceThumbnail(
    signedUrl: String,
    onRetry: () -> Unit
) {
    val resolvedUrl = remember(signedUrl) {
        val baseUrl = runCatching {
            com.tanh.homecare_mobile.core.network.HomeCareApiClient.getRetrofit().baseUrl().toString()
        }.getOrDefault(com.tanh.homecare_mobile.BuildConfig.API_BASE_URL)
        com.tanh.homecare_mobile.core.media.resolveMediaUrl(signedUrl, baseUrl)
    }
    var isImageLoading by remember(resolvedUrl) { mutableStateOf(true) }
    var loadFailed by remember(resolvedUrl) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = loadFailed) {
                loadFailed = false
                isImageLoading = true
                onRetry()
            },
        contentAlignment = Alignment.Center
    ) {
        if (!loadFailed) {
            coil3.compose.AsyncImage(
                model = resolvedUrl,
                contentDescription = "Ảnh minh chứng công việc",
                onLoading = { isImageLoading = true },
                onSuccess = {
                    isImageLoading = false
                    loadFailed = false
                },
                onError = {
                    isImageLoading = false
                    loadFailed = true
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (isImageLoading && !loadFailed) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp
            )
        } else if (loadFailed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = "Không tải được ảnh, chạm để làm mới",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
