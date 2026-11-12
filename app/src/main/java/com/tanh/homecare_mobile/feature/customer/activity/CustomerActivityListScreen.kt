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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.ui.components.HcEmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerActivityListScreen(
    viewModel: CustomerActivityViewModel,
    onNavigateToBookingDetail: (bookingId: String) -> Unit,
    onNavigateToOrderReturn: (orderId: String, lineId: String) -> Unit,
    onNavigateToPayOrder: (orderId: String) -> Unit,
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
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Lịch đặt thợ (${uiState.bookings.size})", fontSize = 13.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Đơn mua hàng (${uiState.orders.size})", fontSize = 13.sp) }
                )
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (uiState.errorMessage != null && uiState.bookings.isEmpty() && uiState.orders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    HcEmptyState(
                        icon = Icons.Default.Build,
                        title = "Không thể tải dữ liệu",
                        description = uiState.errorMessage ?: "Vui lòng kiểm tra kết nối mạng backend.",
                        actionLabel = "Thử tải lại",
                        onActionClick = { viewModel.loadAll() }
                    )
                }
            } else {
                when (selectedTab) {
                    0 -> BookingsTabContent(
                        bookings = uiState.bookings,
                        onNavigateToBookingDetail = onNavigateToBookingDetail
                    )
                    1 -> OrdersTabContent(
                        orders = uiState.orders,
                        onNavigateToOrderReturn = onNavigateToOrderReturn,
                        onNavigateToPayOrder = onNavigateToPayOrder
                    )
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
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(bookings, key = { it.id }) { bk ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToBookingDetail(bk.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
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
                            Text(
                                text = bk.statusVi,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = bk.serviceName ?: "Dịch vụ kỹ thuật",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )

                        Spacer(Modifier.height(4.dp))
                        Text(text = bk.address, fontSize = 12.sp, color = Color.Gray, maxLines = 1)

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bk.isWarrantyClaim) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bảo hành chính hãng 0 ₫", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
    onNavigateToPayOrder: (orderId: String) -> Unit
) {
    if (orders.isEmpty()) {
        HcEmptyState(
            icon = Icons.Default.ShoppingBag,
            title = "Chưa có đơn mua hàng nào",
            description = "Lịch sử các đơn mua linh kiện, phụ tùng và máy móc trên HomeCare sẽ được lưu trữ và theo dõi tại đây."
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(orders, key = { it.id }) { ord ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Đơn hàng #${ord.id.take(8)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = if (ord.isPaid) "ĐÃ THANH TOÁN" else "CHỜ THANH TOÁN",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (ord.isPaid) Color(0xFF2E7D32) else Color(0xFFE65100)
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        ord.lines.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${line.quantity}x ${line.productName}",
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(text = line.formattedLineTotal, fontSize = 13.sp, fontWeight = FontWeight.Medium)

                                // Nút đổi trả nếu đơn đã thanh toán/hoàn tất
                                if (ord.isPaid) {
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { onNavigateToOrderReturn(ord.id, line.id) },
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Đổi/Trả", fontSize = 10.sp)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tổng tiền: ${ord.formattedTotalAmount}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                            if (ord.isPendingPayment) {
                                Button(
                                    onClick = { onNavigateToPayOrder(ord.id) },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Thanh toán VNPAY", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
