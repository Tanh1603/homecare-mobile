package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceRequestQuotationScreen(
    requestId: String,
    viewModel: BookingViewModel,
    onBackClick: () -> Unit,
    onBookingCreated: (bookingId: String) -> Unit
) {
    val quotations by viewModel.quotations.collectAsState()
    val isLoading by viewModel.quotationsLoading.collectAsState()
    val isSubmitting by viewModel.quotationSubmitting.collectAsState()
    val errorMsg by viewModel.quotationActionError.collectAsState()
    val acceptResult by viewModel.quoteAcceptState.collectAsState()

    LaunchedEffect(requestId) {
        viewModel.resetQuoteAcceptState()
        viewModel.loadQuotations(requestId)
    }

    LaunchedEffect(acceptResult) {
        acceptResult?.onSuccess { accepted ->
            viewModel.resetQuoteAcceptState()
            accepted.repairBookingId?.let(onBookingCreated)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Xem báo giá dịch vụ") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        }
    ) { padding ->
        when {
            isLoading && quotations.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            quotations.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = errorMsg ?: "Chưa có báo giá nào cho yêu cầu này.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(onClick = { viewModel.loadQuotations(requestId) }) {
                        Text("Tải lại")
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!errorMsg.isNullOrBlank()) {
                        item {
                            Text(
                                text = errorMsg!!,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                    items(quotations, key = { it.id }) { q ->
                        QuotationReviewScreen(
                            quotation = q,
                            isSubmitting = isSubmitting,
                            onAccept = { reqId, qId, ver ->
                                viewModel.acceptQuotation(reqId, qId, ver)
                            },
                            onReject = { reqId, qId, reason ->
                                viewModel.rejectQuotation(reqId, qId, reason)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuotationReviewScreen(
    quotation: QuotationDto,
    onAccept: (requestId: String, quoteId: String, version: Int) -> Unit,
    modifier: Modifier = Modifier,
    isSubmitting: Boolean = false,
    onReject: ((requestId: String, quoteId: String, reason: String) -> Unit)? = null
) {
    var showRejectSheet by remember { mutableStateOf(false) }
    var rejectReason by remember { mutableStateOf("") }
    val reqId = quotation.serviceRequestId ?: quotation.bookingId.orEmpty()

    Card(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (quotation.quoteKind == "REVISED") {
                    "Báo giá phát sinh (Phiên bản v${quotation.version})"
                } else {
                    "Báo giá sửa chữa (Phiên bản v${quotation.version})"
                },
                style = MaterialTheme.typography.titleMedium
            )
            if (!quotation.validUntil.isNullOrBlank()) {
                Text(
                    text = "Hiệu lực đến: ${quotation.validUntil}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!quotation.revisionReason.isNullOrBlank()) {
                Text(
                    text = "Lý do phát sinh: ${quotation.revisionReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!quotation.supersedeReason.isNullOrBlank()) {
                Text(
                    text = "Lý do điều chỉnh: ${quotation.supersedeReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            quotation.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "${item.description} x${item.quantity}")
                    Text(text = String.format(Locale.GERMANY, "%,d ₫", item.lineTotal))
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Tổng hạng mục")
                Text(text = String.format(Locale.GERMANY, "%,d ₫", quotation.itemsTotal))
            }
            if (quotation.inspectionFeePaid > 0 && quotation.inspectionFeeCredit == 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Phí khảo sát đã thu (không khấu trừ)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = String.format(Locale.GERMANY, "%,d ₫", quotation.inspectionFeePaid),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (quotation.inspectionFeeCredit > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Khấu trừ phí khảo sát đã thu")
                    Text(text = "-" + String.format(Locale.GERMANY, "%,d ₫", quotation.inspectionFeeCredit))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Còn phải thanh toán",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = String.format(Locale.GERMANY, "%,d ₫", quotation.totalDueAfterCredit),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            if (quotation.status == "SENT") {
                Button(
                    onClick = { onAccept(reqId, quotation.id, quotation.version) },
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Chấp nhận báo giá & Tạo lịch sửa chữa")
                    }
                }
                if (onReject != null) {
                    OutlinedButton(
                        onClick = { showRejectSheet = true },
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Từ chối báo giá")
                    }
                }
            } else {
                Text(
                    text = "Trạng thái: ${quotation.status}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showRejectSheet && onReject != null) {
        HcFormBottomSheet(
            title = "Từ chối báo giá",
            subtitle = "Yêu cầu sẽ chuyển sang chế độ chọn đơn vị khác (tối đa 3 lượt).",
            isSubmitting = isSubmitting,
            hasUnsavedChanges = rejectReason.isNotBlank(),
            confirmEnabled = rejectReason.isNotBlank(),
            confirmLabel = "Xác nhận từ chối",
            onDismiss = {
                showRejectSheet = false
                rejectReason = ""
            },
            onConfirm = {
                onReject(reqId, quotation.id, rejectReason.trim())
                showRejectSheet = false
                rejectReason = ""
            }
        ) {
            OutlinedTextField(
                value = rejectReason,
                onValueChange = { rejectReason = it },
                label = { Text("Lý do từ chối *") },
                placeholder = { Text("VD: Giá vật tư cao hơn dự kiến") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
        }
    }
}
