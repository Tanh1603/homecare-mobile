package com.tanh.homecare_mobile.feature.customer.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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

    LaunchedEffect(orderId) {
        commerceRepository.getOrder(orderId).onSuccess { orderDetail = it }
        commerceRepository.listOrderReturns(orderId).onSuccess { existingReturns = it }
    }

    val reasonOptions = listOf(
        "Sản phẩm bị lỗi kỹ thuật / không hoạt động",
        "Sai kích thước hoặc chân cắm linh kiện",
        "Giao nhầm mã linh kiện",
        "Linh kiện hư hỏng do vận chuyển"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Yêu cầu đổi / trả hàng") },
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
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, tint = Color(0xFF1565C0), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Chính sách đổi trả vật tư (7 - 15 ngày)",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0D47A1),
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Vật tư phụ tùng nhỏ được hỗ trợ đổi sản phẩm mới hoặc hoàn tiền nếu phát hiện lỗi kỹ thuật.",
                            fontSize = 12.sp,
                            color = Color(0xFF1565C0)
                        )
                    }
                }
            }

            Text("Hình thức xử lý mong muốn", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterChip(
                    selected = returnType == "REFUND",
                    onClick = { returnType = "REFUND" },
                    label = { Text("Hoàn tiền (REFUND)") }
                )
                FilterChip(
                    selected = returnType == "EXCHANGE",
                    onClick = { returnType = "EXCHANGE" },
                    label = { Text("Đổi hàng mới (EXCHANGE)") }
                )
            }

            Text("Lý do đổi / trả hàng", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                    if (reason.isBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Vui lòng chọn hoặc nhập lý do đổi trả")
                        }
                        return@Button
                    }

                    isSubmitting = true
                    scope.launch {
                        val res = commerceRepository.createOrderReturn(
                            orderId = orderId,
                            lineId = lineId,
                            returnType = returnType,
                            quantity = quantity,
                            reason = reason.trim()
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
                enabled = !isSubmitting,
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
                                HcStatusBadge(status = ret.status)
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
