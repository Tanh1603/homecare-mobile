package com.tanh.homecare_mobile.navigation

import android.content.Intent
import android.widget.Toast
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.media.ContentUriMediaSource
import com.tanh.homecare_mobile.core.notification.NotificationRepository
import com.tanh.homecare_mobile.feature.technician.TechnicianDependencies
import com.tanh.homecare_mobile.feature.technician.TechnicianMainScaffold
import com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator
import com.tanh.homecare_mobile.feature.technician.history.TechServiceHistoryScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobDashboardScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobDetailScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobTimelineScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechWorkExecutionSheet
import com.tanh.homecare_mobile.feature.technician.profile.TechNotificationInboxScreen
import com.tanh.homecare_mobile.feature.technician.profile.TechProfileScreen
import com.tanh.homecare_mobile.feature.technician.schedule.TechScheduleCalendarScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
internal fun NavGraphBuilder.technicianNavGraph(
    navController: NavHostController,
    tokenSessionManager: TokenSessionManager,
    session: State<RoleViewModels?>,
    coroutineScope: CoroutineScope,
    notificationSession: State<NotificationRepository?>
) {
    roleDestination(navController, session, AppRoutes.TECHNICIAN_HOME) {
        val unreadNotificationCount = notificationSession.value?.unreadCount?.collectAsState()?.value ?: 0
        val techJobViewModel = model(TechnicianDependencies::provideJobViewModel)
        LaunchedEffect(techJobViewModel) { techJobViewModel.ensureDashboardLoaded() }
        LifecycleResumeEffect(notificationSession.value) {
            val repo = notificationSession.value
            if (repo != null) {
                coroutineScope.launch { repo.fetchUnreadCount() }
            }
            onPauseOrDispose {}
        }
        var activeExecutionBookingId by remember { mutableStateOf<String?>(null) }
        var activeExecutionKind by remember { mutableStateOf("ARRIVED") }

        val executionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val techUiState by techJobViewModel.uiState.collectAsState()

        TechnicianMainScaffold(
            isShiftOnline = techUiState.isShiftOnline,
            onToggleShiftOnline = { techJobViewModel.toggleShiftOnline() },
            unreadNotificationCount = unreadNotificationCount,
            onNavigateToNotifications = {
                navController.navigate(AppRoutes.TECHNICIAN_NOTIFICATIONS)
            }
        ) { selectedTab ->
            when (selectedTab) {
                0 -> TechJobDashboardScreen(
                    viewModel = techJobViewModel,
                    onNavigateToJobDetail = { bookingId ->
                        navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
                    },
                    onStartJobDirectly = { bookingId ->
                        val job = (techUiState.assignedJobs + techUiState.inProgressJobs).firstOrNull { it.id == bookingId }
                        val nextAction = job?.takeIf {
                            !techUiState.isSubmittingAction &&
                                TechnicianWorkflowValidator.canWorkOnAssignment(it)
                        }?.let {
                            if (it.purpose == "DIAGNOSTIC") {
                                TechnicianWorkflowValidator.nextSurveyAction(it)
                            } else "ARRIVED"
                        }
                        if (nextAction == null) {
                            navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
                        } else {
                            activeExecutionBookingId = bookingId
                            activeExecutionKind = nextAction
                        }
                    }
                )
                1 -> TechScheduleCalendarScreen(
                    viewModel = model(TechnicianDependencies::provideScheduleViewModel)
                )
                2 -> TechServiceHistoryScreen(
                    viewModel = techJobViewModel,
                    onNavigateToJobDetail = { bookingId ->
                        navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
                    },
                    onNavigateToTimeline = { bookingId ->
                        navController.navigate("${AppRoutes.TECHNICIAN_TIMELINE}/$bookingId")
                    }
                )
                3 -> TechProfileScreen(
                    isShiftOnline = techUiState.isShiftOnline,
                    repository = TechnicianDependencies.technicianRepository,
                    onLogout = {
                        coroutineScope.launch {
                            runCatching { HomeCareSupabaseClient.auth.signOut() }
                            tokenSessionManager.clearSession()
                        }
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            if (activeExecutionBookingId != null) {
                val context = LocalContext.current
                val activeExecJob = techUiState.assignedJobs.firstOrNull { it.id == activeExecutionBookingId }
                    ?: techUiState.activeJob?.takeIf { it.id == activeExecutionBookingId }
                TechWorkExecutionSheet(
                    sheetState = executionSheetState,
                    bookingId = activeExecutionBookingId!!,
                    actionKind = activeExecutionKind,
                    isSurvey = activeExecJob?.purpose == "DIAGNOSTIC",
                    isLoading = techUiState.isLoading,
                    hasPendingExtraCostApproval = activeExecJob?.hasPendingExtraCostApproval == true,
                    partsRequests = techUiState.partsRequests,
                    evidenceUploads = techUiState.evidenceUploads,
                    onPickEvidenceUris = { uris ->
                        techJobViewModel.enqueueEvidenceUploads(
                            actionKind = activeExecutionKind,
                            sources = uris.map { it.toString() to ContentUriMediaSource(context.contentResolver, it) }
                        )
                    },
                    onRetryEvidence = techJobViewModel::retryEvidenceUpload,
                    onRemoveEvidence = techJobViewModel::removeOrCancelEvidenceUpload,
                    onUploadEvidence = { fileName, contentType, bytes, onUploaded ->
                        techJobViewModel.uploadEvidence(activeExecutionBookingId!!, fileName, contentType, bytes, onUploaded)
                    },
                    onCreatePartsRequest = { partName, qty, source, unitPrice, compatNote, evRef ->
                        techJobViewModel.createPartsRequest(activeExecutionBookingId!!, partName, qty, source, unitPrice, compatNote, evRef)
                    },
                    onRefuseCustomerPart = { partName, refusalReason, evRef ->
                        techJobViewModel.refuseCustomerPartByName(activeExecutionBookingId!!, partName, refusalReason, evRef)
                    },
                    onRecordPartsUsage = { partName, qty, source, unitPrice, wStatus, wIssuer, wDays, evRef, reqId, orderLineId ->
                        techJobViewModel.recordPartsUsage(
                            bookingId = activeExecutionBookingId!!,
                            partName = partName,
                            quantity = qty,
                            partSource = source,
                            unitPrice = unitPrice,
                            partsWarrantyStatus = wStatus,
                            warrantyIssuer = wIssuer,
                            warrantyDurationDays = wDays,
                            evidenceRef = evRef,
                            partsRequestId = reqId,
                            orderLineId = orderLineId
                        )
                    },
                    onDismiss = {
                        techJobViewModel.clearUnattachedEvidenceUploads(cancelRemote = true)
                        activeExecutionBookingId = null
                    },
                    onSubmit = { kind, note, extraCost, evidenceIds, partSource, partOrderLineId ->
                        techJobViewModel.updateProgress(activeExecutionBookingId!!, kind, note, extraCost, evidenceIds, partSource, partOrderLineId) {
                            activeExecutionBookingId = null
                        }
                    }
                )
            }
        }
    }

    roleDestination(
        navController,
        session,
        route = "${AppRoutes.TECHNICIAN_JOB_DETAIL}/{bookingId}",
        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
    ) { backStackEntry ->
        val techJobViewModel = model(TechnicianDependencies::provideJobViewModel)
        val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
        val context = LocalContext.current
        var activeSheetKind by remember { mutableStateOf<String?>(null) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val techUiState by techJobViewModel.uiState.collectAsState()

        var previewIssueImageUrl by remember { mutableStateOf<String?>(null) }
        previewIssueImageUrl?.let { url ->
            com.tanh.homecare_mobile.ui.components.HcImagePreviewDialog(
                model = url,
                contentDescription = "Ảnh sự cố",
                onDismiss = { previewIssueImageUrl = null }
            )
        }

        TechJobDetailScreen(
            bookingId = bookingId,
            viewModel = techJobViewModel,
            onNavigateBack = {
                if (navController.currentBackStackEntry == backStackEntry) {
                    navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME)
                }
            },
            onOpenExecutionSheet = { kind -> activeSheetKind = kind },
            onNavigateToTimeline = { bId -> navController.navigate("${AppRoutes.TECHNICIAN_TIMELINE}/$bId") },
            onOpenIssueMedia = { mediaId ->
                coroutineScope.launch {
                    TechnicianDependencies.technicianRepository
                        .getBookingIssueMediaUrl(bookingId, mediaId)
                        .onSuccess { url ->
                            previewIssueImageUrl = url
                        }
                        .onFailure { error ->
                            Toast.makeText(
                                context,
                                com.tanh.homecare_mobile.core.network.ErrorCodeMapper.toUserMessage(
                                    error,
                                    "Không thể tải ảnh sự cố."
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
        )

        if (activeSheetKind != null) {
            val context = LocalContext.current
            TechWorkExecutionSheet(
                sheetState = sheetState,
                bookingId = bookingId,
                actionKind = activeSheetKind!!,
                isSurvey = techUiState.activeJob?.takeIf { it.id == bookingId }?.purpose == "DIAGNOSTIC",
                isLoading = techUiState.isLoading,
                hasPendingExtraCostApproval = techUiState.activeJob?.hasPendingExtraCostApproval == true,
                partsRequests = techUiState.partsRequests,
                evidenceUploads = techUiState.evidenceUploads,
                onPickEvidenceUris = { uris ->
                    techJobViewModel.enqueueEvidenceUploads(
                        actionKind = activeSheetKind!!,
                        sources = uris.map { it.toString() to ContentUriMediaSource(context.contentResolver, it) }
                    )
                },
                onRetryEvidence = techJobViewModel::retryEvidenceUpload,
                onRemoveEvidence = techJobViewModel::removeOrCancelEvidenceUpload,
                onUploadEvidence = { fileName, contentType, bytes, onUploaded ->
                    techJobViewModel.uploadEvidence(bookingId, fileName, contentType, bytes, onUploaded)
                },
                onCreatePartsRequest = { partName, qty, source, unitPrice, compatNote, evRef ->
                    techJobViewModel.createPartsRequest(bookingId, partName, qty, source, unitPrice, compatNote, evRef)
                },
                onRefuseCustomerPart = { partName, refusalReason, evRef ->
                    techJobViewModel.refuseCustomerPartByName(bookingId, partName, refusalReason, evRef)
                },
                onRecordPartsUsage = { partName, qty, source, unitPrice, wStatus, wIssuer, wDays, evRef, reqId, orderLineId ->
                    techJobViewModel.recordPartsUsage(
                        bookingId = bookingId,
                        partName = partName,
                        quantity = qty,
                        partSource = source,
                        unitPrice = unitPrice,
                        partsWarrantyStatus = wStatus,
                        warrantyIssuer = wIssuer,
                        warrantyDurationDays = wDays,
                        evidenceRef = evRef,
                        partsRequestId = reqId,
                        orderLineId = orderLineId
                    )
                },
                onDismiss = {
                    techJobViewModel.clearUnattachedEvidenceUploads(cancelRemote = true)
                    activeSheetKind = null
                },
                onSubmit = { kind, note, extraCost, evidenceIds, partSource, partOrderLineId ->
                    techJobViewModel.updateProgress(bookingId, kind, note, extraCost, evidenceIds, partSource, partOrderLineId) {
                        activeSheetKind = null
                    }
                }
            )
        }
    }

    roleDestination(
        navController,
        session,
        route = "${AppRoutes.TECHNICIAN_TIMELINE}/{bookingId}",
        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
    ) { backStackEntry ->
        val techJobViewModel = model(TechnicianDependencies::provideJobViewModel)
        val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
        TechJobTimelineScreen(
            bookingId = bookingId,
            viewModel = techJobViewModel,
            onNavigateBack = { navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME) }
        )
    }

    roleDestination(navController, session, AppRoutes.TECHNICIAN_NOTIFICATIONS) {
        TechNotificationInboxScreen(
            repository = notificationSession.value,
            onNavigateBack = { navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME) },
            onNavigateToJobDetail = { bookingId ->
                navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
            }
        )
    }
}
