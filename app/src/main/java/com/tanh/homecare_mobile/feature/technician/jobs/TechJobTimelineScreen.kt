package com.tanh.homecare_mobile.feature.technician.jobs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusBadgeColors
import com.tanh.homecare_mobile.ui.theme.StatusDomain

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechJobTimelineScreen(
    bookingId: String,
    viewModel: TechnicianJobViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(bookingId) {
        viewModel.loadJobDetail(bookingId)
    }

    val report = uiState.activeJob?.takeIf { it.id == bookingId }
    val summary = report?.completionSummary?.takeIf { it.isNotBlank() }
    val milestones = report?.history.orEmpty().filter { it.fromStatus != it.toStatus }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tech_work_report)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.tech_work_report_back))
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        }
    ) { paddingValues ->
        if (milestones.isEmpty() && summary == null) {
            Box(
                Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.tech_work_report_empty))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                summary?.let { note ->
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(HcSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                            ) {
                                Text(stringResource(R.string.tech_work_report_summary), style = MaterialTheme.typography.titleSmall)
                                Text(note, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                items(milestones, key = { it.id }) { event ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(HcSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                        ) {
                            Text(
                                HcStatusBadgeColors.forStatus(event.toStatus, StatusDomain.BOOKING).labelVi,
                                style = MaterialTheme.typography.titleSmall
                            )
                            formatLocalBookingTime(event.occurredAt)?.let { time ->
                                Text(time, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
