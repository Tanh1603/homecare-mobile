package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.feature.customer.review.RatingSummaryDto
import com.tanh.homecare_mobile.feature.customer.review.ReviewDto
import com.tanh.homecare_mobile.feature.customer.review.ReviewRepository
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcInlineRatingBadge
import com.tanh.homecare_mobile.ui.components.HcRatingSummaryCard
import com.tanh.homecare_mobile.ui.components.HcReviewItemCard
import com.tanh.homecare_mobile.ui.components.HcReviewsErrorCard
import com.tanh.homecare_mobile.ui.components.HcReviewsLoadingRow
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProviderDetailScreen(
    providerId: String,
    repository: BookingRepository,
    onBackClick: () -> Unit,
    onServiceSelected: (serviceId: String, providerId: String) -> Unit,
    onServiceDetailClick: ((serviceId: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reviewRepository = remember { ReviewRepository() }
    var provider by remember(providerId) { mutableStateOf<ProviderDto?>(null) }
    var services by remember(providerId) { mutableStateOf<List<ServiceOfferingDto>>(emptyList()) }
    var reviews by remember(providerId) { mutableStateOf<List<ReviewDto>>(emptyList()) }
    var reviewSummary by remember(providerId) { mutableStateOf<RatingSummaryDto?>(null) }
    var reviewsTotal by remember(providerId) { mutableIntStateOf(0) }
    var reviewsPage by remember(providerId) { mutableIntStateOf(1) }
    var hasMoreReviews by remember(providerId) { mutableStateOf(false) }
    var isReviewsLoading by remember(providerId) { mutableStateOf(true) }
    var isLoadingMoreReviews by remember(providerId) { mutableStateOf(false) }
    var reviewsError by remember(providerId) { mutableStateOf<String?>(null) }
    var reviewsRetryTick by remember(providerId) { mutableIntStateOf(0) }
    var isLoading by remember(providerId) { mutableStateOf(true) }
    var loadError by remember(providerId) { mutableStateOf<String?>(null) }
    var retryTick by remember(providerId) { mutableIntStateOf(0) }

    LaunchedEffect(providerId, retryTick) {
        isLoading = true
        loadError = null
        val prvRes = repository.getProvider(providerId)
        val srvRes = repository.listServicesForProvider(providerId)
        provider = prvRes.getOrNull()
        if (prvRes.isFailure) {
            loadError = prvRes.exceptionOrNull()?.message ?: "Không tải được thông tin đơn vị cung cấp"
        }
        services = srvRes.getOrDefault(emptyList()).filter { it.active && it.providerId == providerId }
        isLoading = false
    }

    LaunchedEffect(providerId, reviewsRetryTick, reviewsPage) {
        if (reviewsPage == 1) {
            isReviewsLoading = true
            reviewsError = null
            val summaryRes = reviewRepository.getProviderReviewSummary(providerId)
            summaryRes.onSuccess { reviewSummary = it }
            val pageRes = reviewRepository.listProviderReviews(providerId = providerId, page = 1, size = 10)
            pageRes.fold(
                onSuccess = { page ->
                    reviews = page.items
                    reviewsTotal = page.pagination?.totalItems?.toInt() ?: page.items.size
                    hasMoreReviews = (page.pagination?.page ?: 1) < (page.pagination?.totalPages ?: 1)
                },
                onFailure = { err ->
                    reviewsError = err.message ?: "Không tải được đánh giá."
                }
            )
            isReviewsLoading = false
        } else {
            isLoadingMoreReviews = true
            val pageRes = reviewRepository.listProviderReviews(providerId = providerId, page = reviewsPage, size = 10)
            pageRes.fold(
                onSuccess = { page ->
                    reviews = (reviews + page.items).distinctBy { it.id }
                    reviewsTotal = page.pagination?.totalItems?.toInt() ?: reviews.size
                    hasMoreReviews = (page.pagination?.page ?: reviewsPage) < (page.pagination?.totalPages ?: reviewsPage)
                },
                onFailure = { err ->
                    reviewsError = err.message ?: "Không tải thêm được đánh giá."
                }
            )
            isLoadingMoreReviews = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = provider?.name ?: "Thông tin Đơn vị cung cấp",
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
        modifier = modifier
    ) { paddingValues ->
        if (isLoading) {
            HcDetailSkeleton(modifier = Modifier.fillMaxSize().padding(paddingValues))
        } else if (provider == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = loadError ?: "Không tìm thấy thông tin đơn vị cung cấp",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { retryTick++ }) {
                    Text("Thử lại")
                }
            }
        } else {
            val prv = provider!!
            val coverResolved = prv.coverUrl?.takeIf { it.isNotBlank() }?.let {
                resolveMediaUrl(it, BuildConfig.API_BASE_URL)
            }
            val logoResolved = prv.logoUrl?.takeIf { it.isNotBlank() }?.let {
                resolveMediaUrl(it, BuildConfig.API_BASE_URL)
            }
            val bodyDescription = prv.detailedDescription?.takeIf { it.isNotBlank() }
                ?: prv.description?.takeIf { it.isNotBlank() }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(HcRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            if (coverResolved != null) {
                                AsyncImage(
                                    model = coverResolved,
                                    contentDescription = "Ảnh bìa ${prv.name}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                )
                            }
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (logoResolved != null) {
                                        AsyncImage(
                                            model = logoResolved,
                                            contentDescription = "Logo ${prv.name}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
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
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = prv.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (prv.identityVerified) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    Icons.Default.Verified,
                                                    contentDescription = "Đã xác minh định danh",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val displayAvg = reviewSummary?.ratingAvg ?: prv.ratingAvg
                                            val displayCount = reviewSummary?.reviewCount ?: prv.reviewCount
                                            HcInlineRatingBadge(
                                                ratingAvg = displayAvg,
                                                reviewCount = displayCount
                                            )
                                            Text(
                                                text = " • ${prv.city ?: "Toàn quốc"}",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (!prv.shortIntro.isNullOrBlank()) {
                                    Text(
                                        text = prv.shortIntro,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (!prv.publicPhone.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Phone,
                                            contentDescription = "Số điện thoại công khai",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = prv.publicPhone,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                if (prv.coverageAreas.isNotEmpty()) {
                                    val provinceCodes = prv.coverageAreas
                                        .filter { it.active }
                                        .map { it.locationCode }
                                        .distinct()
                                        .take(5)
                                    if (provinceCodes.isNotEmpty()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Khu vực phục vụ (${prv.coverageAreas.size} vùng): ${provinceCodes.joinToString(", ")}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (prv.identityVerified || prv.verifiedCategories.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (prv.identityVerified) {
                                            SuggestionChip(
                                                onClick = {},
                                                label = { Text("Đã xác minh định danh", fontSize = 12.sp) }
                                            )
                                        }
                                        prv.verifiedCategories.forEach { badge ->
                                            SuggestionChip(
                                                onClick = {},
                                                label = { Text("Đạt chuẩn: ${badge.name}", fontSize = 12.sp) }
                                            )
                                        }
                                    }
                                }

                                if (bodyDescription != null) {
                                    Text(
                                        text = bodyDescription,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Dịch vụ cung cấp", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                if (services.isEmpty()) {
                    item {
                        Text(
                            "Đơn vị này hiện chưa niêm yết dịch vụ khả dụng.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(services, key = { it.id }) { srv ->
                        Card(
                            onClick = {
                                if (onServiceDetailClick != null) {
                                    onServiceDetailClick(srv.id)
                                } else {
                                    onServiceSelected(srv.id, prv.id)
                                }
                            },
                            shape = RoundedCornerShape(HcRadius.lg),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = srv.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = srv.formattedPrice,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 13.sp
                                    )
                                }
                                Button(
                                    onClick = { onServiceSelected(srv.id, prv.id) },
                                    shape = RoundedCornerShape(HcRadius.md),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .widthIn(min = 112.dp)
                                        .heightIn(min = HcTouchTarget.minSize)
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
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
                }

                item {
                    val totalCount = reviewSummary?.reviewCount ?: reviewsTotal
                    Text(
                        text = if (totalCount > 0) "Đánh giá từ khách hàng ($totalCount)" else "Đánh giá từ khách hàng",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                reviewSummary?.let { summary ->
                    item(key = "provider-rating-summary") {
                        HcRatingSummaryCard(
                            summary = summary,
                            scopeLabel = "Đánh giá đơn vị cung cấp"
                        )
                    }
                }

                if (isReviewsLoading && reviews.isEmpty()) {
                    item(key = "provider-reviews-loading") {
                        HcReviewsLoadingRow()
                    }
                } else if (reviewsError != null && reviews.isEmpty()) {
                    item(key = "provider-reviews-error") {
                        HcReviewsErrorCard(
                            message = reviewsError ?: "Không tải được đánh giá.",
                            onRetry = {
                                reviewsPage = 1
                                reviewsRetryTick++
                            }
                        )
                    }
                } else if (reviews.isEmpty()) {
                    item(key = "provider-reviews-empty") {
                        Text(
                            text = "Chưa có đánh giá nào cho đơn vị này.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(reviews, key = { it.id }) { rev ->
                        HcReviewItemCard(
                            review = rev,
                            verifiedLabel = "Khách hàng đã sử dụng dịch vụ"
                        )
                    }
                    if (hasMoreReviews) {
                        item(key = "provider-reviews-load-more") {
                            OutlinedButton(
                                onClick = { if (!isLoadingMoreReviews) reviewsPage++ },
                                enabled = !isLoadingMoreReviews,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isLoadingMoreReviews) "Đang tải thêm..." else "Xem thêm đánh giá")
                            }
                        }
                    }
                }
            }
        }
    }
}
