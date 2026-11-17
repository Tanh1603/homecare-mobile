package com.tanh.homecare_mobile.feature.customer.commerce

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun VnpayPaymentResultScreen(
    orderId: String,
    isSuccess: Boolean,
    onFetchPaymentStatus: (suspend (String) -> String?)? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToAppliances: () -> Unit,
    onRetryPayment: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isVerifying by remember(orderId) { mutableStateOf(onFetchPaymentStatus != null && orderId != "ord-current") }
    var serverPaymentStatus by remember(orderId) { mutableStateOf<String?>(null) }

    LaunchedEffect(orderId, onFetchPaymentStatus) {
        if (onFetchPaymentStatus != null && orderId != "ord-current") {
            isVerifying = true
            repeat(5) { attempt ->
                val status = runCatching { onFetchPaymentStatus(orderId) }.getOrNull()
                if (status != null) {
                    serverPaymentStatus = status
                    if (status.equals("PAID", ignoreCase = true) || status.equals("FAILED", ignoreCase = true)) {
                        isVerifying = false
                        return@LaunchedEffect
                    }
                }
                if (attempt < 4) delay(2000L)
            }
            isVerifying = false
        }
    }

    val effectiveSuccess = when {
        serverPaymentStatus != null -> serverPaymentStatus.equals("PAID", ignoreCase = true)
        onFetchPaymentStatus != null && orderId != "ord-current" -> false
        else -> isSuccess
    }

    Scaffold(modifier = modifier) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isVerifying) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Đang xác nhận giao dịch từ máy chủ...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (effectiveSuccess) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F5E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Thành công",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Text(
                        text = "Thanh toán thành công!",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Mã đơn hàng: #$orderId",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )

                    Spacer(Modifier.height(24.dp))

                    // Card thông báo kích hoạt bảo hành tự động
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Bảo hành tự kích hoạt (ORDER_AUTO_ACTIVATED)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF1B5E20)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Các thiết bị mua trong đơn hàng này đã được tự động thêm vào mục Thiết bị trong nhà và kích hoạt bảo hành điện tử chính hãng.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF2E7D32),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(32.dp))

                    Button(
                        onClick = onNavigateToAppliances,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Devices, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Xem thiết bị & hồ sơ bảo hành")
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onNavigateToHome,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Về trang chủ")
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFEBEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Thất bại",
                            tint = Color(0xFFC62828),
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Text(
                        text = "Thanh toán chưa hoàn tất",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Giao dịch thanh toán đã bị hủy hoặc gặp sự cố từ cổng VNPAY. Đơn hàng #$orderId vẫn đang ở trạng thái Chờ thanh toán.",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(32.dp))

                    Button(
                        onClick = onRetryPayment,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Thử thanh toán lại")
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onNavigateToHome,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Về trang chủ")
                    }
                }
            }
            }
        }
    }
}
