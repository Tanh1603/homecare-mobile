package com.tanh.homecare_mobile.feature.technician.jobs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.components.HcEmptyView
import com.tanh.homecare_mobile.ui.components.HcErrorView
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechJobDashboardScreen(
    viewModel: TechnicianJobViewModel,
    onNavigateToJobDetail: (bookingId: String) -> Unit,
    onStartJobDirectly: (bookingId: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    LifecycleResumeEffect(viewModel) {
        viewModel.loadJobs()
        onPauseOrDispose {}
    }

    val jobsLoadError = uiState.jobsLoadError
    when {
        !uiState.hasLoadedJobs && jobsLoadError != null -> {
            HcErrorView(
                message = jobsLoadError,
                onRetry = { viewModel.loadJobs() },
                modifier = Modifier.fillMaxSize()
            )
        }
        !uiState.hasLoadedJobs -> {
            HcListSkeleton(itemCount = 4, modifier = Modifier.fillMaxSize())
        }
        else -> {
        PullToRefreshBox(
            isRefreshing = uiState.isLoading && uiState.hasLoadedJobs,
            onRefresh = { viewModel.loadJobs() },
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            item { Spacer(modifier = Modifier.height(HcSpacing.xs)) }

            if (jobsLoadError != null) {
                item(key = "jobs-refresh-error") {
                    Card(
                        shape = RoundedCornerShape(HcRadius.md),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HcSpacing.md, vertical = HcSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.tech_jobs_refresh_error_prefix, jobsLoadError),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.loadJobs() }) {
                                Text(text = stringResource(R.string.common_retry))
                            }
                        }
                    }
                }
            }

            // 1. Compact Shift Metrics Strip (status pill lives in TopBar, refresh via pull-to-refresh)
            item(key = "shift-metrics-strip", contentType = "metrics-strip") {
                ShiftMetricsStrip(
                    inProgressCount = uiState.inProgressJobs.size,
                    assignedCount = uiState.assignedJobs.size,
                    completedCount = uiState.completedJobs.size
                )
            }

            val promotedNextJob = if (uiState.inProgressJobs.isEmpty()) uiState.assignedJobs.firstOrNull() else null
            val remainingAssignedJobs = if (promotedNextJob != null) {
                uiState.assignedJobs.drop(1)
            } else {
                uiState.assignedJobs
            }

            // 2. Priority Active or Next Scheduled Job (Field-Ready First)
            if (uiState.inProgressJobs.isNotEmpty()) {
                item(key = "header-in-progress", contentType = "section-header") {
                    DashboardSectionHeader(
                        title = stringResource(R.string.tech_section_in_progress_short),
                        count = uiState.inProgressJobs.size
                    )
                }
                items(uiState.inProgressJobs, key = { it.id }, contentType = { "active-job" }) { job ->
                    ActiveJobCard(
                        job = job,
                        onClick = { onNavigateToJobDetail(job.id) },
                        showFieldActions = true
                    )
                }
            } else if (promotedNextJob != null) {
                item(key = "header-next", contentType = "section-header") {
                    DashboardSectionHeader(
                        title = stringResource(R.string.tech_section_next),
                        count = null
                    )
                }
                item(key = "priority-${promotedNextJob.id}", contentType = "priority-job") {
                    AssignedJobCard(
                        job = promotedNextJob,
                        onClick = { onNavigateToJobDetail(promotedNextJob.id) },
                        onStart = { onStartJobDirectly(promotedNextJob.id) },
                        actionsEnabled = !uiState.isSubmittingAction,
                        showFieldActions = true,
                        onAcceptOffer = { viewModel.acceptJobOffer(promotedNextJob.id, promotedNextJob.assignmentGeneration) },
                        onDeclineOffer = { viewModel.declineJobOffer(promotedNextJob.id, promotedNextJob.assignmentGeneration) }
                    )
                }
            }

            // 3. Remaining Assigned Jobs or Shift-Aware Empty State
            if (remainingAssignedJobs.isNotEmpty()) {
                item(key = "header-assigned", contentType = "section-header") {
                    DashboardSectionHeader(
                        title = stringResource(R.string.tech_section_assigned_short),
                        count = remainingAssignedJobs.size
                    )
                }
                items(remainingAssignedJobs, key = { it.id }, contentType = { "assigned-job" }) { job ->
                    AssignedJobCard(
                        job = job,
                        onClick = { onNavigateToJobDetail(job.id) },
                        onStart = { onStartJobDirectly(job.id) },
                        actionsEnabled = !uiState.isSubmittingAction,
                        onAcceptOffer = { viewModel.acceptJobOffer(job.id, job.assignmentGeneration) },
                        onDeclineOffer = { viewModel.declineJobOffer(job.id, job.assignmentGeneration) }
                    )
                }
            } else if (uiState.hasLoadedJobs && jobsLoadError == null && uiState.assignedJobs.isEmpty() && uiState.inProgressJobs.isEmpty()) {
                item(key = "jobs-empty", contentType = "empty") {
                    HcEmptyView(
                        title = stringResource(
                            if (uiState.isShiftOnline) R.string.tech_jobs_empty_online_title
                            else R.string.tech_jobs_empty_offline_title
                        ),
                        message = stringResource(
                            if (uiState.isShiftOnline) R.string.tech_jobs_empty_online_desc
                            else R.string.tech_jobs_empty_offline_desc
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = HcSpacing.xl)
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(HcSpacing.xxl)) }
        }
        }
        }
    }
}

@Composable
private fun DashboardSectionHeader(
    title: String,
    count: Int?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
        modifier = Modifier.padding(top = HcSpacing.xs)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (count != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(HcRadius.full))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = HcSpacing.sm, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
