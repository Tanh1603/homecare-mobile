package com.tanh.homecare_mobile.feature.customer.service_booking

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceCatalogScreen(
    viewModel: BookingViewModel,
    onBackClick: () -> Unit,
    onServiceSelected: (serviceId: String, providerId: String?) -> Unit,
    onProviderClick: (providerId: String) -> Unit,
    onServiceDetailClick: ((serviceId: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val catalogState by viewModel.catalogState.collectAsState()
    val selectedCategory = catalogState.selectedCategory

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dịch vụ sửa chữa & Bảo dưỡng") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "ALL") {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { viewModel.loadServices(null) },
                        label = { Text("Tất cả", fontSize = 12.sp) }
                    )
                }
                items(catalogState.categories, key = { it.code }) { category ->
                    val thumbUrl = category.thumbnailUrl
                        ?.takeIf { it.isNotBlank() }
                        ?.let {
                            resolveMediaUrl(
                                it,
                                com.tanh.homecare_mobile.BuildConfig.API_BASE_URL
                            )
                        }
                    FilterChip(
                        selected = selectedCategory == category.code,
                        onClick = { viewModel.loadServices(category.code) },
                        leadingIcon = thumbUrl?.let { url ->
                            {
                                AsyncImage(
                                    model = url,
                                    contentDescription = category.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                )
                            }
                        },
                        label = { Text(category.name, fontSize = 12.sp) }
                    )
                }
            }

            if (catalogState.categoriesError != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Không tải được danh mục dịch vụ",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = { viewModel.loadCategories() }) {
                        Text("Thử lại", fontSize = 12.sp)
                    }
                }
            }

            when {
                catalogState.isLoading -> {
                    HcListSkeleton(itemCount = 4, modifier = Modifier.fillMaxSize())
                }
                catalogState.services.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Không có dịch vụ nào trong danh mục này", color = Color.Gray)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(catalogState.services, key = { it.id }) { srv ->
                            Card(
                                onClick = {
                                    if (onServiceDetailClick != null) {
                                        onServiceDetailClick(srv.id)
                                    } else {
                                        onServiceSelected(srv.id, srv.providerId)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = srv.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.clickable {
                                                    onProviderClick(srv.providerId)
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.Storefront,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = srv.providerName ?: "Đơn vị cung cấp HomeCare",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        Text(
                                            text = srv.formattedPrice,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 15.sp
                                        )
                                    }

                                    if (!srv.description.isNullOrBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = srv.description,
                                            fontSize = 12.sp,
                                            color = Color.DarkGray,
                                            maxLines = 2
                                        )
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = Color.Gray
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "~${srv.estimatedDurationMinutes} phút",
                                                fontSize = 12.sp,
                                                color = Color.Gray
                                            )
                                        }

                                        Button(
                                            onClick = { onServiceSelected(srv.id, srv.providerId) },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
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
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}
