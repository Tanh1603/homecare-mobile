package com.tanh.homecare_mobile.feature.customer.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcReturnBlue
import com.tanh.homecare_mobile.ui.theme.HcReturnBlueBg
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrderReturnRequestScreen(
    orderId: String,
    lineId: String,
    commerceRepository: CommerceRepository,
    onBackClick: () -> Unit,
    onReturnSubmitted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var returnType by remember { mutableStateOf("REFUND") } // REFUND, EXCHANGE
    var quantity by remember { mutableIntStateOf(1) }
    var reason by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var orderDetail by remember { mutableStateOf<OrderResponse?>(null) }
    var existingReturns by remember { mutableStateOf<List<OrderReturnResponse>>(emptyList()) }
    var orderLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(orderId) {
        commerceRepository.getOrder(orderId).onSuccess { orderDetail = it }
        commerceRepository.listOrderReturns(orderId).onSuccess { existingReturns = it }
        orderLoaded = true
    }

    val targetLine = orderDetail?.lines?.firstOrNull { it.id == lineId }
    val claimedUnitKeys = existingReturns
        .filter { it.orderLineId == lineId && !it.status.equals("REJECTED", ignoreCase = true) }
        .flatMap { it.unitKeys }
        .toSet()
    val availableUnitKeys = targetLine?.deliveredUnitKeys
        .orEmpty()
        .filterNot { it in claimedUnitKeys }
    var selectedUnitKeys by remember(lineId, availableUnitKeys) {
        mutableStateOf(if (availableUnitKeys.size == 1) availableUnitKeys else emptyList())
    }
    val requiresUnitSelection = availableUnitKeys.size > 1

    val reasonOptions = listOf(
        "Sản phẩm bị lỗi kỹ thuật / không hoạt động",
        "Sai kích thước hoặc chân cắm linh kiện",
        "Giao nhầm mã linh kiện",
        "Linh kiện hư hỏng do vận chuyển"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Yêu cầu hoàn tiền") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = HcReturnBlueBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, tint = HcReturnBlue, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Chính sách hoàn tiền vật tư (7 - 15 ngày)",
                            fontWeight = FontWeight.Bold,
                            color = HcReturnBlue,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Vật tư phụ tùng nhỏ được hỗ trợ yêu cầu hoàn tiền nếu phát hiện lỗi kỹ thuật.",
                            fontSize = 12.sp,
                            color = HcReturnBlue
                        )
                    }
                }
            }

            Text("Hình thức xử lý", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterChip(
                    selected = true,
                    onClick = { returnType = "REFUND" },
                    label = { Text("Hoàn tiền (REFUND)") }
                )
            }

            if (availableUnitKeys.isNotEmpty()) {
                Text(
                    text = if (requiresUnitSelection) {
                        "Chọn đơn vị sản phẩm cần hoàn trả (${selectedUnitKeys.size}/${availableUnitKeys.size})"
                    } else {
                        "Đơn vị sản phẩm hoàn trả"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableUnitKeys.forEach { key ->
                        val unitSuffix = key.substringAfterLast(':', missingDelimiterValue = key)
                        val selected = key in selectedUnitKeys
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (requiresUnitSelection) {
                                    selectedUnitKeys = if (selected) {
                                        selectedUnitKeys - key
                                    } else {
                                        selectedUnitKeys + key
                                    }
                                }
                            },
                            label = { Text("Đơn vị #$unitSuffix", fontSize = 13.sp) }
                        )
                    }
                }
            }

            Text("Lý do hoàn tiền", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasonOptions.forEach { r ->
                    FilterChip(
                        selected = reason == r,
                        onClick = { reason = r },
                        label = { Text(r, fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Mô tả chi tiết lý do") },
                placeholder = { Text("Ghi rõ tình trạng thực tế của linh kiện...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    if (requiresUnitSelection && selectedUnitKeys.isEmpty()) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Vui lòng chọn ít nhất một đơn vị sản phẩm cần hoàn trả")
                        }
                        return@Button
                    }
                    if (reason.isBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Vui lòng chọn hoặc nhập lý do đổi trả")
                        }
                        return@Button
                    }

                    val submitUnitKeys = if (availableUnitKeys.isNotEmpty()) selectedUnitKeys else null
                    val submitQty = submitUnitKeys?.size ?: quantity

                    isSubmitting = true
                    scope.launch {
                        val res = commerceRepository.createOrderReturnWithUnits(
                            orderId = orderId,
                            lineId = lineId,
                            returnType = returnType,
                            quantity = submitQty,
                            reason = reason.trim(),
                            unitKeys = submitUnitKeys
                        )
                        isSubmitting = false
                        res.fold(
                            onSuccess = {
                                onReturnSubmitted()
                            },
                            onFailure = { err ->
                                snackbarHostState.showSnackbar("Gửi yêu cầu thất bại: ${err.message}")
                            }
                        )
                    }
                },
                enabled = !isSubmitting && orderLoaded && (!requiresUnitSelection || selectedUnitKeys.isNotEmpty()),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Gửi yêu cầu đổi trả", fontWeight = FontWeight.Bold)
                }
            }

            if (orderDetail != null) {
                Text(
                    text = "Đơn #${orderDetail!!.id.take(8)} • Tổng ${orderDetail!!.formattedTotalAmount}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (existingReturns.isNotEmpty()) {
                Text(
                    text = "Lịch sử yêu cầu đổi / trả (${existingReturns.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                existingReturns.forEach { ret ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${ret.returnType} • SL: ${ret.quantity}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                HcStatusBadge(status = ret.status, domain = com.tanh.homecare_mobile.ui.theme.StatusDomain.RETURN)
                            }
                            Text(
                                text = ret.reason,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!ret.resolutionNote.isNullOrBlank()) {
                                Text(
                                    text = "Phản hồi: ${ret.resolutionNote}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
