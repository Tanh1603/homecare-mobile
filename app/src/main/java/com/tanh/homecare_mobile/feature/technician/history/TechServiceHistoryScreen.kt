package com.tanh.homecare_mobile.feature.technician.history

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.core.format.formatBookingServiceName
import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.technician.jobs.TechnicianJobViewModel
import com.tanh.homecare_mobile.ui.components.HcEmptyView
import com.tanh.homecare_mobile.ui.components.HcErrorView
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusBadgeColors
import com.tanh.homecare_mobile.ui.theme.StatusDomain

private enum class HistoryStatusFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.tech_history_filter_all),
    COMPLETED(R.string.tech_history_filter_completed),
    NO_SHOW(R.string.tech_history_filter_no_show),
    UNRESOLVED(R.string.tech_history_filter_unresolved);

    fun matches(status: String): Boolean = when (this) {
        ALL -> true
        COMPLETED -> status in COMPLETED_GROUP
        NO_SHOW -> status == "CUSTOMER_NO_SHOW"
        UNRESOLVED -> status == "CLOSED_UNRESOLVED"
    }

    companion object {
        private val COMPLETED_GROUP = setOf("COMPLETED", "COMPLETED_PENDING_ACCEPTANCE", "ACCEPTED")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechServiceHistoryScreen(
    viewModel: TechnicianJobViewModel,
    @Suppress("UNUSED_PARAMETER") onNavigateToJobDetail: (bookingId: String) -> Unit,
    onNavigateToTimeline: (bookingId: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(HistoryStatusFilter.ALL) }

    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val trimmedQuery = searchQuery.trim()
    val isFiltering = trimmedQuery.isNotEmpty() || selectedFilter != HistoryStatusFilter.ALL
    val filteredList = remember(uiState.completedJobs, trimmedQuery, selectedFilter) {
        uiState.completedJobs.filter { job ->
            selectedFilter.matches(job.status) && (
                trimmedQuery.isEmpty() ||
                    job.id.contains(trimmedQuery, ignoreCase = true) ||
                    (job.serviceName?.contains(trimmedQuery, ignoreCase = true) == true) ||
                    job.displayAddress.contains(trimmedQuery, ignoreCase = true)
                )
        }
    }

    val jobsLoadError = uiState.jobsLoadError

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Spacer(modifier = Modifier.height(HcSpacing.md))

        Box(modifier = Modifier.padding(horizontal = HcSpacing.md)) {
            HcTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = stringResource(R.string.tech_history_search_label),
                placeholder = stringResource(R.string.tech_history_search_placeholder),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.tech_history_search_clear_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = HcSpacing.md, vertical = HcSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HistoryStatusFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = {
                        Text(
                            text = stringResource(filter.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HcSpacing.md, vertical = HcSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Text(
                text = stringResource(R.string.tech_history_completed_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (uiState.hasLoadedJobs) {
                val countText = if (isFiltering) {
                    "${filteredList.size} / ${uiState.completedJobs.size}"
                } else {
                    uiState.completedJobs.size.toString()
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(HcRadius.full))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = HcSpacing.sm, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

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
                            .padding(horizontal = HcSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        if (jobsLoadError != null) {
                            item(key = "history-refresh-error", contentType = "error-banner") {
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

                        if (filteredList.isEmpty()) {
                            item(key = "history-empty", contentType = "empty") {
                                HcEmptyView(
                                    title = stringResource(
                                        if (isFiltering) R.string.tech_history_empty_filtered_title
                                        else R.string.tech_history_empty_title
                                    ),
                                    message = stringResource(
                                        if (isFiltering) R.string.tech_history_empty_filtered_desc
                                        else R.string.tech_history_empty_desc
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = HcSpacing.xl)
                                )
                            }
                        } else {
                            items(filteredList, key = { it.id }, contentType = { "completed-job" }) { job ->
                                CompletedJobCard(
                                    job = job,
                                    onClick = { onNavigateToTimeline(job.id) }
                                )
                            }
                        }

                        item(key = "history-bottom-spacer", contentType = "spacer") {
                            Spacer(modifier = Modifier.height(HcSpacing.xxl))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedJobCard(
    job: BookingDto,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val statusColors = HcStatusBadgeColors.resolveColors(job.status, StatusDomain.BOOKING)
    val statusLabel = if (job.purpose == "DIAGNOSTIC" && job.status == "COMPLETED") {
        "Đã hoàn tất khảo sát"
    } else {
        statusColors.labelVi
    }
    val shortCode = "#${job.id.takeLast(6).uppercase()}"
    val timeLabel = remember(job.preferredStart, job.createdAt) {
        formatLocalBookingTime(job.preferredStart ?: job.createdAt)
    }
    val metaLine = if (timeLabel != null) "$shortCode · $timeLabel" else shortCode

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.lg),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none)
    ) {
        Column(modifier = Modifier.padding(HcSpacing.base)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(HcRadius.full))
                        .background(statusColors.containerColor)
                        .padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColors.contentColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(HcSpacing.sm))
                Text(
                    text = if (job.purpose == "DIAGNOSTIC") "Phí khảo sát · ${job.formattedPrice}" else job.formattedPrice,
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Text(
                text = formatBookingServiceName(job.serviceName, job.purpose),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(HcSpacing.xs))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(HcSpacing.xs))
                Text(
                    text = job.displayAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))
            HorizontalDivider(color = scheme.outlineVariant)
            Spacer(modifier = Modifier.height(HcSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(HcSpacing.sm))
                Text(
                    text = stringResource(R.string.tech_history_open_report),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary
                )
            }
        }
    }
}
