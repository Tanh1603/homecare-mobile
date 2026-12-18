package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.core.network.ErrorCodeMapper
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcInlineRatingBadge
import com.tanh.homecare_mobile.ui.components.HcNetworkImage
import com.tanh.homecare_mobile.ui.components.HcNoImagePlaceholder
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceDetailScreen(
    serviceId: String,
    repository: BookingRepository,
    onBackClick: () -> Unit,
    onProviderClick: (providerId: String) -> Unit,
    onBookService: (serviceId: String, providerId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var service by remember { mutableStateOf<ServiceOfferingDto?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(serviceId, retryTick) {
        isLoading = true
        errorMessage = null
        repository.getService(serviceId).fold(
            onSuccess = { dto -> service = dto },
            onFailure = { err ->
                errorMessage = ErrorCodeMapper.toUserMessage(
                    err,
                    "Không tải được chi tiết dịch vụ. Vui lòng thử lại."
                )
            }
        )
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = service?.name ?: "Chi tiết dịch vụ",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        bottomBar = {
            val srv = service
            if (srv != null) {
                Surface(tonalElevation = 3.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (srv.priceType == "QUOTE_REQUIRED") "Khảo sát & Báo giá" else "Giá dịch vụ niêm yết",
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = srv.formattedPrice,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = { onBookService(srv.id, srv.providerId) },
                            enabled = srv.active,
                            shape = RoundedCornerShape(HcRadius.md),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .widthIn(min = 128.dp)
                                .heightIn(min = HcTouchTarget.minSize)
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Đặt lịch",
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { paddingValues ->
        if (isLoading) {
            HcDetailSkeleton(modifier = Modifier.fillMaxSize().padding(paddingValues))
        } else if (service == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = errorMessage ?: "Dịch vụ không tồn tại hoặc tạm ngưng.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { retryTick++ }) {
                    Text("Thử lại")
                }
            }
        } else {
            val srv = service!!
            val galleryUrls = buildList {
                srv.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                srv.galleryMedia.sortedBy { it.displayOrder }.forEach { item ->
                    item.url?.takeIf { it.isNotBlank() && it != srv.thumbnailUrl }?.let { add(it) }
                }
            }.map { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (galleryUrls.size == 1) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(216.dp)
                                .clip(RoundedCornerShape(HcRadius.md))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            HcNetworkImage(
                                model = galleryUrls.first(),
                                contentDescription = "Hình ảnh ${srv.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else if (galleryUrls.size > 1) {
                    item {
                        val pagerState = rememberPagerState(pageCount = { galleryUrls.size })
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(216.dp)
                                .clip(RoundedCornerShape(HcRadius.md))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                HcNetworkImage(
                                    model = galleryUrls[page],
                                    contentDescription = "Hình ảnh ${srv.name}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(HcRadius.md))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${galleryUrls.size}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else {
                    item {
                        HcNoImagePlaceholder(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(216.dp)
                                .clip(RoundedCornerShape(HcRadius.md))
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(HcRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(HcSpacing.base),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            Text(
                                text = srv.categoryVi,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = srv.name,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onProviderClick(srv.providerId) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = srv.providerName ?: "Đơn vị cung cấp HomeCare",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            HcInlineRatingBadge(
                                ratingAvg = srv.providerRatingAvg,
                                reviewCount = srv.providerReviewCount,
                                scopeLabel = "Đánh giá đơn vị cung cấp"
                            )
                            if (!srv.shortDescription.isNullOrBlank()) {
                                Text(
                                    text = srv.shortDescription,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (!srv.description.isNullOrBlank()) {
                                Text(
                                    text = srv.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(HcRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(HcSpacing.base),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            Text("Chi phí, Thời lượng & Bảo hành", style = MaterialTheme.typography.titleMedium)
                            if (srv.priceType == "QUOTE_REQUIRED") {
                                Text(
                                    text = "Dịch vụ cần khảo sát trực tiếp và báo giá chi tiết trước khi sửa chữa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val fee = srv.inspectionFee ?: 0L
                                val policyNote = when (srv.inspectionFeePolicy) {
                                    "CREDIT_FULL" -> " (được khấu trừ 100% vào hóa đơn nếu đồng ý báo giá)"
                                    "NON_CREDITABLE" -> " (phí khảo sát độc lập, không khấu trừ)"
                                    else -> " (miễn phí khảo sát)"
                                }
                                Text(
                                    text = if (fee > 0) {
                                        "Phí khảo sát: ${String.format(Locale.GERMANY, "%,d ₫", fee)}$policyNote"
                                    } else {
                                        "Phí khảo sát: Miễn phí"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = "Giá trọn gói: ${srv.formattedPrice}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Thời lượng thực hiện tham khảo: ~${srv.estimatedDurationMinutes} phút",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Bảo hành tay nghề: ${srv.workmanshipDurationDays} ngày",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (!srv.includedWork.isNullOrBlank() || !srv.excludedWork.isNullOrBlank() || !srv.preparationNotes.isNullOrBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HcRadius.md),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(HcSpacing.base),
                                verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
                            ) {
                                Text("Phạm vi công việc & Lưu ý", style = MaterialTheme.typography.titleMedium)
                                if (!srv.includedWork.isNullOrBlank()) {
                                    ServiceScopeGroup(
                                        icon = Icons.Default.CheckCircle,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        title = "Bao gồm",
                                        body = srv.includedWork
                                    )
                                }
                                if (!srv.excludedWork.isNullOrBlank()) {
                                    ServiceScopeGroup(
                                        icon = Icons.Default.Close,
                                        tint = MaterialTheme.colorScheme.error,
                                        title = "Không bao gồm",
                                        body = srv.excludedWork
                                    )
                                }
                                if (!srv.preparationNotes.isNullOrBlank()) {
                                    ServiceScopeGroup(
                                        icon = Icons.Default.Info,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        title = "Khách hàng cần chuẩn bị",
                                        body = srv.preparationNotes
                                    )
                                }
                            }
                        }
                    }
                }

                if (srv.attributeDetails.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HcRadius.lg),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Thông số chuyên môn", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                srv.attributeDetails.forEach { attr ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = attr.label,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = attr.displayValue,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val compat = srv.deviceCompatibility
                if (srv.compatibilityMode != "NOT_APPLICABLE" && compat != null &&
                    (compat.supportedDeviceTypes.isNotEmpty() || compat.supportedBrands.isNotEmpty())
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HcRadius.lg),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Thiết bị phù hợp", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                if (compat.supportedDeviceTypes.isNotEmpty()) {
                                    Text(
                                        text = "Loại thiết bị: " + compat.supportedDeviceTypes.joinToString(", ") { typeCode ->
                                            when (typeCode.uppercase()) {
                                                "AIR_CONDITIONER" -> "Máy lạnh / Điều hòa"
                                                "WASHING_MACHINE" -> "Máy giặt"
                                                "REFRIGERATOR" -> "Tủ lạnh"
                                                "WATER_HEATER" -> "Bình nóng lạnh"
                                                "WATER_PURIFIER" -> "Máy lọc nước"
                                                "ELECTRICAL" -> "Điện dân dụng"
                                                "PLUMBING" -> "Ống nước"
                                                else -> typeCode
                                            }
                                        },
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (compat.supportedBrands.isNotEmpty()) {
                                    Text(
                                        text = "Hãng hỗ trợ: ${compat.supportedBrands.joinToString(", ")}",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (compat.attributeRules.isNotEmpty()) {
                                    Text(
                                        text = "Có ${compat.attributeRules.size} điều kiện đối chiếu thông số kỹ thuật khi chọn thiết bị.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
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

@Composable
private fun ServiceScopeGroup(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
