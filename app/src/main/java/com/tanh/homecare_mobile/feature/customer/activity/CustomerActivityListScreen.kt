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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestDto
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcLightTextSecondary
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess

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
    var selectedTab by remember { mutableIntStateOf(0) }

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
                    text = { Text("Lịch đặt (${uiState.bookings.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Báo giá (${uiState.serviceRequests.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Đơn hàng (${uiState.orders.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
            }

            if (uiState.errorMessage != null && !uiState.isLoading && uiState.bookings.isEmpty() && uiState.orders.isEmpty() && uiState.serviceRequests.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(HcSpacing.base), contentAlignment = Alignment.Center) {
                    HcEmptyState(
                        icon = Icons.Default.Build,
                        title = "Không thể tải dữ liệu",
                        description = uiState.errorMessage ?: "Vui lòng kiểm tra kết nối mạng backend.",
                        actionLabel = "Thử tải lại",
                        onActionClick = { viewModel.loadAll() }
                    )
                }
            } else {
                val hasLoadedData = when (selectedTab) {
                    0 -> uiState.bookings.isNotEmpty()
                    1 -> uiState.serviceRequests.isNotEmpty()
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
                                bookings = uiState.bookings,
                                onNavigateToBookingDetail = onNavigateToBookingDetail
                            )
                            1 -> ServiceRequestsTabContent(
                                requests = uiState.serviceRequests,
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
    onNavigateToBookingDetail: (bookingId: String) -> Unit
) {
    if (bookings.isEmpty()) {
        HcEmptyState(
            icon = Icons.Default.Build,
            title = "Chưa có lịch đặt thợ nào",
            description = "Khi bạn đặt dịch vụ sửa chữa hoặc yêu cầu bảo hành 0 ₫, tiến độ thợ kỹ thuật sẽ hiển thị trực tiếp tại đây."
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            items(bookings, key = { it.id }) { bk ->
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
                                text = "Lịch đặt thợ #${bk.id.take(8)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            HcStatusBadge(status = bk.status, domain = com.tanh.homecare_mobile.ui.theme.StatusDomain.BOOKING)
                        }

                        Spacer(Modifier.height(HcSpacing.sm))

                        Text(
                            text = bk.serviceName ?: "Dịch vụ kỹ thuật",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(HcSpacing.xs))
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
                            Text("Đơn hàng #${ord.id.take(8)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            HcStatusBadge(status = ord.status, domain = com.tanh.homecare_mobile.ui.theme.StatusDomain.ORDER)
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
private fun ServiceRequestsTabContent(
    requests: List<ServiceRequestDto>,
    onOpenQuotation: (requestId: String) -> Unit,
    onCancelRequest: (requestId: String) -> Unit
) {
    if (requests.isEmpty()) {
        HcEmptyState(
            icon = Icons.Default.Build,
            title = "Chưa có yêu cầu báo giá nào",
            description = "Các yêu cầu sửa chữa cần khảo sát và báo giá sẽ hiển thị tại đây để bạn xem xét."
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            items(requests, key = { it.id }) { sr ->
                Card(
                    shape = RoundedCornerShape(HcRadius.md),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenQuotation(sr.id) }
                ) {
                    Column(
                        modifier = Modifier.padding(HcSpacing.base),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sr.serviceCategory,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            HcStatusBadge(status = sr.status)
                        }
                        Text(
                            text = "Loại: ${sr.priceType} · Lượt đổi đơn vị: ${sr.fallbackCount}/3",
                            fontSize = 12.sp,
                            color = HcLightTextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            Button(
                                onClick = { onOpenQuotation(sr.id) },
                                shape = RoundedCornerShape(HcRadius.sm),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Xem báo giá", fontSize = 12.sp)
                            }
                            if (sr.status !in listOf("BOOKED", "CANCELLED", "EXPIRED")) {
                                OutlinedButton(
                                    onClick = { onCancelRequest(sr.id) },
                                    shape = RoundedCornerShape(HcRadius.sm)
                                ) {
                                    Text("Hủy yêu cầu", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
