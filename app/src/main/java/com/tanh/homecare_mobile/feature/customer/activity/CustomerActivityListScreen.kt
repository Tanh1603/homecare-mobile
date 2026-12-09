package com.tanh.homecare_mobile.feature.customer.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import com.tanh.homecare_mobile.core.tracking.HcTrackingProgressBar
import com.tanh.homecare_mobile.core.tracking.resolveServiceTrackingSummary
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestDto
import com.tanh.homecare_mobile.feature.customer.service_booking.formatQuotationPrice
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.StatusDomain
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerActivityListScreen(
    viewModel: CustomerActivityViewModel,
    onNavigateToBookingDetail: (bookingId: String) -> Unit,
    onNavigateToOrderReturn: (orderId: String, lineId: String) -> Unit,
    onNavigateToPayOrder: (orderId: String) -> Unit,
    onNavigateToQuotationReview: (requestId: String) -> Unit = {},
    onNavigateToInstallBooking: (serviceId: String, orderId: String, orderLineId: String) -> Unit = { _, _, _ -> },
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var categoryFilter by rememberSaveable { mutableIntStateOf(0) } // 0=Tất cả, 1=Dịch vụ, 2=Đơn hàng
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshIfStale()
        onPauseOrDispose {}
    }

    val bookingsById = remember(uiState.bookings) { uiState.bookings.associateBy { it.id } }
    val linkedBookingIds = remember(uiState.serviceRequests) {
        uiState.serviceRequests.flatMap { listOfNotNull(it.diagnosticBookingId, it.repairBookingId) }.toSet()
    }
    val standaloneBookings = remember(uiState.bookings, linkedBookingIds) {
        uiState.bookings.filter { it.id !in linkedBookingIds }
    }
    val historicalRequests = remember(uiState.serviceRequests, bookingsById) {
        uiState.serviceRequests.filter { request ->
            isHistoricalJourney(request.status, request.repairBookingId?.let(bookingsById::get)?.status)
        }
    }
    val historicalBookings = remember(standaloneBookings) {
        standaloneBookings.filter { it.status in historicalBookingStatuses }
    }
    val historicalOrderStatuses = remember { setOf("COMPLETED", "DELIVERED", "CANCELLED", "REFUNDED") }
    val visibleRequests = if (showHistory) historicalRequests else uiState.serviceRequests - historicalRequests.toSet()
    val visibleBookings = if (showHistory) historicalBookings else standaloneBookings - historicalBookings.toSet()
    val visibleOrders = if (showHistory) {
        uiState.orders.filter { it.status in historicalOrderStatuses }
    } else {
        uiState.orders.filter { it.status !in historicalOrderStatuses }
    }
    val showServices = categoryFilter == 0 || categoryFilter == 1
    val showOrders = categoryFilter == 0 || categoryFilter == 2

    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        Surface(color = scheme.surface) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = HcSpacing.base,
                            end = HcSpacing.base,
                            top = HcSpacing.md,
                            bottom = HcSpacing.xs
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val segmentOptions = listOf(
                            false to "Đang xử lý",
                            true to "Lịch sử"
                        )
                        segmentOptions.forEach { (historyOption, label) ->
                            val isSelected = showHistory == historyOption
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = HcTouchTarget.minSize)
                                    .clip(CircleShape)
                                    .background(if (isSelected) scheme.primary else Color.Transparent)
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.Tab,
                                        onClick = { showHistory = historyOption }
                                    )
                                    .padding(horizontal = HcSpacing.sm),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                }

                val chipColors = FilterChipDefaults.filterChipColors(
                    containerColor = scheme.surface,
                    selectedContainerColor = scheme.primaryContainer,
                    selectedLabelColor = scheme.onPrimaryContainer
                )
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base, vertical = HcSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                ) {
                    item(key = "filter-all") {
                        FilterChip(
                            selected = categoryFilter == 0,
                            onClick = { categoryFilter = 0 },
                            shape = CircleShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = categoryFilter == 0,
                                borderColor = scheme.outlineVariant,
                                selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                            ),
                            label = {
                                Text(
                                    text = "Tất cả",
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        )
                    }
                    item(key = "filter-bookings") {
                        FilterChip(
                            selected = categoryFilter == 1,
                            onClick = { categoryFilter = 1 },
                            shape = CircleShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = categoryFilter == 1,
                                borderColor = scheme.outlineVariant,
                                selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                            ),
                            label = {
                                Text(
                                    text = "Dịch vụ",
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        )
                    }
                    item(key = "filter-orders") {
                        FilterChip(
                            selected = categoryFilter == 2,
                            onClick = { categoryFilter = 2 },
                            shape = CircleShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = categoryFilter == 2,
                                borderColor = scheme.outlineVariant,
                                selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                            ),
                            label = {
                                Text(
                                    text = stringResource(R.string.activity_orders),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        )
                    }
                }
                HorizontalDivider(color = scheme.outlineVariant)
            }
        }

            if (uiState.errorMessage != null && !uiState.isLoading && uiState.bookings.isEmpty() && uiState.orders.isEmpty() && uiState.serviceRequests.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(HcSpacing.base), contentAlignment = Alignment.Center) {
                    HcEmptyState(
                        icon = Icons.Default.Build,
                        title = "Không thể tải dữ liệu",
                        description = "Vui lòng thử lại sau.",
                        actionLabel = "Thử tải lại",
                        onActionClick = { viewModel.loadAll() }
                    )
                }
            } else {
                val hasLoadedData = uiState.bookings.isNotEmpty() || uiState.serviceRequests.isNotEmpty() || uiState.orders.isNotEmpty()
                PullToRefreshBox(
                    isRefreshing = uiState.isLoading && hasLoadedData,
                    onRefresh = { viewModel.loadAll() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.isLoading && !hasLoadedData) {
                        HcListSkeleton(itemCount = 4, itemHeight = 110.dp)
                    } else {
                        var orderIdToCancel by remember { mutableStateOf<String?>(null) }
                        if (orderIdToCancel != null) {
                            AlertDialog(
                                onDismissRequest = { orderIdToCancel = null },
                                title = { Text("Xác nhận hủy đơn hàng") },
                                text = { Text("Đơn hàng chưa thanh toán sẽ bị hủy và giải phóng tồn kho. Bạn có chắc chắn không?") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        val id = orderIdToCancel!!
                                        orderIdToCancel = null
                                        viewModel.cancelOrder(id)
                                    }) {
                                        Text("Hủy đơn hàng", color = MaterialTheme.colorScheme.error)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { orderIdToCancel = null }) { Text("Đóng") }
                                }
                            )
                        }
                        val noItems = (!showServices || (visibleRequests.isEmpty() && visibleBookings.isEmpty())) &&
                            (!showOrders || visibleOrders.isEmpty())
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(HcSpacing.base),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
                        ) {
                            if (noItems) {
                                item {
                                    HcEmptyState(
                                        icon = Icons.Default.Build,
                                        title = if (showHistory) "Chưa có lịch sử hoạt động" else "Không có hoạt động đang xử lý",
                                        description = ""
                                    )
                                }
                            }
                            if (showServices) {
                                items(visibleRequests, key = { "request-${it.id}" }) { request ->
                                    ServiceRequestCard(
                                        request = request,
                                        bookings = listOfNotNull(request.diagnosticBookingId, request.repairBookingId)
                                            .distinct().mapNotNull(bookingsById::get),
                                        onOpenBooking = onNavigateToBookingDetail,
                                        onOpenQuotation = { onNavigateToQuotationReview(request.id) },
                                        onCancelRequest = { viewModel.cancelServiceRequest(request.id) }
                                    )
                                }
                                items(visibleBookings, key = { "booking-${it.id}" }) { bk ->
                                    val summary = resolveServiceTrackingSummary(
                                        priceType = "FIXED",
                                        requiresOnsiteSurvey = false,
                                        requestStatus = null,
                                        diagnosticStatus = null,
                                        bookingStatus = bk.status,
                                        hasDiagnosticBooking = false,
                                        pendingRescheduleBy = bk.pendingRescheduleBy
                                    )
                                    Card(
                                        shape = RoundedCornerShape(HcRadius.lg),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        modifier = Modifier.fillMaxWidth().clickable { onNavigateToBookingDetail(bk.id) }
                                    ) {
                                        Column(modifier = Modifier.padding(HcSpacing.base), verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                                            val bookingFlowTag = when {
                                                bk.isWarrantyClaim -> "Bảo hành"
                                                bk.purpose?.equals("INSTALLATION", ignoreCase = true) == true -> "Lắp đặt"
                                                else -> "Đặt trực tiếp"
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = HcSpacing.sm)) {
                                                    Text(
                                                        text = bookingFlowTag,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = com.tanh.homecare_mobile.core.format.formatBookingServiceName(bk.serviceName, bk.purpose),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp
                                                    )
                                                }
                                                HcStatusBadge(status = bk.status, domain = StatusDomain.BOOKING)
                                            }
                                            HcTrackingProgressBar(summary = summary)
                                            formatLocalBookingTime(bk.preferredStart)?.let { timeText ->
                                                Text(
                                                    text = "Lịch hẹn: $timeText",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = bk.displayAddress,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    if (bk.isWarrantyClaim) "Bảo hành 0 ₫" else "Chi phí: ${bk.formattedPrice}",
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontSize = 13.sp
                                                )
                                                Text("Theo dõi →", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                            if (showOrders && visibleOrders.isNotEmpty()) {
                                items(visibleOrders, key = { "order-${it.id}" }) { ord ->
                                    OrderSummaryCard(
                                        order = ord,
                                        onPay = { onNavigateToPayOrder(ord.id) },
                                        onCancel = { orderIdToCancel = ord.id },
                                        onReturnLine = { lineId -> onNavigateToOrderReturn(ord.id, lineId) },
                                        onBookInstall = { srvId, lineId ->
                                            onNavigateToInstallBooking(srvId, ord.id, lineId)
                                        }
                                    )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(
    order: OrderResponse,
    onPay: () -> Unit,
    onCancel: () -> Unit,
    onReturnLine: (lineId: String) -> Unit,
    onBookInstall: (serviceId: String, lineId: String) -> Unit = { _, _ -> }
) {
    Card(
        shape = RoundedCornerShape(HcRadius.lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(HcSpacing.base)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.activity_orders)} #${order.id.take(8).uppercase()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                HcStatusBadge(status = order.status, domain = StatusDomain.ORDER)
            }

            Spacer(Modifier.height(HcSpacing.sm))

            order.lines.forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (line.deliveredQuantity in 1 until line.quantity) {
                            "${line.quantity}x ${line.productName} (đã giao ${line.deliveredQuantity}/${line.quantity})"
                        } else {
                            "${line.quantity}x ${line.productName}"
                        },
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(HcSpacing.sm))
                    Text(text = line.formattedLineTotal, fontSize = 13.sp, fontWeight = FontWeight.Medium)

                    if ((line.fulfillmentStatus == "DELIVERED" ||
                            line.fulfillmentStatus == "PARTIALLY_DELIVERED" ||
                            line.fulfillmentStatus == "PARTIALLY_RETURNED" ||
                            line.deliveredQuantity > 0) && order.isPaid
                    ) {
                        Spacer(Modifier.width(HcSpacing.sm))
                        OutlinedButton(
                            onClick = { onReturnLine(line.id) },
                            shape = RoundedCornerShape(HcRadius.sm)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hoàn tiền", fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(HcSpacing.md))
            HorizontalDivider()
            Spacer(Modifier.height(HcSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tổng tiền: ${order.formattedTotalAmount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                if (order.isPendingPayment) {
                    Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                        if (order.isCancellableUnpaid) {
                            OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(HcRadius.sm)) {
                                Text("Hủy đơn", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        Button(onClick = onPay, shape = RoundedCornerShape(HcRadius.sm)) {
                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Thanh toán VNPAY", fontSize = 12.sp)
                        }
                    }
                } else if (order.isPaid && order.installOfferingId != null) {
                    val installLineId = order.installOrderLineId ?: order.lines.firstOrNull()?.id
                    when {
                        order.installEntitlementStatus == "BOOKED" || order.installBookingId != null -> {
                            Text(
                                text = "Đã đặt lịch lắp đặt",
                                fontSize = 12.sp,
                                color = MaterialTheme.hcSemanticColors.success,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        order.installEntitlementStatus == "SERVICE_COMPLETED" -> {
                            Text(
                                text = "Đã hoàn tất lắp đặt",
                                fontSize = 12.sp,
                                color = MaterialTheme.hcSemanticColors.success,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        order.installProductReady && order.installConsentAccepted && installLineId != null &&
                            (order.installEntitlementStatus == null || order.installEntitlementStatus == "ACTIVE") -> {
                            Button(
                                onClick = { onBookInstall(order.installOfferingId, installLineId) },
                                shape = RoundedCornerShape(HcRadius.sm)
                            ) {
                                Text("Đặt lịch lắp đặt", fontSize = 12.sp)
                            }
                        }
                        !order.installProductReady -> {
                            Text(
                                text = "Chờ nhận hàng để đặt lắp đặt",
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

@Composable
private fun ServiceRequestCard(
    request: ServiceRequestDto,
    bookings: List<BookingDto>,
    onOpenBooking: (String) -> Unit,
    onOpenQuotation: () -> Unit,
    onCancelRequest: () -> Unit
) {
    val diagnostic = bookings.firstOrNull { it.id == request.diagnosticBookingId }
    val repair = bookings.firstOrNull { it.id == request.repairBookingId }
    val rawTitle = repair?.serviceName ?: diagnostic?.serviceName
    val title = if (!rawTitle.isNullOrBlank()) {
        com.tanh.homecare_mobile.core.format.formatBookingServiceName(rawTitle)
    } else if (request.priceType == "QUOTE_REQUIRED") {
        stringResource(R.string.activity_quote_service)
    } else {
        stringResource(R.string.activity_technical_service)
    }
    val summary = resolveServiceTrackingSummary(
        priceType = request.priceType,
        requiresOnsiteSurvey = request.requiresOnsiteSurvey,
        requestStatus = request.status,
        diagnosticStatus = diagnostic?.status,
        bookingStatus = repair?.status,
        hasDiagnosticBooking = diagnostic != null || request.diagnosticBookingId != null,
        pendingRescheduleBy = repair?.pendingRescheduleBy ?: diagnostic?.pendingRescheduleBy
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Text(
                text = if (request.priceType == "QUOTE_REQUIRED") "Khảo sát & báo giá" else "Yêu cầu dịch vụ",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "Yêu cầu #${request.id.take(8).uppercase()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HcTrackingProgressBar(summary = summary)
            if (request.status == "BOOKED" && repair != null) {
                HcStatusBadge(status = repair.status, domain = StatusDomain.BOOKING)
            } else Text(
                when (request.status) {
                    "AWAITING_PROVIDER" -> stringResource(R.string.activity_waiting_provider)
                    "DIAGNOSTIC_BOOKED" -> stringResource(
                        if (diagnostic?.status in setOf("COMPLETED", "ACCEPTED")) R.string.activity_waiting_quote
                        else R.string.activity_survey_booked
                    )
                    "AWAITING_QUOTATION" -> stringResource(R.string.activity_waiting_quote)
                    "QUOTATION_SENT" -> stringResource(R.string.activity_quote_available)
                    "BOOKED" -> stringResource(R.string.activity_booked)
                    "CANCELLED" -> stringResource(R.string.activity_cancelled)
                    "EXPIRED" -> stringResource(R.string.activity_expired)
                    else -> stringResource(R.string.activity_processing)
                },
                style = MaterialTheme.typography.bodySmall
            )
            bookings.forEach { booking ->
                val label = when (booking.id) {
                    request.diagnosticBookingId -> stringResource(R.string.activity_survey)
                    request.repairBookingId -> stringResource(R.string.activity_repair)
                    else -> stringResource(R.string.activity_appointment)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenBooking(booking.id) }
                        .padding(vertical = HcSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                        formatLocalBookingTime(booking.preferredStart)?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    HcStatusBadge(status = booking.status, domain = StatusDomain.BOOKING)
                }
            }
            if (request.acceptedPricing != null) {
                Text("Báo giá đã được duyệt", style = MaterialTheme.typography.labelMedium)
            }
            request.payments?.let { payment ->
                Text("Chi phí đã ghi nhận · ${formatQuotationPrice(payment.expected)}",
                    style = MaterialTheme.typography.bodyMedium)
                Text("Đã thu · ${formatQuotationPrice(payment.collected)}", style = MaterialTheme.typography.bodySmall)
                if (payment.refunded > 0) {
                    Text("Đã hoàn · ${formatQuotationPrice(payment.refunded)}", style = MaterialTheme.typography.bodySmall)
                }
                Text("Còn phải trả · ${formatQuotationPrice(payment.outstanding)}",
                    style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            } ?: request.agreedFixedPrice?.let { price ->
                Text("Giá cố định · ${formatQuotationPrice(price)}", style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                val diagnosticHasArrived = diagnostic?.workUpdates?.any { it.kind.equals("ARRIVED", ignoreCase = true) } == true
                val canViewQuote = request.priceType == "QUOTE_REQUIRED" &&
                    request.status in setOf("QUOTATION_SENT", "QUOTATION_REJECTED", "BOOKED")
                val canCancelRequest = request.status !in setOf("BOOKED", "CANCELLED", "EXPIRED") &&
                    diagnostic?.status !in setOf("IN_PROGRESS", "COMPLETED", "ACCEPTED") &&
                    !diagnosticHasArrived
                if (canViewQuote) {
                    TextButton(onClick = onOpenQuotation) {
                        Text(
                            if (request.status == "BOOKED") "Xem lại báo giá"
                            else stringResource(R.string.activity_view_quote)
                        )
                    }
                }
                if (canCancelRequest) {
                    TextButton(onClick = onCancelRequest) { Text(stringResource(R.string.activity_cancel)) }
                }
            }
        }
    }
}

private val historicalBookingStatuses = setOf("COMPLETED", "ACCEPTED", "CANCELLED", "CUSTOMER_NO_SHOW", "CLOSED_UNRESOLVED")

internal fun isHistoricalJourney(requestStatus: String, repairStatus: String?): Boolean =
    requestStatus in setOf("CANCELLED", "EXPIRED") ||
        (requestStatus == "BOOKED" && repairStatus != null && repairStatus in historicalBookingStatuses)
