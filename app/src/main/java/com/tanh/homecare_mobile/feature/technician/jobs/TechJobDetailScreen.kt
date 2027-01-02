package com.tanh.homecare_mobile.feature.technician.jobs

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.core.format.formatBookingServiceName
import com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator
import com.tanh.homecare_mobile.ui.components.HcAdaptiveButtonRow
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcErrorView
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTypography
import com.tanh.homecare_mobile.ui.theme.StatusDomain
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechJobDetailScreen(
    bookingId: String,
    viewModel: TechnicianJobViewModel,
    onNavigateBack: () -> Unit,
    onOpenExecutionSheet: (actionKind: String) -> Unit,
    onNavigateToTimeline: (bookingId: String) -> Unit,
    onOpenIssueMedia: (mediaId: String) -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val job = uiState.activeJob?.takeIf { it.id == bookingId }
    var showDeclineDialog by remember(job?.id, job?.assignmentGeneration) { mutableStateOf(false) }
    var declineReason by remember(job?.id, job?.assignmentGeneration) { mutableStateOf("") }
    var showMoreActionsMenu by remember { mutableStateOf(false) }

    val lockedStatuses = setOf(
        "COMPLETED",
        "COMPLETED_PENDING_ACCEPTANCE",
        "ACCEPTED",
        "CUSTOMER_NO_SHOW",
        "CLOSED_UNRESOLVED"
    )
    val completedStepsForActions = job?.let { TechnicianWorkflowValidator.resolveCompletedStepCount(it) } ?: 0
    val isPendingOffer = job != null && TechnicianWorkflowValidator.hasPendingOffer(job)
    val isPlannedAssignment = job != null &&
        job.status == "ASSIGNED" &&
        job.assignmentStatus.equals("PLANNED", ignoreCase = true)
    val canReleaseCommittedShift = job != null &&
        job.status == "ASSIGNED" &&
        job.assignmentStatus.equals("COMMITTED", ignoreCase = true) &&
        completedStepsForActions == 0
    val canWork = job != null && TechnicianWorkflowValidator.canWorkOnAssignment(job)
    val hasSecondaryMenu = job != null && !uiState.isSubmittingAction &&
        job.status !in lockedStatuses &&
        (canReleaseCommittedShift || (canWork && completedStepsForActions >= 1 && job.purpose != "DIAGNOSTIC"))

    if (showDeclineDialog && job != null && (isPendingOffer || canReleaseCommittedShift)) {
        AlertDialog(
            onDismissRequest = { showDeclineDialog = false },
            title = {
                Text(
                    if (canReleaseCommittedShift) "Hủy nhận ca / Trả ca" else "Từ chối nhận ca",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hệ thống sẽ tự động điều phối cho kỹ thuật viên phù hợp khác nếu trong thời hạn.")
                    OutlinedTextField(
                        value = declineReason,
                        onValueChange = { declineReason = it },
                        label = { Text("Lý do (tùy chọn)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isSubmittingAction,
                    onClick = {
                        showDeclineDialog = false
                        viewModel.declineJobOffer(
                            job.id, job.assignmentGeneration, declineReason.ifBlank { null }, onNavigateBack
                        )
                    }
                ) {
                    Text(
                        if (canReleaseCommittedShift) "Xác nhận trả ca" else "Xác nhận từ chối",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeclineDialog = false }) { Text("Đóng") }
            }
        )
    }

    LaunchedEffect(bookingId) {
        viewModel.loadJobDetail(bookingId)
    }

    LaunchedEffect(uiState.actionSuccessMessage, uiState.errorMessage) {
        uiState.actionSuccessMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (job?.purpose == "DIAGNOSTIC") "Lịch khảo sát" else "Chi tiết công việc", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IconButton(onClick = { onNavigateToTimeline(bookingId) }) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Nhật ký audit",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    if (hasSecondaryMenu) {
                        Box {
                            IconButton(onClick = { showMoreActionsMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Thao tác khác",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreActionsMenu,
                                onDismissRequest = { showMoreActionsMenu = false }
                            ) {
                                if (canReleaseCommittedShift) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Hủy nhận ca / Trả ca",
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            showDeclineDialog = true
                                        }
                                    )
                                }
                                if (canWork && completedStepsForActions >= 1 && job.purpose != "DIAGNOSTIC") {
                                    DropdownMenuItem(
                                        text = { Text("Thêm ghi chú hiện trường") },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            onOpenExecutionSheet("NOTE")
                                        }
                                    )
                                    if (job.status == "IN_PROGRESS") {
                                        DropdownMenuItem(
                                            text = { Text("Tạm hoãn · Chờ linh kiện") },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                onOpenExecutionSheet("WAITING_FOR_PARTS")
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Báo khách vắng mặt") },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            onOpenExecutionSheet("CUSTOMER_NO_SHOW")
                                        }
                                    )
                                }
                            }
                        }
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        bottomBar = {
            if (isPlannedAssignment) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 10.dp,
                    shadowElevation = 10.dp
                ) {
                    Text(
                        text = "Phân công đang ở trạng thái dự kiến (PLANNED). Nút nhận/từ chối ca sẽ tự động mở trong vòng 24 giờ trước giờ hẹn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.hcSemanticColors.warning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.md)
                    )
                }
            } else if (isPendingOffer) {
                val pendingJob = checkNotNull(job)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 10.dp,
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        Text(
                            text = pendingJob.offerExpiresAt?.let {
                                "Lệnh chờ xác nhận • Hạn phản hồi: ${com.tanh.homecare_mobile.core.format.formatLocalBookingTime(it) ?: it}"
                            } ?: "Lệnh chờ bạn xác nhận nhận việc",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.hcSemanticColors.warning
                        )
                        HcAdaptiveButtonRow(
                            horizontalSpacing = HcSpacing.sm,
                            verticalSpacing = HcSpacing.sm,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HcOutlinedButton(
                                text = "Từ chối ca",
                                onClick = { showDeclineDialog = true },
                                enabled = !uiState.isSubmittingAction
                            )
                            HcPrimaryButton(
                                text = "Nhận việc",
                                onClick = { viewModel.acceptJobOffer(pendingJob.id, pendingJob.assignmentGeneration) },
                                isLoading = uiState.isSubmittingAction
                            )
                        }
                    }
                }
            } else if (job?.purpose == "DIAGNOSTIC") {
                val surveyAction = TechnicianWorkflowValidator.nextSurveyAction(job)
                if (surveyAction != null ||
                    job.status == "COMPLETED" ||
                    (TechnicianWorkflowValidator.hasSurveyResult(job) && job.status in setOf("IN_PROGRESS", "WAITING_FOR_PARTS"))
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 10.dp,
                        shadowElevation = 10.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(HcSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                        ) {
                            if (surveyAction != null) {
                                HcPrimaryButton(
                                    text = if (surveyAction == "ARRIVED") "Xác nhận đã đến nơi" else "Hoàn tất khảo sát",
                                    onClick = { onOpenExecutionSheet(surveyAction) },
                                    enabled = !uiState.isSubmittingAction,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (job.status == "COMPLETED") {
                                Text("Đã hoàn tất khảo sát · Tổ chức phụ trách báo giá", style = MaterialTheme.typography.titleSmall)
                            } else {
                                Text("Chờ tổ chức gửi báo giá", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            } else if (job != null && (canWork || job.status in lockedStatuses)) {
                val completedStepCount = TechnicianWorkflowValidator.resolveCompletedStepCount(job)
                val nextActionKind = TechnicianWorkflowValidator.resolveNextActionKind(job)

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 10.dp,
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        if (completedStepCount >= 4 || job.status in lockedStatuses) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.hcSemanticColors.successContainer)
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.hcSemanticColors.success)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when (job.status) {
                                            "COMPLETED_PENDING_ACCEPTANCE" -> "Đã gửi nghiệm thu — đang chờ khách xác nhận"
                                            "CUSTOMER_NO_SHOW" -> "Đã ghi nhận khách vắng mặt (0 đ)"
                                            "CLOSED_UNRESOLVED" -> "Đã đóng hồ sơ chưa giải quyết"
                                            else -> "Đã nghiệm thu & Hoàn tất toàn bộ quy trình"
                                        },
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.hcSemanticColors.success
                                    )
                                }
                            }
                        } else if (job.status == "WAITING_FOR_PARTS") {
                            Text(
                                text = "Đang tạm hoãn chờ linh kiện. Khi đã có hàng hoặc khách duyệt phát sinh, bấm để tiếp tục sửa.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.hcSemanticColors.warning,
                                fontWeight = FontWeight.SemiBold
                            )
                            HcPrimaryButton(
                                text = "Tiếp tục sửa chữa",
                                onClick = { viewModel.resumeFromWaitingForParts(job.id) },
                                isLoading = uiState.isSubmittingAction,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            HcPrimaryButton(
                                text = when (nextActionKind) {
                                    "ARRIVED" -> "B1: Đã đến nơi"
                                    "DIAGNOSED" -> "B2: Chẩn đoán & Báo giá"
                                    "IN_PROGRESS" -> "B3: Bắt đầu sửa"
                                    else -> "B4: Gửi nghiệm thu"
                                },
                                onClick = { onOpenExecutionSheet(nextActionKind) },
                                enabled = !uiState.isSubmittingAction,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        val detailError = uiState.detailLoadError?.takeIf { uiState.detailErrorBookingId == bookingId }
        val isLoadingCurrentJob = (uiState.isLoadingDetail || uiState.isLoading) && job == null && detailError == null
        if (isLoadingCurrentJob) {
            HcDetailSkeleton(modifier = Modifier.fillMaxSize().padding(paddingValues))
        } else if (job != null) {
            val completedSteps = TechnicianWorkflowValidator.resolveCompletedStepCount(job)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
            ) {
                // 1. 4-Step Field Progress Stepper Card
                if (job.purpose != "DIAGNOSTIC") FieldWorkflowStepperCard(
                    completedSteps = completedSteps,
                    onStepClick = { stepKind ->
                        if (canWork && !uiState.isSubmittingAction && job.status !in lockedStatuses &&
                            job.status != "WAITING_FOR_PARTS" &&
                            stepKind == TechnicianWorkflowValidator.resolveNextActionKind(job)
                        ) {
                            onOpenExecutionSheet(stepKind)
                        }
                    }
                )

                if (job.purpose == "DIAGNOSTIC") {
                    Text(
                        if (job.quotedPrice > 0) "Phí khảo sát niêm yết · ${job.formattedPrice}" else "Khảo sát miễn phí",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                // 2. Status & Pricing Header Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                            Text(
                                text = formatBookingServiceName(job.serviceName, job.purpose),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            HcStatusBadge(status = job.status, domain = StatusDomain.BOOKING)
                        }

                        if (!job.preferredStart.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Khung giờ hẹn: ${com.tanh.homecare_mobile.core.format.formatLocalBookingTime(job.preferredStart) ?: job.preferredStart}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(HcSpacing.sm))

                        if (job.purpose != "DIAGNOSTIC") Text(
                            text = "Tổng thu dự kiến (gồm phát sinh): ${job.formattedPrice}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                // 3. Address & Safe Navigation Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(HcSpacing.md)) {
                        Text(
                            text = "ĐỊA ĐIỂM TÁC NGHIỆP & LIÊN HỆ KHÁCH",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(HcSpacing.sm))

                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = job.address,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(HcSpacing.md))

                        val customerPhone = job.addressSnapshot?.phoneNumber?.trim().orEmpty()
                        HcAdaptiveButtonRow(
                            horizontalSpacing = HcSpacing.sm,
                            verticalSpacing = HcSpacing.sm,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HcOutlinedButton(
                                text = "Dẫn đường",
                                onClick = { openMapsForBooking(context, job) }
                            )
                            HcOutlinedButton(
                                text = "Gọi khách",
                                onClick = { dialCustomerForBooking(context, job) },
                                enabled = customerPhone.isNotBlank()
                            )
                        }
                    }
                }

                // 4. Problem & Device Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(HcSpacing.md)) {
                        Text(
                            text = "THÔNG TIN THIẾT BỊ & HIỆN TRẠNG BÁO HỎNG",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                        Text(
                            text = if (!job.notes.isNullOrBlank()) job.notes else "Không có ghi chú thêm từ khách hàng.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (job.issueMediaIds.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(HcSpacing.xs))
                            Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                                Text(
                                    text = "Ảnh sự cố khách hàng (${job.issueMediaIds.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                job.issueMediaIds.forEachIndexed { index, mediaId ->
                                    TextButton(onClick = { onOpenIssueMedia(mediaId) }) {
                                        Text("Mở ảnh #${index + 1}")
                                    }
                                }
                            }
                        }

                        if (!job.deviceType.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(HcSpacing.sm))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Danh mục thiết bị: ${com.tanh.homecare_mobile.core.format.formatBookingServiceName(job.deviceType)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // 4b. Parts Requests & Installed Usage Card
                if (job.purpose != "DIAGNOSTIC" &&
                    (uiState.partsRequests.isNotEmpty() || uiState.partsUsage.isNotEmpty() || job.status == "WAITING_FOR_PARTS")
                ) {
                    val canRecordPartUsageNow = job.status in setOf("IN_PROGRESS", "WAITING_FOR_PARTS", "REVISION_REQUESTED")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(HcSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "LINH KIỆN & VẬT TƯ THAY THẾ",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (uiState.partsRequests.isNotEmpty()) {
                                uiState.partsRequests.forEach { req ->
                                    val statusLabel = when (req.status) {
                                        "PENDING_PROVIDER_APPROVAL" -> "Chờ đơn vị duyệt"
                                        "PROVIDER_APPROVED" -> "Đã duyệt — sẵn sàng lắp"
                                        "PROVIDER_REJECTED" -> "Đơn vị từ chối"
                                        "CUSTOMER_PART_REFUSED" -> "Từ chối đồ khách"
                                        "USED" -> "Đã lắp đặt"
                                        "CANCELLED" -> "Đã hủy"
                                        else -> req.status
                                    }
                                    val sourceLabel = when (req.partSource) {
                                        "PROVIDER_INVENTORY" -> "Kho đối tác"
                                        "PROVIDER_SUPPLIER" -> "NCC đối tác"
                                        "EXTERNAL_SUPPLIER" -> "Mua ngoài"
                                        "CUSTOMER_SUPPLIED" -> "Khách cung cấp"
                                        else -> req.partSource
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${req.partName} × ${req.quantity}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (req.status == "PROVIDER_APPROVED") {
                                                    MaterialTheme.hcSemanticColors.success
                                                } else if (req.status == "PROVIDER_REJECTED" || req.status == "CUSTOMER_PART_REFUSED") {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.secondary
                                                }
                                            )
                                        }
                                        val priceSuffix = req.unitPrice?.takeIf { it > 0L }?.let {
                                            " · " + String.format(Locale.GERMANY, "%,d ₫", it)
                                        }.orEmpty()
                                        Text(
                                            text = "Nguồn: $sourceLabel$priceSuffix",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!req.refusalReason.isNullOrBlank()) {
                                            Text(
                                                text = "Lý do: ${req.refusalReason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        if (canRecordPartUsageNow && req.status == "PROVIDER_APPROVED") {
                                            OutlinedButton(
                                                onClick = {
                                                    val wStatus = if (req.partSource == "CUSTOMER_SUPPLIED") "NONE" else "UNVERIFIED"
                                                    viewModel.recordPartsUsage(
                                                        bookingId = job.id,
                                                        partName = req.partName,
                                                        quantity = req.quantity,
                                                        partSource = req.partSource,
                                                        unitPrice = req.unitPrice,
                                                        partsWarrantyStatus = wStatus,
                                                        evidenceRef = req.evidenceRef,
                                                        partsRequestId = req.id
                                                    )
                                                },
                                                enabled = !uiState.isLoading && !uiState.isSubmittingAction,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 44.dp)
                                            ) {
                                                Text(
                                                    text = "Xác nhận đã lắp linh kiện này",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (uiState.partsUsage.isEmpty()) {
                                Text(
                                    text = "Chưa có yêu cầu linh kiện. Mở bước hiện trường để gửi yêu cầu hoặc ghi nhận lắp đặt.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (uiState.partsUsage.isNotEmpty()) {
                                Text(
                                    text = "Vật tư đã ghi nhận lắp (${uiState.partsUsage.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                uiState.partsUsage.forEach { usage ->
                                    val unitPriceText = usage.unitPrice?.takeIf { it > 0L }?.let {
                                        " · " + String.format(Locale.GERMANY, "%,d ₫", it)
                                    }.orEmpty()
                                    Text(
                                        text = "• ${usage.partName} × ${usage.quantity}$unitPriceText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Recent Work Updates & Audit Log Preview
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                            Text(
                                text = "BIÊN BẢN CẬP NHẬT TẠI HIỆN TRƯỜNG (${job.workUpdates.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onNavigateToTimeline(bookingId) }) {
                                Text("Nhật ký Audit")
                            }
                        }

                        if (job.workUpdates.isNotEmpty()) {
                            job.workUpdates.forEach { update ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = HcSpacing.sm)
                                        .clip(RoundedCornerShape(HcRadius.md))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(HcSpacing.md)
                                ) {
                                    Text(
                                        text = update.displayKindVi,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    if (!update.note.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = update.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Chưa có cập nhật. Bấm B1: Đã đến nơi khi tới nhà khách.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(bottom = HcSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HcErrorView(
                    message = detailError ?: stringResource(R.string.tech_job_detail_load_error),
                    onRetry = { viewModel.loadJobDetail(bookingId) },
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onNavigateBack) {
                    Text(text = stringResource(R.string.common_back))
                }
            }
        }
    }
}

@Composable
private fun FieldWorkflowStepperCard(
    completedSteps: Int,
    onStepClick: (String) -> Unit
) {
    val steps = listOf(
        Triple("ARRIVED", stringResource(R.string.tech_step_1_title), stringResource(R.string.tech_step_1_subtitle)),
        Triple("DIAGNOSED", stringResource(R.string.tech_step_2_title), stringResource(R.string.tech_step_2_subtitle)),
        Triple("IN_PROGRESS", stringResource(R.string.tech_step_3_title), stringResource(R.string.tech_step_3_subtitle)),
        Triple("COMPLETED", stringResource(R.string.tech_step_4_title), stringResource(R.string.tech_step_4_subtitle))
    )

    val semantic = MaterialTheme.hcSemanticColors
    val scheme = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(HcSpacing.md)) {
            Text(
                text = stringResource(R.string.tech_workflow_4_step_title),
                color = scheme.onSurfaceVariant,
                style = HcTypography.badgeLabel
            )
            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                steps.forEachIndexed { index, (kind, title, subtitle) ->
                    val isDone = index < completedSteps
                    val isCurrent = index == completedSteps

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isDone -> semantic.success
                                        isCurrent -> scheme.secondary
                                        else -> scheme.surfaceVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = scheme.onSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "${index + 1}",
                                    color = if (isCurrent) scheme.onSecondary else scheme.onSurfaceVariant,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(HcSpacing.sm))

                        Text(
                            text = title,
                            color = if (isDone || isCurrent) scheme.onSurface else scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = subtitle,
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
