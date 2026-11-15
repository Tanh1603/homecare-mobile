package com.tanh.homecare_mobile.feature.technician.jobs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.theme.HcBrandAccent
import com.tanh.homecare_mobile.ui.theme.HcBrandPrimary
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondaryLight
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess
import kotlinx.coroutines.delay

@Composable
fun TechJobDashboardScreen(
    viewModel: TechnicianJobViewModel,
    onNavigateToJobDetail: (bookingId: String) -> Unit,
    onStartJobDirectly: (bookingId: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showRejectDialog by remember { mutableStateOf(false) }

    if (showRejectDialog) {
        val reasons = listOf(
            "Đang kẹt xử lý ca sửa chữa phức tạp khác",
            "Khoảng cách di chuyển quá xa hiện tại",
            "Thiếu dụng cụ / vật tư đặc chủng cho dòng máy này"
        )
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Lý do từ chối nhận việc", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Chọn lý do để hệ thống AI điều phối ngay cho kỹ thuật viên khác:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    reasons.forEach { reason ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showRejectDialog = false
                                    viewModel.rejectIncomingDispatch(reason)
                                },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = HcBrandSecondary)
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            item { Spacer(modifier = Modifier.height(HcSpacing.xs)) }

            // 1. Industrial Shift Command Hero Card
            item {
                ShiftCommandHeroCard(
                    isOnline = uiState.isShiftOnline,
                    inProgressCount = uiState.inProgressJobs.size,
                    assignedCount = uiState.assignedJobs.size,
                    completedCount = uiState.completedJobs.size,
                    onToggleOnline = { viewModel.toggleShiftOnline() },
                    onRefresh = { viewModel.loadJobs() }
                )
            }

            // 2. AI Auto-Dispatch Incoming Job Alert (with Live Countdown)
            val dispatchJob = uiState.incomingDispatchJob
            if (dispatchJob != null && uiState.isShiftOnline) {
                item {
                    AiDispatchCountdownCard(
                        job = dispatchJob,
                        onAccept = { viewModel.acceptIncomingDispatch() },
                        onReject = { showRejectDialog = true }
                    )
                }
            }

            // 3. Active In-Progress Jobs (Pinned)
            if (uiState.inProgressJobs.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = HcSpacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(HcBrandPrimary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CA ĐANG TÁC NGHIỆP TẠI HIỆN TRƯỜNG (${uiState.inProgressJobs.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = HcBrandPrimary
                        )
                    }
                }
                items(uiState.inProgressJobs, key = { it.id }) { job ->
                    ActiveJobCard(
                        job = job,
                        onClick = { onNavigateToJobDetail(job.id) }
                    )
                }
            }

            // 4. Assigned Jobs
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = HcSpacing.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(HcBrandSecondary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LỊCH HẸN ĐÃ PHÂN CÔNG (${uiState.assignedJobs.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = HcBrandSecondary
                    )
                }
            }

            if (uiState.assignedJobs.isEmpty() && uiState.inProgressJobs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = HcSpacing.xxl),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = HcStatusSuccess,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(HcSpacing.sm))
                            Text(
                                text = "Hiện tại bạn đã xử lý xong các đơn được giao",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.assignedJobs, key = { it.id }) { job ->
                    AssignedJobCard(
                        job = job,
                        onClick = { onNavigateToJobDetail(job.id) },
                        onStart = { onStartJobDirectly(job.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(HcSpacing.xxl)) }
        }
    }
}

@Composable
private fun ShiftCommandHeroCard(
    isOnline: Boolean,
    inProgressCount: Int,
    assignedCount: Int,
    completedCount: Int,
    onToggleOnline: () -> Unit,
    onRefresh: () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B))
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(HcSpacing.md)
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
                            tint = if (isOnline) HcBrandSecondaryLight else Color(0xFFFBBF24),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isOnline) "AI AUTO-DISPATCH ĐANG BẬT" else "ĐANG TẠM NGHỈ NHẬN ĐƠN",
                            color = if (isOnline) HcBrandSecondaryLight else Color(0xFFFBBF24),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "KTV Nguyễn Văn Hùng • Quận 1, Quận 3",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Switch(
                    checked = isOnline,
                    onCheckedChange = { onToggleOnline() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = HcBrandSecondary,
                        uncheckedThumbColor = Color.LightGray,
                        uncheckedTrackColor = Color(0xFF475569)
                    )
                )

                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Làm mới",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMetricBox(
                    label = "Đang sửa",
                    count = inProgressCount,
                    accentColor = Color(0xFF60A5FA),
                    modifier = Modifier.weight(1f)
                )
                HeroMetricBox(
                    label = "Chờ xử lý",
                    count = assignedCount,
                    accentColor = Color(0xFFFB923C),
                    modifier = Modifier.weight(1f)
                )
                HeroMetricBox(
                    label = "Hoàn thành",
                    count = completedCount,
                    accentColor = Color(0xFF34D399),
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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
            color = accentColor
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFFCBD5E1),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AiDispatchCountdownCard(
    job: BookingDto,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    var remainingSeconds by remember(job.id) { mutableIntStateOf(45) }

    LaunchedEffect(job.id) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
    }

    val alertOrange = Color(0xFFEA580C)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, alertOrange, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(HcSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = alertOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ĐƠN MỚI TỪ AI AUTO-DISPATCH",
                        color = alertOrange,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(alertOrange)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${remainingSeconds}s",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { remainingSeconds / 45f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = alertOrange,
                trackColor = alertOrange.copy(alpha = 0.2f)
            )

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Text(
                text = job.serviceName ?: "Yêu cầu sửa chữa khẩn cấp",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = alertOrange,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${job.preferredStart ?: "Ngay bây giờ"} • Phí dự kiến: ${job.formattedPrice}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF9A3412)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color(0xFF475569),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = job.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF334155)
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                HcOutlinedButton(
                    text = "Từ chối",
                    onClick = onReject,
                    modifier = Modifier.weight(0.9f)
                )
                HcPrimaryButton(
                    text = "Nhận việc ngay (${remainingSeconds}s)",
                    onClick = onAccept,
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }
}

@Composable
private fun ActiveJobCard(job: BookingDto, onClick: () -> Unit) {
    val completedSteps = TechnicianWorkflowValidator.resolveCompletedStepCount(job)
    val nextAction = TechnicianWorkflowValidator.resolveNextActionKind(job)
    val nextLabel = when (nextAction) {
        "ARRIVED" -> "Bước 1/4: Check-in Đã đến nơi"
        "DIAGNOSED" -> "Bước 2/4: Chẩn đoán & Báo giá vật tư"
        "IN_PROGRESS" -> "Bước 3/4: Tiến hành sửa chữa"
        else -> "Bước 4/4: Nghiệm thu & Hoàn tất"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, HcBrandPrimary, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(HcSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(HcBrandPrimary)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "ĐANG TÁC NGHIỆP • BƯỚC $completedSteps/4",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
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
                text = job.serviceName ?: "Dịch vụ bảo dưỡng & sửa chữa",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { (completedSteps.coerceAtLeast(1)) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = HcBrandSecondary,
                trackColor = HcBrandSecondary.copy(alpha = 0.15f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = HcBrandPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = job.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))

            HcPrimaryButton(
                text = nextLabel,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AssignedJobCard(job: BookingDto, onClick: () -> Unit, onStart: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(HcBrandSecondary.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "ĐÃ PHÂN CÔNG",
                            color = HcBrandSecondary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                    if (job.isWarrantyClaim) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(HcStatusSuccess.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = HcStatusSuccess,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "BẢO HÀNH",
                                    color = HcStatusSuccess,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "#${job.id.takeLast(6).uppercase()}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Text(
                text = job.serviceName ?: "Sửa chữa kỹ thuật tại nhà",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (!job.preferredStart.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = HcBrandSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Hẹn khách: ${job.preferredStart}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HcBrandSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = job.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                HcOutlinedButton(
                    text = "Chi tiết",
                    onClick = onClick,
                    modifier = Modifier.weight(0.9f)
                )
                HcPrimaryButton(
                    text = "Check-in Đến nơi (ARRIVED)",
                    onClick = onStart,
                    modifier = Modifier.weight(1.5f)
                )
            }
        }
    }
}
