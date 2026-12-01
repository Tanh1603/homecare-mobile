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
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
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
import androidx.lifecycle.compose.LifecycleResumeEffect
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
import com.tanh.homecare_mobile.ui.theme.HcBrandRail
import com.tanh.homecare_mobile.ui.theme.HcDarkSurfaceVariant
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
    LifecycleResumeEffect(viewModel) {
        viewModel.loadJobs()
        onPauseOrDispose {}
    }

    if (uiState.isLoading) {
        HcListSkeleton(itemCount = 4, modifier = Modifier.fillMaxSize())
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
                    technicianTitle = uiState.technicianDisplayTitle,
                    isOnline = uiState.isShiftOnline,
                    inProgressCount = uiState.inProgressJobs.size,
                    assignedCount = uiState.assignedJobs.size,
                    completedCount = uiState.completedJobs.size,
                    onToggleOnline = { viewModel.toggleShiftOnline() },
                    onRefresh = { viewModel.loadJobs() }
                )
            }

            // 2. Active In-Progress Jobs (Pinned)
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
    technicianTitle: String,
    isOnline: Boolean,
    inProgressCount: Int,
    assignedCount: Int,
    completedCount: Int,
    onToggleOnline: () -> Unit,
    onRefresh: () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(HcBrandRail, HcDarkSurfaceVariant)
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
                            text = if (isOnline) "ĐANG TRỰC NHẬN ĐƠN" else "ĐANG TẠM NGHỈ NHẬN ĐƠN",
                            color = if (isOnline) HcBrandSecondaryLight else Color(0xFFFBBF24),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = technicianTitle,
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

private fun jobPurposeLabel(purpose: String?): String = when (purpose) {
    "DIAGNOSTIC" -> "Khảo sát thiết bị"
    "REPAIR" -> "Thực hiện sửa chữa"
    "INSTALLATION" -> "Lắp đặt thiết bị"
    "WARRANTY_REWORK" -> "Xử lý bảo hành"
    else -> "Dịch vụ kỹ thuật"
}

@Composable
private fun ActiveJobCard(job: BookingDto, onClick: () -> Unit) {
    val completedSteps = TechnicianWorkflowValidator.resolveCompletedStepCount(job)
    val nextAction = TechnicianWorkflowValidator.resolveNextActionKind(job)
    val nextLabel = if (job.purpose == "DIAGNOSTIC") {
        when (TechnicianWorkflowValidator.nextSurveyAction(job)) {
            "ARRIVED" -> "Lịch khảo sát · Xác nhận đã đến nơi"
            "DIAGNOSED" -> "Lịch khảo sát · Ghi kết quả"
            else -> if (TechnicianWorkflowValidator.hasSurveyResult(job)) "Đã ghi kết quả khảo sát" else "Lịch khảo sát"
        }
    } else when (nextAction) {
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
                        text = if (job.purpose == "DIAGNOSTIC") {
                            "KHẢO SÁT THIẾT BỊ"
                        } else {
                            "${jobPurposeLabel(job.purpose).uppercase()} • BƯỚC $completedSteps/4"
                        },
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
                            text = jobPurposeLabel(job.purpose).uppercase(),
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
                    text = if (job.purpose == "DIAGNOSTIC") "Đến nơi khảo sát" else "Xác nhận đã đến nơi",
                    onClick = onStart,
                    modifier = Modifier.weight(1.5f)
                )
            }
        }
    }
}
