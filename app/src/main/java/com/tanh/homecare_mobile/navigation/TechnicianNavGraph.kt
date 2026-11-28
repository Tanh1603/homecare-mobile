package com.tanh.homecare_mobile.navigation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.core.notification.NotificationRepository
import com.tanh.homecare_mobile.feature.technician.TechnicianDependencies
import com.tanh.homecare_mobile.feature.technician.TechnicianMainScaffold
import com.tanh.homecare_mobile.feature.technician.history.TechServiceHistoryScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobDashboardScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobDetailScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobTimelineScreen
import com.tanh.homecare_mobile.feature.technician.jobs.TechWorkExecutionSheet
import com.tanh.homecare_mobile.feature.technician.jobs.TechnicianJobViewModel
import com.tanh.homecare_mobile.feature.technician.profile.TechNotificationInboxScreen
import com.tanh.homecare_mobile.feature.technician.profile.TechProfileScreen
import com.tanh.homecare_mobile.feature.technician.schedule.TechScheduleCalendarScreen
import com.tanh.homecare_mobile.feature.technician.schedule.TechnicianScheduleViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
internal fun NavGraphBuilder.technicianNavGraph(
    navController: NavHostController,
    tokenSessionManager: TokenSessionManager,
    coroutineScope: CoroutineScope,
    techJobViewModel: TechnicianJobViewModel,
    techScheduleViewModel: TechnicianScheduleViewModel,
    notificationRepository: NotificationRepository?,
    unreadNotificationCount: Int
) {
    composable(AppRoutes.TECHNICIAN_HOME) {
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
                        activeExecutionBookingId = bookingId
                        activeExecutionKind = "ARRIVED"
                    }
                )
                1 -> TechScheduleCalendarScreen(
                    viewModel = techScheduleViewModel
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
                val activeExecJob = techUiState.assignedJobs.firstOrNull { it.id == activeExecutionBookingId }
                    ?: techUiState.activeJob
                TechWorkExecutionSheet(
                    sheetState = executionSheetState,
                    bookingId = activeExecutionBookingId!!,
                    actionKind = activeExecutionKind,
                    isLoading = techUiState.isLoading,
                    hasPendingExtraCostApproval = activeExecJob?.hasPendingExtraCostApproval == true,
                    onUploadEvidence = { fileName, contentType, bytes, onUploaded ->
                        techJobViewModel.uploadEvidence(activeExecutionBookingId!!, fileName, contentType, bytes, onUploaded)
                    },
                    onDismiss = { activeExecutionBookingId = null },
                    onSubmit = { kind, note, extraCost, evidenceIds, partSource, partOrderLineId ->
                        techJobViewModel.updateProgress(activeExecutionBookingId!!, kind, note, extraCost, evidenceIds, partSource, partOrderLineId) {
                            activeExecutionBookingId = null
                        }
                    }
                )
            }
        }
    }

    composable(
        route = "${AppRoutes.TECHNICIAN_JOB_DETAIL}/{bookingId}",
        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
    ) { backStackEntry ->
        val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
        var activeSheetKind by remember { mutableStateOf<String?>(null) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val techUiState by techJobViewModel.uiState.collectAsState()

        TechJobDetailScreen(
            bookingId = bookingId,
            viewModel = techJobViewModel,
            onNavigateBack = { navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME) },
            onOpenExecutionSheet = { kind -> activeSheetKind = kind },
            onNavigateToTimeline = { bId -> navController.navigate("${AppRoutes.TECHNICIAN_TIMELINE}/$bId") }
        )

        if (activeSheetKind != null) {
            TechWorkExecutionSheet(
                sheetState = sheetState,
                bookingId = bookingId,
                actionKind = activeSheetKind!!,
                isLoading = techUiState.isLoading,
                hasPendingExtraCostApproval = techUiState.activeJob?.hasPendingExtraCostApproval == true,
                onUploadEvidence = { fileName, contentType, bytes, onUploaded ->
                    techJobViewModel.uploadEvidence(bookingId, fileName, contentType, bytes, onUploaded)
                },
                onCreatePartsRequest = { partName, qty, source, unitPrice, compatNote, evRef ->
                    techJobViewModel.createPartsRequest(bookingId, partName, qty, source, unitPrice, compatNote, evRef)
                },
                onRefuseCustomerPart = { partName, refusalReason, evRef ->
                    techJobViewModel.refuseCustomerPartByName(bookingId, partName, refusalReason, evRef)
                },
                onRecordPartsUsage = { partName, qty, source, unitPrice, wStatus, wIssuer, wDays, evRef ->
                    techJobViewModel.recordPartsUsage(bookingId, partName, qty, source, unitPrice, wStatus, wIssuer, wDays, evRef)
                },
                onDismiss = { activeSheetKind = null },
                onSubmit = { kind, note, extraCost, evidenceIds, partSource, partOrderLineId ->
                    techJobViewModel.updateProgress(bookingId, kind, note, extraCost, evidenceIds, partSource, partOrderLineId) {
                        activeSheetKind = null
                    }
                }
            )
        }
    }

    composable(
        route = "${AppRoutes.TECHNICIAN_TIMELINE}/{bookingId}",
        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
    ) { backStackEntry ->
        val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
        TechJobTimelineScreen(
            bookingId = bookingId,
            viewModel = techJobViewModel,
            onNavigateBack = { navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME) }
        )
    }

    composable(AppRoutes.TECHNICIAN_NOTIFICATIONS) {
        TechNotificationInboxScreen(
            repository = notificationRepository,
            onNavigateBack = { navController.safePopBackStack(AppRoutes.TECHNICIAN_HOME) },
            onNavigateToJobDetail = { bookingId ->
                navController.navigate("${AppRoutes.TECHNICIAN_JOB_DETAIL}/$bookingId")
            }
        )
    }
}
