package com.tanh.homecare_mobile.feature.technician.jobs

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import com.tanh.homecare_mobile.ui.components.HcErrorView
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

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

            val promotedNextJob = if (uiState.inProgressJobs.isEmpty()) uiState.assignedJobs.firstOrNull() else null
            val remainingAssignedJobs = if (promotedNextJob != null) {
                uiState.assignedJobs.drop(1)
            } else {
                uiState.assignedJobs
            }

            // 1. Priority Active or Next Scheduled Job (Field-Ready First)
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
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tech_section_in_progress, uiState.inProgressJobs.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                items(uiState.inProgressJobs, key = { it.id }) { job ->
                    ActiveJobCard(
                        job = job,
                        onClick = { onNavigateToJobDetail(job.id) },
                        showFieldActions = true
                    )
                }
            } else if (promotedNextJob != null) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = HcSpacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CÔNG VIỆC ƯU TIÊN TIẾP THEO",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                item(key = "priority-${promotedNextJob.id}") {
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

            // 2. Shift Summary Metrics (read-only; toggle lives in TopBar pill)
            item {
                ShiftCommandHeroCard(
                    technicianTitle = uiState.technicianDisplayTitle,
                    isOnline = uiState.isShiftOnline,
                    inProgressCount = uiState.inProgressJobs.size,
                    assignedCount = uiState.assignedJobs.size,
                    completedCount = uiState.completedJobs.size,
                    onRefresh = { viewModel.loadJobs() }
                )
            }

            // 3. Remaining Assigned Jobs
            if (remainingAssignedJobs.isNotEmpty() || (uiState.assignedJobs.isEmpty() && uiState.inProgressJobs.isEmpty())) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = HcSpacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tech_section_assigned, remainingAssignedJobs.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            if (uiState.hasLoadedJobs && jobsLoadError == null && uiState.assignedJobs.isEmpty() && uiState.inProgressJobs.isEmpty()) {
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
                                tint = MaterialTheme.hcSemanticColors.success,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(HcSpacing.sm))
                            Text(
                                text = stringResource(R.string.tech_jobs_empty_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (remainingAssignedJobs.isNotEmpty()) {
                items(remainingAssignedJobs, key = { it.id }) { job ->
                    AssignedJobCard(
                        job = job,
                        onClick = { onNavigateToJobDetail(job.id) },
                        onStart = { onStartJobDirectly(job.id) },
                        actionsEnabled = !uiState.isSubmittingAction,
                        onAcceptOffer = { viewModel.acceptJobOffer(job.id, job.assignmentGeneration) },
                        onDeclineOffer = { viewModel.declineJobOffer(job.id, job.assignmentGeneration) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(HcSpacing.xxl)) }
        }
        }
        }
    }
}
