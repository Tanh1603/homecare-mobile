package com.tanh.homecare_mobile.feature.customer.activity

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.res.stringResource
import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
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
import com.tanh.homecare_mobile.ui.theme.HcLightTextSecondary
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess
import com.tanh.homecare_mobile.ui.theme.StatusDomain

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerActivityListScreen(
    viewModel: CustomerActivityViewModel,
    onNavigateToBookingDetail: (bookingId: String) -> Unit,
    onNavigateToOrderReturn: (orderId: String, lineId: String) -> Unit,
    onNavigateToPayOrder: (orderId: String) -> Unit,
    onNavigateToQuotationReview: (requestId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hoạt động & Lịch sử") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.activity_bookings), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.activity_orders), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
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
                val hasLoadedData = when (selectedTab) {
                    0 -> uiState.bookings.isNotEmpty() || uiState.serviceRequests.isNotEmpty()
                    else -> uiState.orders.isNotEmpty()
                }
                PullToRefreshBox(
                    isRefreshing = uiState.isLoading && hasLoadedData,
                    onRefresh = { viewModel.loadAll() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.isLoading && !hasLoadedData) {
                        HcListSkeleton(itemCount = 4, itemHeight = 110.dp)
                    } else {
                        when (selectedTab) {
                            0 -> BookingsTabContent(
                                bookings = standaloneBookings,
                                requests = uiState.serviceRequests,
                                bookingsById = bookingsById,
                                onNavigateToBookingDetail = onNavigateToBookingDetail,
                                onOpenQuotation = onNavigateToQuotationReview,
                                onCancelRequest = { viewModel.cancelServiceRequest(it) }
                            )
                            else -> OrdersTabContent(
                                orders = uiState.orders,
                                onNavigateToOrderReturn = onNavigateToOrderReturn,
                                onNavigateToPayOrder = onNavigateToPayOrder,
                                onCancelOrder = { viewModel.cancelOrder(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingsTabContent(
    bookings: List<BookingDto>,
    requests: List<ServiceRequestDto>,
    bookingsById: Map<String, BookingDto>,
    onOpenQuotation: (String) -> Unit,
    onCancelRequest: (String) -> Unit,
    onNavigateToBookingDetail: (bookingId: String) -> Unit
) {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    val historicalRequests = requests.filter { request ->
        isHistoricalJourney(request.status, request.repairBookingId?.let(bookingsById::get)?.status)
    }
    val historicalBookings = bookings.filter { it.status in historicalBookingStatuses }
    val visibleRequests = if (showHistory) historicalRequests else requests - historicalRequests.toSet()
    val visibleBookings = if (showHistory) historicalBookings else bookings - historicalBookings.toSet()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(HcSpacing.base),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                FilterChip(
                    selected = !showHistory,
                    onClick = { showHistory = false },
                    label = { Text("Đang xử lý · ${requests.size + bookings.size - historicalRequests.size - historicalBookings.size}") }
                )
                FilterChip(
                    selected = showHistory,
                    onClick = { showHistory = true },
                    label = { Text("Lịch sử · ${historicalRequests.size + historicalBookings.size}") }
                )
            }
        }
        if (visibleBookings.isEmpty() && visibleRequests.isEmpty()) {
            item {
                HcEmptyState(
                    icon = Icons.Default.Build,
                    title = if (showHistory) "Chưa có lịch sử dịch vụ" else "Không có dịch vụ đang xử lý",
                    description = ""
                )
            }
        }
            items(visibleRequests, key = { "request-${it.id}" }) { request ->
                ServiceRequestCard(
                    request = request,
                    bookings = listOfNotNull(request.diagnosticBookingId, request.repairBookingId)
                        .distinct().mapNotNull(bookingsById::get),
                    onOpenBooking = onNavigateToBookingDetail,
                    onOpenQuotation = { onOpenQuotation(request.id) },
                    onCancelRequest = { onCancelRequest(request.id) }
                )
            }
            items(visibleBookings, key = { "booking-${it.id}" }) { bk ->
                Card(
                    shape = RoundedCornerShape(HcRadius.md),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToBookingDetail(bk.id) }
                ) {
                    Column(modifier = Modifier.padding(HcSpacing.base)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bk.serviceName ?: stringResource(R.string.activity_technical_service),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            HcStatusBadge(status = bk.status, domain = StatusDomain.BOOKING)
                        }

                        Spacer(Modifier.height(HcSpacing.sm))

                        Text(
                            text = bk.displayAddress,
                            fontSize = 12.sp,
                            color = HcLightTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(HcSpacing.md))
                        HorizontalDivider()
                        Spacer(Modifier.height(HcSpacing.md))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bk.isWarrantyClaim) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = HcStatusSuccess, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bảo hành chính hãng 0 ₫", color = HcStatusSuccess, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            } else {
                                Text("Chi phí: ${bk.formattedPrice}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                            }

                            Text("Chi tiết →", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
    }
}

@Composable
private fun OrdersTabContent(
    orders: List<OrderResponse>,
    onNavigateToOrderReturn: (orderId: String, lineId: String) -> Unit,
    onNavigateToPayOrder: (orderId: String) -> Unit,
    onCancelOrder: (orderId: String) -> Unit
) {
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
                    onCancelOrder(id)
                }) {
                    Text("Hủy đơn hàng", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderIdToCancel = null }) {
                    Text("Đóng")
                }
            }
        )
    }
    if (orders.isEmpty()) {
        HcEmptyState(
            icon = Icons.Default.ShoppingBag,
            title = "Chưa có đơn mua hàng nào",
            description = "Lịch sử các đơn mua linh kiện, phụ tùng và máy móc trên HomeCare sẽ được lưu trữ và theo dõi tại đây."
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            items(orders, key = { it.id }) { ord ->
                Card(
                    shape = RoundedCornerShape(HcRadius.md),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(HcSpacing.base)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.activity_orders), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            HcStatusBadge(status = ord.status, domain = StatusDomain.ORDER)
                        }

                        Spacer(Modifier.height(HcSpacing.sm))

                        ord.lines.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${line.quantity}x ${line.productName}",
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(HcSpacing.sm))
                                Text(text = line.formattedLineTotal, fontSize = 13.sp, fontWeight = FontWeight.Medium)

                                if (ord.status == "DELIVERED" && ord.isPaid) {
                                    Spacer(Modifier.width(HcSpacing.sm))
                                    OutlinedButton(
                                        onClick = { onNavigateToOrderReturn(ord.id, line.id) },
                                        shape = RoundedCornerShape(HcRadius.sm)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hoàn tiền", fontSize = 11.sp)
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
                            Text("Tổng tiền: ${ord.formattedTotalAmount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                            if (ord.isPendingPayment) {
                                Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                                    if (ord.isCancellableUnpaid) {
                                        OutlinedButton(
                                            onClick = { orderIdToCancel = ord.id },
                                            shape = RoundedCornerShape(HcRadius.sm)
                                        ) {
                                            Text("Hủy đơn", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    Button(
                                        onClick = { onNavigateToPayOrder(ord.id) },
                                        shape = RoundedCornerShape(HcRadius.sm)
                                    ) {
                                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Thanh toán VNPAY", fontSize = 12.sp)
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
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(HcRadius.md)) {
        Column(
            modifier = Modifier.padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Yêu cầu #${request.id.take(8).uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
