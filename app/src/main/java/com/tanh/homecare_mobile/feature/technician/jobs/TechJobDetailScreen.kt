package com.tanh.homecare_mobile.feature.technician.jobs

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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTypography
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import androidx.core.net.toUri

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
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        bottomBar = {
            if (job?.purpose == "DIAGNOSTIC") {
                val surveyAction = TechnicianWorkflowValidator.nextSurveyAction(job)
                Surface {
                    Box(Modifier.fillMaxWidth().padding(HcSpacing.md)) {
                        if (surveyAction != null) {
                            HcPrimaryButton(
                                text = if (surveyAction == "ARRIVED") "Xác nhận đã đến nơi" else "Hoàn tất khảo sát",
                                onClick = { onOpenExecutionSheet(surveyAction) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (job.status == "COMPLETED") {
                            Text("Đã hoàn tất khảo sát · Tổ chức phụ trách báo giá", style = MaterialTheme.typography.titleSmall)
                        } else if (TechnicianWorkflowValidator.hasSurveyResult(job) &&
                            job.status in setOf("IN_PROGRESS", "WAITING_FOR_PARTS")) {
                            Text("Chờ tổ chức gửi báo giá", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                        HcOutlinedButton(
                            text = "Nhật ký Audit",
                            onClick = { onNavigateToTimeline(bookingId) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else if (job != null) {
                val completedStepCount = TechnicianWorkflowValidator.resolveCompletedStepCount(job)
                val nextActionKind = TechnicianWorkflowValidator.resolveNextActionKind(job)

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 10.dp,
                    shadowElevation = 10.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.md)
                    ) {
                        if (completedStepCount >= 4 || job.status in setOf("COMPLETED", "COMPLETED_PENDING_ACCEPTANCE", "ACCEPTED", "CUSTOMER_NO_SHOW", "CLOSED_UNRESOLVED")) {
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
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                                if (completedStepCount >= 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                                    ) {
                                        if (job.status == "IN_PROGRESS") {
                                            HcOutlinedButton(
                                                text = "Chờ linh kiện",
                                                onClick = { onOpenExecutionSheet("WAITING_FOR_PARTS") },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        HcOutlinedButton(
                                            text = "Khách vắng",
                                            onClick = { onOpenExecutionSheet("CUSTOMER_NO_SHOW") },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                                ) {
                                    if (completedStepCount >= 1) {
                                        HcOutlinedButton(
                                            text = "+ Ghi chú",
                                            onClick = { onOpenExecutionSheet("NOTE") },
                                            modifier = Modifier.weight(0.8f)
                                        )
                                    }
                                    HcPrimaryButton(
                                        text = when (nextActionKind) {
                                            "ARRIVED" -> "B1: Đã đến nơi"
                                            "DIAGNOSED" -> "B2: Chẩn đoán & Báo giá"
                                            "IN_PROGRESS" -> "B3: Bắt đầu sửa"
                                            else -> "B4: Gửi nghiệm thu"
                                        },
                                        onClick = { onOpenExecutionSheet(nextActionKind) },
                                        modifier = Modifier.weight(1.6f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                        HcOutlinedButton(
                            text = "Nhật ký Audit",
                            onClick = { onNavigateToTimeline(bookingId) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (uiState.isLoading && job == null) {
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
                val lockedStatuses = setOf(
                    "COMPLETED",
                    "COMPLETED_PENDING_ACCEPTANCE",
                    "ACCEPTED",
                    "CUSTOMER_NO_SHOW",
                    "CLOSED_UNRESOLVED"
                )
                if (job.purpose != "DIAGNOSTIC") FieldWorkflowStepperCard(
                    completedSteps = completedSteps,
                    onStepClick = { stepKind ->
                        if (job.status !in lockedStatuses &&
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
                                text = com.tanh.homecare_mobile.core.format.formatBookingServiceName(job.serviceName, job.purpose),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            HcStatusBadge(status = job.status, domain = com.tanh.homecare_mobile.ui.theme.StatusDomain.BOOKING)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            HcOutlinedButton(
                                text = "Dẫn đường",
                                onClick = { openMapsForBooking(context, job) },
                                modifier = Modifier.weight(1f)
                            )
                            HcOutlinedButton(
                                text = "Gọi khách",
                                onClick = { dialCustomerForBooking(context, job) },
                                modifier = Modifier.weight(1f),
                                enabled = customerPhone.isNotBlank()
                            )
                        }
                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                        HcOutlinedButton(
                            text = "Nhật ký Audit",
                            onClick = { onNavigateToTimeline(bookingId) },
                            modifier = Modifier.fillMaxWidth()
                        )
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
                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                        HcOutlinedButton(
                            text = "Nhật ký Audit",
                            onClick = { onNavigateToTimeline(bookingId) },
                            modifier = Modifier.fillMaxWidth()
                        )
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { onNavigateToTimeline(bookingId) }) {
                                Text("Nhật ký Audit", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Text(
                            text = "BIÊN BẢN CẬP NHẬT TẠI HIỆN TRƯỜNG (${job.workUpdates.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (job.workUpdates.isNotEmpty()) {
                            job.workUpdates.forEach { update ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(10.dp)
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
                                text = "Chưa có bước tác nghiệp nào được ghi nhận. Hãy bấm Check-in Đã đến nơi khi có mặt tại nhà khách.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                        HcOutlinedButton(
                            text = "Nhật ký Audit",
                            onClick = { onNavigateToTimeline(bookingId) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(90.dp))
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
        Triple("ARRIVED", "1. Đến nơi", "Check-in GPS"),
        Triple("DIAGNOSED", "2. Chẩn đoán", "Báo giá vật tư"),
        Triple("IN_PROGRESS", "3. Sửa chữa", "Thực hiện"),
        Triple("COMPLETED", "4. Nghiệm thu", "Bàn giao")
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

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = title,
                            color = if (isDone || isCurrent) scheme.onSurface else scheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = subtitle,
                            color = scheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
