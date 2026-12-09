package com.tanh.homecare_mobile.feature.customer.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.format.formatBookingServiceName
import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcNetworkImage
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcBrandPrimary
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcNotificationBadge
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusInfo
import com.tanh.homecare_mobile.ui.theme.HcStatusInfoContainer
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccessContainer
import com.tanh.homecare_mobile.ui.theme.StatusDomain

private data class QuickServiceShortcut(
    val label: String,
    val categoryHint: String?,
    val icon: ImageVector
)

private val QUICK_SERVICE_SHORTCUTS = listOf(
    QuickServiceShortcut("Điều hòa", "AC", Icons.Default.AcUnit),
    QuickServiceShortcut("Máy giặt", "WASHER", Icons.Default.LocalLaundryService),
    QuickServiceShortcut("Lọc nước", "WATER_PURIFIER", Icons.Default.WaterDrop),
    QuickServiceShortcut("Sửa chữa khác", null, Icons.Default.Build)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAppHomeScreen(
    viewModel: SuperAppHomeViewModel,
    cartItemCount: Int = 0,
    notificationCount: Int = 0,
    onNavigateToSearch: () -> Unit = {},
    onNavigateToCart: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToProductDetail: (productId: String) -> Unit = {},
    onNavigateToServiceDetail: (serviceId: String) -> Unit = {},
    onQuickActionClick: (action: String) -> Unit = {},
    onAddToCartClick: (ProductDto) -> Unit = {},
    onNavigateToServices: (categoryHint: String?) -> Unit = { onQuickActionClick("services") },
    onNavigateToBookingDetail: (bookingId: String) -> Unit = { onQuickActionClick("activity") },
    onNavigateToActivity: () -> Unit = { onQuickActionClick("activity") }
) {
    val uiState by viewModel.uiState.collectAsState()

    LifecycleResumeEffect(viewModel) {
        val currentState = viewModel.uiState.value
        if (currentState.featuredServices.isNotEmpty() || currentState.products.isNotEmpty()) {
            viewModel.refresh()
        }
        onPauseOrDispose {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ServiceHomeHeader(
            cartItemCount = cartItemCount,
            notificationCount = notificationCount,
            onSearchServicesClick = { onNavigateToServices(null) },
            onCartClick = onNavigateToCart,
            onNotificationsClick = onNavigateToNotifications,
            onShortcutClick = onNavigateToServices
        )

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = HcSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.base)
            ) {
                item(key = "active-booking-section") {
                    ActiveServiceStatusSection(
                        activeBookings = uiState.activeBookings,
                        onOpenBooking = onNavigateToBookingDetail,
                        onOpenActivity = onNavigateToActivity,
                        onBookService = { onNavigateToServices(null) },
                        modifier = Modifier.padding(horizontal = HcSpacing.base, vertical = HcSpacing.xs)
                    )
                }

                item(key = "featured-services-header") {
                    SectionHeaderRow(
                        title = "Dịch vụ nổi bật",
                        subtitle = "Giá, thời lượng, đơn vị cung cấp và hình thức báo giá minh bạch",
                        actionLabel = "Xem tất cả",
                        onActionClick = { onNavigateToServices(null) },
                        modifier = Modifier.padding(horizontal = HcSpacing.base)
                    )
                }

                if (uiState.isLoading && uiState.featuredServices.isEmpty()) {
                    item(key = "services-loading") {
                        HcListSkeleton(
                            itemCount = 3,
                            itemHeight = 108.dp,
                            modifier = Modifier.padding(horizontal = HcSpacing.base)
                        )
                    }
                } else if (uiState.featuredServices.isEmpty()) {
                    item(key = "services-empty") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HcSpacing.base),
                            shape = RoundedCornerShape(HcRadius.md),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(HcSpacing.base),
                                verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                            ) {
                                Text(
                                    text = if (uiState.errorMessage != null) {
                                        "Chưa tải được danh sách dịch vụ nổi bật."
                                    } else {
                                        "Khám phá toàn bộ dịch vụ sửa chữa và bảo dưỡng tại nhà."
                                    },
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { onNavigateToServices(null) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Mở danh mục dịch vụ")
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.featuredServices.take(5),
                        key = { "service-${it.id}" }
                    ) { service ->
                        FeaturedServiceHomeCard(
                            service = service,
                            onClick = { onNavigateToServiceDetail(service.id) },
                            modifier = Modifier.padding(horizontal = HcSpacing.base)
                        )
                    }
                }

                item(key = "products-shelf-header") {
                    Column(
                        modifier = Modifier.padding(top = HcSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = HcSpacing.base))
                        SectionHeaderRow(
                            title = "Sản phẩm & linh kiện",
                            subtitle = "Thiết bị thay thế và vật tư hỗ trợ lắp đặt",
                            actionLabel = "Khám phá",
                            onActionClick = onNavigateToSearch,
                            modifier = Modifier.padding(horizontal = HcSpacing.base)
                        )
                    }
                }

                if (uiState.products.isEmpty()) {
                    item(key = "products-empty-link") {
                        OutlinedButton(
                            onClick = onNavigateToSearch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HcSpacing.base)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Tìm kiếm sản phẩm & linh kiện")
                        }
                    }
                } else {
                    item(key = "products-horizontal-shelf") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = HcSpacing.base),
                            horizontalArrangement = Arrangement.spacedBy(HcSpacing.md)
                        ) {
                            items(
                                items = uiState.products.take(8),
                                key = { "shelf-product-${it.id}" }
                            ) { product ->
                                CompactHomeProductCard(
                                    product = product,
                                    onClick = { onNavigateToProductDetail(product.id) },
                                    onAddToCart = { onAddToCartClick(product) }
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
private fun ServiceHomeHeader(
    cartItemCount: Int,
    notificationCount: Int,
    onSearchServicesClick: () -> Unit,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onShortcutClick: (String?) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HcSpacing.base, vertical = HcSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HomeCare",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Chăm sóc nhà cửa dễ dàng",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNotificationsClick) {
                        BadgedBox(
                            badge = {
                                if (notificationCount > 0) {
                                    Badge(containerColor = HcNotificationBadge) {
                                        Text(
                                            text = if (notificationCount > 99) "99+" else "$notificationCount",
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Thông báo",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(onClick = onCartClick) {
                        BadgedBox(
                            badge = {
                                if (cartItemCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text(
                                            text = if (cartItemCount > 99) "99+" else "$cartItemCount",
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Giỏ hàng",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(HcRadius.md))
                    .clickable(onClick = onSearchServicesClick),
                shape = RoundedCornerShape(HcRadius.md),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Tìm dịch vụ sửa chữa, bảo dưỡng...",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                QUICK_SERVICE_SHORTCUTS.forEach { shortcut ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp)
                            .clip(RoundedCornerShape(HcRadius.md))
                            .clickable { onShortcutClick(shortcut.categoryHint) },
                        shape = RoundedCornerShape(HcRadius.md),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = shortcut.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = shortcut.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 15.sp,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveServiceStatusSection(
    activeBookings: List<BookingDto>,
    onOpenBooking: (String) -> Unit,
    onOpenActivity: () -> Unit,
    onBookService: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBooking = activeBookings.firstOrNull()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
    ) {
        SectionHeaderRow(
            title = "Lịch dịch vụ của bạn",
            subtitle = null,
            actionLabel = "Xem hoạt động",
            onActionClick = onOpenActivity
        )

        if (activeBooking != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBooking(activeBooking.id) },
                shape = RoundedCornerShape(HcRadius.md),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.card)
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
                            text = formatBookingServiceName(activeBooking.serviceName, activeBooking.purpose),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = HcSpacing.sm)
                        )
                        HcStatusBadge(status = activeBooking.status, domain = StatusDomain.BOOKING)
                    }

                    val scheduleText = formatLocalBookingTime(activeBooking.preferredStart)
                    if (!scheduleText.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = scheduleText,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = activeBooking.displayAddress,
                        fontSize = 13.sp,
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
                            text = if (activeBookings.size > 1) {
                                "Còn ${activeBookings.size - 1} lịch khác đang xử lý"
                            } else {
                                "Nhấn để theo dõi tiến độ"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Chi tiết",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HcRadius.md),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                ) {
                    Text(
                        text = "Lịch hẹn đang xử lý sẽ xuất hiện ở đây, kèm trạng thái và hành động tiếp theo.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )
                    OutlinedButton(
                        onClick = onBookService,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Tìm dịch vụ đặt lịch")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String?,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = HcSpacing.sm)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
        }
        TextButton(
            onClick = onActionClick,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(
                text = actionLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun FeaturedServiceHomeCard(
    service: ServiceOfferingItemDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isQuoteRequired = service.effectivePrice == null
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(HcSpacing.base),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = HcSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatBookingServiceName(service.category),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = service.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            color = if (isQuoteRequired) HcStatusInfoContainer else HcStatusSuccessContainer,
                            shape = RoundedCornerShape(HcRadius.sm)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isQuoteRequired) "Khảo sát báo giá" else "Đặt trực tiếp",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isQuoteRequired) HcStatusInfo else HcStatusSuccess
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = service.providerName?.takeIf { it.isNotBlank() } ?: "Đơn vị đối tác HomeCare",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = service.formattedPrice,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                val duration = service.estimatedDurationMinutes
                if (duration != null && duration > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Khoảng $duration phút",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHomeProductCard(
    product: ProductDto,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    val resolvedUrl = product.imageUrl
        ?.takeIf { it.isNotBlank() }
        ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }

    Card(
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            HcNetworkImage(
                model = resolvedUrl,
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            )
            Column(
                modifier = Modifier.padding(HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = product.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.formattedPrice,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (product.inStock) "Còn hàng" else "Hết hàng",
                            fontSize = 12.sp,
                            color = if (product.inStock) HcStatusSuccess else MaterialTheme.colorScheme.error
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onAddToCart,
                        enabled = product.inStock,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddShoppingCart,
                            contentDescription = "Thêm ${product.name} vào giỏ",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductGridCard(
    product: ProductDto,
    onClick: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedImageUrl = product.imageUrl
        ?.takeIf { it.isNotBlank() }
        ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                HcNetworkImage(
                    model = resolvedImageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (!product.inStock) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(HcRadius.xs)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Hết hàng",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                } else if (product.hasWarranty) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(
                                color = HcStatusSuccessContainer,
                                shape = RoundedCornerShape(HcRadius.xs)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "BH ${product.warrantyMonths} tháng",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HcStatusSuccess
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = product.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = product.merchantName?.takeIf { it.isNotBlank() } ?: "Cửa hàng đối tác",
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.formattedPrice,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = HcBrandPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = onAddToCart,
                        enabled = product.inStock,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddShoppingCart,
                            contentDescription = "Thêm ${product.name} vào giỏ",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
