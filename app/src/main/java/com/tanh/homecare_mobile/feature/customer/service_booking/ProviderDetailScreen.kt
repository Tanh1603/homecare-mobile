package com.tanh.homecare_mobile.feature.customer.service_booking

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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.feature.customer.review.ReviewApiService
import com.tanh.homecare_mobile.feature.customer.review.ReviewDto
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.theme.HcStarGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderDetailScreen(
    providerId: String,
    repository: BookingRepository,
    onBackClick: () -> Unit,
    onServiceSelected: (serviceId: String, providerId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var provider by remember { mutableStateOf<ProviderDto?>(null) }
    var services by remember { mutableStateOf<List<ServiceOfferingDto>>(emptyList()) }
    var reviews by remember { mutableStateOf<List<ReviewDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(providerId) {
        isLoading = true
        val prvRes = repository.getProvider(providerId)
        val srvRes = repository.listServices()
        provider = prvRes.getOrNull()
        services = srvRes.getOrDefault(emptyList()).filter { it.providerId == providerId }
        try {
            val reviewApi = HomeCareApiClient.createService<ReviewApiService>()
            val revRes = reviewApi.listProviderReviews(providerId)
            if (revRes.isSuccessful) {
                reviews = revRes.body()?.data?.items ?: emptyList()
            }
        } catch (_: Exception) {}
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(provider?.name ?: "Thông tin Đơn vị cung cấp") },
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
        if (isLoading) {
            HcDetailSkeleton(modifier = Modifier.fillMaxSize().padding(paddingValues))
        } else if (provider == null) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("Không tìm thấy thông tin đơn vị cung cấp", color = Color.Gray)
            }
        } else {
            val prv = provider!!
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    // Header Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = prv.name.take(2).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = prv.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Default.Verified, contentDescription = "Đã xác thực", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = HcStarGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(text = "${prv.ratingAvg} / 5.0", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text(text = " • ${prv.city ?: "Toàn quốc"}", fontSize = 13.sp, color = Color.Gray)
                                    }
                                }
                            }

                            if (!prv.description.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Text(text = prv.description, fontSize = 13.sp, color = Color.DarkGray, lineHeight = 18.sp)
                            }
                        }
                    }
                }

                item {
                    Text("Dịch vụ cung cấp", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                if (services.isEmpty()) {
                    item {
                        Text("Đơn vị này hiện chưa niêm yết bảng giá dịch vụ.", fontSize = 13.sp, color = Color.Gray)
                    }
                } else {
                    items(services, key = { it.id }) { srv ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = srv.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(text = srv.formattedPrice, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                                }
                                Button(
                                    onClick = { onServiceSelected(srv.id, prv.id) },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (srv.priceType == "QUOTE_REQUIRED") "Yêu cầu báo giá" else "Đặt lịch ngay",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = if (reviews.isEmpty()) "Đánh giá từ khách hàng" else "Đánh giá từ khách hàng (${reviews.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                if (reviews.isEmpty()) {
                    item {
                        Text(
                            text = "Chưa có đánh giá nào cho đơn vị này.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(reviews, key = { it.id }) { rev ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        repeat(rev.rating.coerceIn(1, 5)) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = HcStarGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = rev.createdAt?.take(10) ?: "",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = rev.comment.ifBlank { "Đánh giá ${rev.rating}/5 sao" },
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
