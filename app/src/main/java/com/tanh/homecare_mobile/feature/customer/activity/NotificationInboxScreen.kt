package com.tanh.homecare_mobile.feature.customer.activity

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class CustomerNotificationItem(
    val id: String,
    val type: String, // BOOKING, ORDER, WARRANTY, PROMO
    val title: String,
    val body: String,
    val timeAgo: String,
    val isRead: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationInboxScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sampleNotifications = listOf(
        CustomerNotificationItem(
            id = "notif-01",
            type = "WARRANTY",
            title = "Bảo hành tự kích hoạt thành công!",
            body = "Thiết bị 'Điều hòa Daikin Inverter' trong đơn hàng #ORD-8899 đã được kích hoạt bảo hành điện tử chính hãng 12 tháng (ORDER_AUTO_ACTIVATED).",
            timeAgo = "10 phút trước",
            isRead = false
        ),
        CustomerNotificationItem(
            id = "notif-02",
            type = "BOOKING",
            title = "Đã phân công thợ kỹ thuật",
            body = "Kỹ thuật viên Nguyễn Văn Bình đã nhận lịch bảo dưỡng điều hòa tại Nhà riêng Q7. Dự kiến có mặt lúc 14:00.",
            timeAgo = "1 giờ trước",
            isRead = false
        ),
        CustomerNotificationItem(
            id = "notif-03",
            type = "ORDER",
            title = "Thanh toán VNPAY thành công",
            body = "Đơn hàng #ORD-8899 đã được thanh toán thành công 370.000 ₫ qua cổng VNPAY.",
            timeAgo = "Hôm qua",
            isRead = true
        ),
        CustomerNotificationItem(
            id = "notif-04",
            type = "PROMO",
            title = "Ưu đãi bảo dưỡng định kỳ đầu mùa hè",
            body = "Giảm 20% gói vệ sinh điều hòa và kiểm tra lốc máy cho tất cả khách hàng HomeCare trong tuần này.",
            timeAgo = "3 ngày trước",
            isRead = true
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thông báo") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sampleNotifications, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!item.isRead) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    when (item.type) {
                                        "WARRANTY" -> Color(0xFFE8F5E9)
                                        "BOOKING" -> Color(0xFFE3F2FD)
                                        "ORDER" -> Color(0xFFFFF3E0)
                                        else -> Color(0xFFF3E5F5)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (item.type) {
                                    "WARRANTY" -> Icons.Default.Security
                                    "BOOKING" -> Icons.Default.Build
                                    "ORDER" -> Icons.Default.ShoppingBag
                                    else -> Icons.Default.CardGiftcard
                                },
                                contentDescription = null,
                                tint = when (item.type) {
                                    "WARRANTY" -> Color(0xFF2E7D32)
                                    "BOOKING" -> Color(0xFF1565C0)
                                    "ORDER" -> Color(0xFFE65100)
                                    else -> Color(0xFF7B1FA2)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    fontWeight = if (!item.isRead) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                if (!item.isRead) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.body,
                                fontSize = 12.sp,
                                color = Color.DarkGray,
                                lineHeight = 17.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = item.timeAgo,
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}
