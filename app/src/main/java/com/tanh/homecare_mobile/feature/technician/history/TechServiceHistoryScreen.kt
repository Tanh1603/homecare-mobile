package com.tanh.homecare_mobile.feature.technician.history

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.technician.jobs.TechnicianJobViewModel
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusBadgeColors
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccessDark
import com.tanh.homecare_mobile.ui.theme.HcTypography
import com.tanh.homecare_mobile.ui.theme.StatusDomain
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

@Composable
fun TechServiceHistoryScreen(
    viewModel: TechnicianJobViewModel,
    onNavigateToJobDetail: (bookingId: String) -> Unit,
    onNavigateToTimeline: (bookingId: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    val filteredList = uiState.completedJobs.filter { job ->
        searchQuery.isBlank() ||
                job.id.contains(searchQuery, ignoreCase = true) ||
                (job.serviceName?.contains(searchQuery, ignoreCase = true) == true) ||
                job.address.contains(searchQuery, ignoreCase = true)
    }

    val totalEarnings = uiState.completedJobs.sumOf { it.quotedPrice }
    val formattedTotalEarnings = String.format(java.util.Locale.GERMANY, "%,d ₫", totalEarnings)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val semantic = MaterialTheme.hcSemanticColors
        // Earnings & Performance Hero Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.md),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, semantic.onHeroContainer.copy(alpha = 0.14f)),
            colors = CardDefaults.cardColors(containerColor = semantic.heroContainer),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(HcSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.tech_history_completed_count, uiState.completedJobs.size),
                            color = semantic.onHeroContainer,
                            style = HcTypography.heroStatValue
                        )
                        Text(
                            text = stringResource(R.string.tech_history_completed_label),
                            color = HcStatusSuccessDark,
                            style = HcTypography.badgeLabel
                        )
                    }
                    IconButton(onClick = { viewModel.loadJobs() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.tech_history_reload_desc),
                            tint = semantic.onHeroContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(HcSpacing.md))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HcRadius.md))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.tech_history_hero_title),
                            style = HcTypography.captionLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formattedTotalEarnings,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.tech_history_hero_subtitle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.padding(horizontal = HcSpacing.md)) {
            HcTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = stringResource(R.string.tech_history_search_label),
                placeholder = stringResource(R.string.tech_history_search_placeholder),
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(HcSpacing.sm))

        if (uiState.isLoading) {
            HcListSkeleton(itemCount = 4, modifier = Modifier.fillMaxSize())
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                if (filteredList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = HcSpacing.xxl),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(HcSpacing.sm))
                                Text(
                                    text = "Chưa có đơn hàng hoàn thành nào khớp tìm kiếm.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredList, key = { it.id }) { job ->
                        CompletedJobCard(
                            job = job,
                            onClick = { onNavigateToJobDetail(job.id) },
                            onTimeline = { onNavigateToTimeline(job.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun CompletedJobCard(
    job: BookingDto,
    onClick: () -> Unit,
    onTimeline: () -> Unit
) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.hcSemanticColors.success,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (job.purpose == "DIAGNOSTIC" && job.status == "COMPLETED") "Đã hoàn tất khảo sát"
                        else HcStatusBadgeColors.forStatus(job.status, StatusDomain.BOOKING).labelVi,
                        color = MaterialTheme.hcSemanticColors.success,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = if (job.purpose == "DIAGNOSTIC") "Phí khảo sát · ${job.formattedPrice}" else job.formattedPrice,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.xs))

            Text(
                text = job.serviceName?.takeUnless { it.matches(Regex("""[A-Z0-9_]+(?: \([A-Z_]+\))?""")) }
                    ?: "Dịch vụ đã hoàn tất",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = job.displayAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                HcOutlinedButton(
                    text = stringResource(R.string.tech_work_report),
                    onClick = onTimeline
                )
            }
        }
    }
}
