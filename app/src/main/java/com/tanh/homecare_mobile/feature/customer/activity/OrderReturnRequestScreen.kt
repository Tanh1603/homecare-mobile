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
import androidx.compose.foundation.layout.heightIn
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
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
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
import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import com.tanh.homecare_mobile.ui.components.HcErrorView
import com.tanh.homecare_mobile.ui.components.HcLoadingView
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.launch

internal data class OrderReturnResolvedData(
    val order: OrderResponse,
    val targetLine: OrderLineResponse,
    val existingReturns: List<OrderReturnResponse>,
    val availableUnitKeys: List<String>,
    val remainingQuantity: Int
) {
    val canSubmit: Boolean
        get() = targetLine.fulfillmentStatus in RETURNABLE_LINE_STATUSES &&
            remainingQuantity > 0 &&
            (targetLine.deliveredUnitKeys.isEmpty() || availableUnitKeys.isNotEmpty())
}

private val RETURNABLE_LINE_STATUSES = setOf("DELIVERED", "PARTIALLY_DELIVERED", "PARTIALLY_RETURNED")

internal fun resolveOrderReturnData(
    orderResult: Result<OrderResponse>,
    returnsResult: Result<List<OrderReturnResponse>>,
    lineId: String
): Result<OrderReturnResolvedData> {
    val order = orderResult.getOrElse { err ->
        return Result.failure(IllegalStateException(err.message ?: "Không thể tải thông tin đơn hàng.", err))
    }
    val existingReturns = returnsResult.getOrElse { err ->
        return Result.failure(IllegalStateException(err.message ?: "Không thể tải lịch sử đổi trả.", err))
    }
    val targetLine = order.lines.firstOrNull { it.id == lineId }
        ?: return Result.failure(IllegalStateException("Không tìm thấy dòng sản phẩm cần hoàn trả trong đơn hàng."))

    val activeReturns = existingReturns.filter {
        it.orderLineId == lineId && !it.status.equals("REJECTED", ignoreCase = true)
    }
    val claimedUnitKeys = activeReturns.flatMap { it.unitKeys }.toSet()
    val availableUnitKeys = targetLine.deliveredUnitKeys.filterNot { it in claimedUnitKeys }
    val deliveredLimit = if (targetLine.deliveredQuantity > 0) targetLine.deliveredQuantity else targetLine.quantity
    val remainingQty = (deliveredLimit - activeReturns.sumOf { it.quantity }).coerceAtLeast(0)
    return Result.success(
        OrderReturnResolvedData(
            order = order,
            targetLine = targetLine,
            existingReturns = existingReturns,
            availableUnitKeys = availableUnitKeys,
            remainingQuantity = remainingQty
        )
    )
}

internal fun toggleUnitKeySelection(
    current: List<String>,
    key: String,
    maxAllowed: Int
): List<String> {
    if (key in current) return current - key
    if (maxAllowed <= 0 || current.size >= maxAllowed) return current
    return current + key
}

internal fun validateAndBuildReturnSubmission(
    data: OrderReturnResolvedData?,
    selectedUnitKeys: List<String>,
    quantity: Int,
    reason: String
): Result<Pair<Int, List<String>?>> {
    if (data == null || !data.canSubmit) {
        return Result.failure(IllegalArgumentException("Không thể xác định dòng sản phẩm hợp lệ để hoàn trả"))
    }
    if (data.availableUnitKeys.size > 1 && selectedUnitKeys.isEmpty()) {
        return Result.failure(IllegalArgumentException("Vui lòng chọn ít nhất một đơn vị sản phẩm cần hoàn trả"))
    }
    if (reason.isBlank()) {
        return Result.failure(IllegalArgumentException("Vui lòng chọn hoặc nhập lý do đổi trả"))
    }
    val submitUnitKeys = if (data.availableUnitKeys.isNotEmpty()) selectedUnitKeys else null
    if (submitUnitKeys != null && submitUnitKeys.size > data.remainingQuantity) {
        return Result.failure(
            IllegalArgumentException("Số đơn vị được chọn vượt quá số lượng có thể hoàn trả (${data.remainingQuantity})")
        )
    }
    val submitQty = submitUnitKeys?.size ?: quantity.coerceIn(1, data.remainingQuantity)
    return Result.success(submitQty to submitUnitKeys)
}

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
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var resolvedData by remember { mutableStateOf<OrderReturnResolvedData?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(orderId, lineId, reloadNonce) {
        isLoading = true
        loadError = null
        val orderRes = commerceRepository.getOrder(orderId)
        val returnsRes = if (orderRes.isSuccess) {
            commerceRepository.listOrderReturns(orderId)
        } else {
            Result.success(emptyList())
        }
        resolveOrderReturnData(orderRes, returnsRes, lineId).fold(
            onSuccess = {
                resolvedData = it
                loadError = null
            },
            onFailure = { err ->
                resolvedData = null
                loadError = err.message ?: "Không thể tải thông tin đơn hàng."
            }
        )
        isLoading = false
    }

    val orderDetail = resolvedData?.order
    val targetLine = resolvedData?.targetLine
    val existingReturns = resolvedData?.existingReturns.orEmpty()
    val availableUnitKeys = resolvedData?.availableUnitKeys.orEmpty()
    val canSubmitLine = resolvedData?.canSubmit == true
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
                colors = hcPrimaryTopAppBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        when {
            isLoading -> {
                HcLoadingView(
                    message = "Đang tải thông tin đơn hàng...",
                    modifier = Modifier.padding(paddingValues)
                )
            }
            loadError != null -> {
                HcErrorView(
                    message = loadError!!,
                    onRetry = { reloadNonce++ },
                    modifier = Modifier.padding(paddingValues)
                )
            }
            else -> {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(HcSpacing.base)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.base)
        ) {
            if (!canSubmitLine) {
                Card(
                    shape = RoundedCornerShape(HcRadius.md),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Không còn đơn vị sản phẩm nào đủ điều kiện gửi yêu cầu hoàn trả cho dòng hàng này.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(HcSpacing.md)
                    )
                }
            }
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.hcSemanticColors.infoContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, tint = MaterialTheme.hcSemanticColors.info, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Chính sách hoàn tiền vật tư (7 - 15 ngày)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.hcSemanticColors.info,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Vật tư phụ tùng nhỏ được hỗ trợ yêu cầu hoàn tiền nếu phát hiện lỗi kỹ thuật.",
                            fontSize = 12.sp,
                            color = MaterialTheme.hcSemanticColors.info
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
                val maxSelectableUnits = (resolvedData?.remainingQuantity ?: availableUnitKeys.size)
                    .coerceAtMost(availableUnitKeys.size)
                Text(
                    text = if (requiresUnitSelection) {
                        "Chọn đơn vị sản phẩm cần hoàn trả (${selectedUnitKeys.size}/$maxSelectableUnits)"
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
                        val canToggle = !requiresUnitSelection || selected || selectedUnitKeys.size < maxSelectableUnits
                        FilterChip(
                            selected = selected,
                            enabled = canToggle,
                            onClick = {
                                if (requiresUnitSelection) {
                                    selectedUnitKeys = toggleUnitKeySelection(
                                        current = selectedUnitKeys,
                                        key = key,
                                        maxAllowed = maxSelectableUnits
                                    )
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
                    val submission = validateAndBuildReturnSubmission(
                        data = resolvedData,
                        selectedUnitKeys = selectedUnitKeys,
                        quantity = quantity,
                        reason = reason
                    ).getOrElse { err ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                            com.tanh.homecare_mobile.core.network.ErrorCodeMapper.toUserMessage(
                                err,
                                "Dữ liệu hoàn trả không hợp lệ."
                            )
                        )
                        }
                        return@Button
                    }
                    val (submitQty, submitUnitKeys) = submission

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
                                snackbarHostState.showSnackbar(
                                    com.tanh.homecare_mobile.core.network.ErrorCodeMapper.toUserMessage(
                                        err,
                                        "Gửi yêu cầu hoàn trả thất bại. Vui lòng thử lại."
                                    )
                                )
                            }
                        )
                    }
                },
                enabled = !isSubmitting && targetLine != null && canSubmitLine && (!requiresUnitSelection || selectedUnitKeys.isNotEmpty()),
                shape = RoundedCornerShape(HcRadius.md),
                modifier = Modifier.fillMaxWidth().heightIn(min = com.tanh.homecare_mobile.ui.theme.HcTouchTarget.buttonHeight)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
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
                        shape = RoundedCornerShape(HcRadius.lg),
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
    }
}
