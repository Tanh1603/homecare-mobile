package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import java.util.Locale

private val VietnamLocale = Locale.forLanguageTag("vi-VN")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceRequestQuotationScreen(
    requestId: String,
    viewModel: BookingViewModel,
    onBackClick: () -> Unit,
    onBookingCreated: (bookingId: String) -> Unit
) {
    val quotations by viewModel.quotations.collectAsState()
    val request by viewModel.quotationRequest.collectAsState()
    val loadedDiagnostic by viewModel.quotationDiagnostic.collectAsState()
    val isLoading by viewModel.quotationsLoading.collectAsState()
    val isSubmitting by viewModel.quotationSubmitting.collectAsState()
    val error by viewModel.quotationActionError.collectAsState()
    val acceptResult by viewModel.quoteAcceptState.collectAsState()
    val currentRequest = request?.takeIf { it.id == requestId }
    val diagnostic = loadedDiagnostic?.takeIf { it.id == currentRequest?.diagnosticBookingId }
    val latestQuote = quotations.filter { it.quoteKind == "INITIAL" }.maxByOrNull { it.version }
    val minimumRepairTime = parseQuotationInstant(diagnostic?.preferredEnd)
    val originalStart = parseQuotationInstant(currentRequest?.preferredStart)
    val originalEnd = parseQuotationInstant(currentRequest?.preferredEnd)
    val originalWindowValid = originalStart != null && originalEnd != null &&
        originalStart > System.currentTimeMillis() && originalEnd > originalStart
    val requiresAppointment = currentRequest?.requiresOnsiteSurvey == true || !originalWindowValid
    val surveyIncomplete = currentRequest?.requiresOnsiteSurvey == true && diagnostic != null &&
        !diagnostic.hasRecordedSurvey()
    val reload = { viewModel.loadQuotations(requestId) }

    LaunchedEffect(requestId) {
        viewModel.resetQuoteAcceptState()
        reload()
    }
    LaunchedEffect(acceptResult) {
        acceptResult?.getOrNull()?.takeIf { it.serviceRequestId == requestId }?.let { accepted ->
            viewModel.resetQuoteAcceptState()
            if (accepted.repairBookingId != null) onBookingCreated(accepted.repairBookingId)
            else reload()
        }
    }

    BackHandler(enabled = isSubmitting) {}

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.quotation_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick, enabled = !isSubmitting) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.quotation_back))
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            quotations.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(error ?: R.string.quotation_empty))
                ReloadQuotationButton(reload)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val missingContext = latestQuote?.status == "SENT" &&
                    (currentRequest == null || (currentRequest.requiresOnsiteSurvey && minimumRepairTime == null))
                if (error != null || missingContext || surveyIncomplete) {
                    item {
                        Text(
                            stringResource(error ?: if (surveyIncomplete) {
                                R.string.quotation_survey_incomplete
                            } else {
                                R.string.quotation_context_error
                            }),
                            color = MaterialTheme.colorScheme.error
                        )
                        ReloadQuotationButton(reload)
                    }
                }
                val surveyNote = diagnostic?.workUpdates
                    ?.lastOrNull { it.kind == "DIAGNOSED" && !it.note.isNullOrBlank() }
                    ?.note
                if (!surveyNote.isNullOrBlank()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(HcRadius.lg),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Kết quả khảo sát", style = MaterialTheme.typography.titleSmall)
                                Text(surveyNote.trim(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                items(quotations.sortedByDescending { it.version }, key = { it.id }) { quote ->
                    val canRespond = !missingContext &&
                        quote.id == latestQuote?.id &&
                        currentRequest?.status == "QUOTATION_SENT" &&
                        currentRequest?.assignedProviderId == quote.providerId &&
                        quote.status == "SENT" &&
                        (parseQuotationInstant(quote.validUntil) ?: Long.MIN_VALUE) >= System.currentTimeMillis()
                    QuotationCard(
                        quotation = quote,
                        configuredFee = currentRequest?.inspectionFee ?: 0,
                        canRespond = canRespond,
                        requiresAppointment = requiresAppointment,
                        minimumRepairTime = minimumRepairTime,
                        surveyWindow = diagnostic?.let { booking ->
                            val start = booking.preferredStart
                            val end = booking.preferredEnd
                            if (start != null && end != null) BookingTimeWindow(start, end) else null
                        },
                        isSubmitting = isSubmitting,
                        canApprove = !surveyIncomplete,
                        onAccept = { appointment ->
                            viewModel.acceptQuotation(requestId, quote.id, quote.version, appointment?.start, appointment?.end)
                        },
                        onReject = { reason -> viewModel.rejectQuotation(requestId, quote.id, reason) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReloadQuotationButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(HcRadius.md),
        modifier = Modifier.heightIn(min = HcTouchTarget.minSize)
    ) { Text(stringResource(R.string.quotation_reload)) }
}

@Composable
private fun QuotationCard(
    quotation: QuotationDto,
    configuredFee: Long,
    canRespond: Boolean,
    requiresAppointment: Boolean,
    minimumRepairTime: Long?,
    surveyWindow: BookingTimeWindow?,
    isSubmitting: Boolean,
    canApprove: Boolean,
    onAccept: (BookingTimeWindow?) -> Unit,
    onReject: (String) -> Unit
) {
    var showRejectSheet by rememberSaveable { mutableStateOf(false) }
    var rejectReason by rememberSaveable { mutableStateOf("") }
    var showAppointment by rememberSaveable { mutableStateOf(false) }
    var appointment by rememberSaveable { mutableStateOf<String?>(null) }
    var appointmentEnd by rememberSaveable { mutableStateOf<String?>(null) }
    val isRevised = quotation.quoteKind == "REVISED"
    val validUntil = parseQuotationInstant(quotation.validUntil)
    val expired = validUntil != null && validUntil < System.currentTimeMillis()
    val status = when (quotation.status) {
        "SENT" -> if (expired) R.string.quotation_expired else R.string.quotation_pending
        "ACCEPTED" -> R.string.quotation_accepted
        "REJECTED" -> R.string.quotation_rejected
        "SUPERSEDED" -> R.string.quotation_superseded
        "EXPIRED" -> R.string.quotation_expired
        else -> R.string.quotation_unavailable
    }
    val start = appointment
    val end = appointmentEnd
    val selectedWindow = if (start != null && end != null) BookingTimeWindow(start, end) else null
    val selectedStart = parseQuotationInstant(selectedWindow?.start)
    val validSelection = selectedStart != null &&
        selectedStart > System.currentTimeMillis() &&
        (minimumRepairTime == null || selectedStart >= minimumRepairTime)

    Card(
        shape = RoundedCornerShape(HcRadius.lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(if (isRevised) R.string.quotation_revised else R.string.quotation_initial),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(status), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (quotation.status == "SENT" && !expired && validUntil != null) {
                Text(
                    stringResource(R.string.quotation_valid_until, formatVietnamTime(validUntil, "dd/MM/yyyy HH:mm")),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            listOfNotNull(quotation.revisionReason, quotation.supersedeReason)
                .filter(String::isNotBlank)
                .forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            quotation.items.forEach { item ->
                PriceRow(
                    stringResource(R.string.quotation_line_quantity, item.description, item.quantity),
                    formatQuotationPrice(item.lineTotal)
                )
            }
            quotation.notes?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider()
            PriceRow(stringResource(R.string.quotation_total), formatQuotationPrice(quotation.itemsTotal))
            if (quotation.inspectionFeePaid > 0) {
                PriceRow(stringResource(R.string.quotation_fee_paid), formatQuotationPrice(quotation.inspectionFeePaid))
            } else if (configuredFee > 0) {
                PriceRow(stringResource(R.string.quotation_fee_unconfirmed), formatQuotationPrice(configuredFee))
            }
            if (quotation.inspectionFeeCredit > 0) {
                PriceRow(stringResource(R.string.quotation_fee_credit), formatQuotationPrice(-quotation.inspectionFeeCredit))
            }
            PriceRow(
                stringResource(R.string.quotation_remaining),
                formatQuotationPrice(quotation.totalDueAfterCredit),
                emphasized = true
            )
            if (quotation.inspectionFeePaid > 0) {
                PriceRow(
                    stringResource(R.string.quotation_total_recorded),
                    formatQuotationPrice(quotation.totalDueAfterCredit + quotation.inspectionFeePaid)
                )
            }
            if (canRespond && canApprove) {
                surveyWindow?.let { window ->
                    AppointmentSummary(window, R.string.quotation_survey_summary)
                }
                OutlinedButton(
                    onClick = { showAppointment = true },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = HcTouchTarget.minSize)
                ) {
                    Text(stringResource(if (selectedWindow == null) R.string.quotation_choose_slot else R.string.quotation_change_slot))
                }
                if (selectedWindow != null) {
                    AppointmentSummary(selectedWindow, R.string.quotation_slot_summary)
                }
                if (!validSelection && requiresAppointment) {
                    val guidance = if (minimumRepairTime == null) {
                        R.string.quotation_slot_required_remote
                    } else {
                        R.string.quotation_slot_required
                    }
                    Text(stringResource(guidance), style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { onAccept(selectedWindow) },
                    enabled = !isSubmitting && (validSelection || (!requiresAppointment && selectedWindow == null)),
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = HcTouchTarget.minSize)
                ) {
                    Text(stringResource(if (isSubmitting) R.string.quotation_processing else R.string.quotation_accept))
                }
            }
            if (canRespond) {
                OutlinedButton(
                    onClick = { showRejectSheet = true },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = HcTouchTarget.minSize)
                ) { Text(stringResource(R.string.quotation_reject)) }
            }
        }
    }

    if (showAppointment && canRespond && canApprove) {
        RepairAppointmentSheet(
            minimumRepairTime = minimumRepairTime,
            initialWindow = selectedWindow,
            onDismiss = { showAppointment = false },
            onSelect = {
                appointment = it.start
                appointmentEnd = it.end
                showAppointment = false
            }
        )
    }

    if (showRejectSheet && canRespond) {
        HcFormBottomSheet(
            title = stringResource(R.string.quotation_reject),
            isSubmitting = isSubmitting,
            hasUnsavedChanges = rejectReason.isNotBlank(),
            confirmEnabled = rejectReason.isNotBlank(),
            confirmLabel = stringResource(R.string.quotation_confirm_reject),
            onDismiss = {
                showRejectSheet = false
                rejectReason = ""
            },
            onConfirm = {
                onReject(rejectReason.trim())
                showRejectSheet = false
                rejectReason = ""
            }
        ) {
            OutlinedTextField(
                value = rejectReason,
                onValueChange = { rejectReason = it },
                label = { Text(stringResource(R.string.quotation_rejection_reason)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
        }
    }
}

@Composable
private fun AppointmentSummary(window: BookingTimeWindow, label: Int) {
    val start = parseQuotationInstant(window.start) ?: return
    val end = parseQuotationInstant(window.end) ?: return
    Text(
        stringResource(
            label,
            formatVietnamTime(start, "dd/MM/yyyy HH:mm"),
            formatVietnamTime(end, "dd/MM/yyyy HH:mm")
        ),
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun PriceRow(label: String, value: String, emphasized: Boolean = false) {
    val style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, modifier = Modifier.weight(1f), style = style)
        Text(value, textAlign = TextAlign.End, style = style)
    }
}

private fun BookingDto.hasRecordedSurvey(): Boolean =
    status in setOf("IN_PROGRESS", "WAITING_FOR_PARTS", "COMPLETED_PENDING_ACCEPTANCE", "COMPLETED", "ACCEPTED") &&
        workUpdates.any { it.kind == "DIAGNOSED" && !it.note.isNullOrBlank() }

internal fun formatQuotationPrice(amount: Long): String =
    String.format(VietnamLocale, "%,d ₫", amount)
