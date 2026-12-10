package com.tanh.homecare_mobile.feature.customer.home

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import com.tanh.homecare_mobile.ui.components.HcBadgedIconButton
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcNetworkImage
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.StatusDomain
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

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
    listState: LazyListState = rememberLazyListState(),
    onNavigateToServiceSearch: () -> Unit = {},
    onNavigateToProductSearch: () -> Unit = {},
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
    var isHeaderCollapsed by rememberSaveable { mutableStateOf(false) }
    var previousIndex by rememberSaveable { mutableIntStateOf(0) }
    var previousOffset by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                if (index == 0 && offset <= 16) {
                    isHeaderCollapsed = false
                } else {
                    val scrollingDown = index > previousIndex ||
                        (index == previousIndex && offset > previousOffset + 12)
                    val scrollingUp = index < previousIndex ||
                        (index == previousIndex && offset < previousOffset - 12)
                    if (scrollingDown) {
                        isHeaderCollapsed = true
                    } else if (scrollingUp) {
                        isHeaderCollapsed = false
                    }
                }
                previousIndex = index
                previousOffset = offset
            }
    }

    LifecycleResumeEffect(viewModel) {
        val currentState = viewModel.uiState.value
        if (currentState.featuredServices.isNotEmpty() || currentState.products.isNotEmpty()) {
            viewModel.refresh()
        }
        onPauseOrDispose {}
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = HcSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.lg)
        ) {
            item(key = "home-emerald-header") {
                ServiceHomeTopBar(
                    cartItemCount = cartItemCount,
                    notificationCount = notificationCount,
                    onSearchClick = { onNavigateToServices(null) },
                    onCartClick = onNavigateToCart,
                    onNotificationsClick = onNavigateToNotifications
                )
            }

            item(key = "service-search-and-shortcuts") {
                ServiceQuickShortcutsRow(
                    onShortcutClick = onNavigateToServices,
                    modifier = Modifier.padding(horizontal = HcSpacing.base)
                )
            }
        ServiceHomeHeader(
            isCollapsed = isHeaderCollapsed,
            cartItemCount = cartItemCount,
            notificationCount = notificationCount,
            onSearchClick = onNavigateToServiceSearch,
            onCartClick = onNavigateToCart,
            onNotificationsClick = onNavigateToNotifications
        )

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = HcSpacing.base, bottom = HcSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.xl)
            ) {
                item(key = "service-search-and-shortcuts") {
                    ServiceQuickShortcutsRow(
                        onShortcutClick = onNavigateToServices,
                        modifier = Modifier.padding(horizontal = HcSpacing.base)
                    )
                }

                item(key = "active-booking-section") {
                    ActiveServiceStatusSection(
                        activeBookings = uiState.activeBookings,
                        activeBookingsError = uiState.activeBookingsError,
                        onRetry = { viewModel.refresh() },
                        onOpenBooking = onNavigateToBookingDetail,
                        onOpenActivity = onNavigateToActivity,
                        onBookService = { onNavigateToServices(null) },
                        modifier = Modifier.padding(horizontal = HcSpacing.base)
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
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { onNavigateToServices(null) },
                                    shape = RoundedCornerShape(HcRadius.md),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Mở danh mục dịch vụ", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.featuredServices.take(3),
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
                        modifier = Modifier.padding(top = HcSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = HcSpacing.base))
                        SectionHeaderRow(
                            title = "Sản phẩm & linh kiện",
                            subtitle = "Thiết bị thay thế và vật tư hỗ trợ lắp đặt",
                            actionLabel = "Khám phá",
                            onActionClick = onNavigateToProductSearch,
                            modifier = Modifier.padding(horizontal = HcSpacing.base)
                        )
                    }
                }

                if (uiState.products.isEmpty()) {
                    item(key = "products-empty-link") {
                        OutlinedButton(
                            onClick = onNavigateToSearch,
                            onClick = onNavigateToProductSearch,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HcSpacing.base)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Tìm kiếm sản phẩm & linh kiện", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Tìm kiếm sản phẩm & linh kiện",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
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

@Composable
private fun ServiceHomeTopBar(
private fun ServiceHomeHeader(
    isCollapsed: Boolean,
    cartItemCount: Int,
    notificationCount: Int,
    onSearchClick: () -> Unit,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.primary,
        shadowElevation = HcElevation.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HcSpacing.base, vertical = HcSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HomeCare",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNotificationsClick) {
                        BadgedBox(
                            badge = {
                                if (notificationCount > 0) {
                                    Badge(
                                        containerColor = scheme.error,
                                        contentColor = scheme.onError
                                    ) {
                                        Text(
                                            text = if (notificationCount > 99) "99+" else "$notificationCount",
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Thông báo",
                                tint = scheme.onPrimary
                            )
                        }
                    }
                    IconButton(onClick = onCartClick) {
                        BadgedBox(
                            badge = {
                                if (cartItemCount > 0) {
                                    Badge(
                                        containerColor = scheme.surface,
                                        contentColor = scheme.primary
                                    ) {
                                        Text(
                                            text = if (cartItemCount > 99) "99+" else "$cartItemCount",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Giỏ hàng",
                                tint = scheme.onPrimary
        color = scheme.surface,
        tonalElevation = if (isCollapsed) HcElevation.card else HcElevation.none
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AnimatedContent(
                targetState = isCollapsed,
                label = "CustomerHomeHeaderCollapse"
            ) { collapsed ->
                if (collapsed) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HcSpacing.base, vertical = HcSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        HomeSearchPill(
                            onClick = onSearchClick,
                            modifier = Modifier.weight(1f)
                        )
                        HomeHeaderActionIcons(
                            cartItemCount = cartItemCount,
                            notificationCount = notificationCount,
                            onCartClick = onCartClick,
                            onNotificationsClick = onNotificationsClick
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HcSpacing.base, vertical = HcSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "HomeCare",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.primary
                            )
                            HomeHeaderActionIcons(
                                cartItemCount = cartItemCount,
                                notificationCount = notificationCount,
                                onCartClick = onCartClick,
                                onNotificationsClick = onNotificationsClick
                            )
                        }
                        HomeSearchPill(
                            onClick = onSearchClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = HcSpacing.xs)
                        )
                    }
                }
            }
            HorizontalDivider(color = scheme.outlineVariant)
        }
    }
}

@Composable
private fun HomeSearchPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = scheme.surfaceVariant,
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HcSpacing.base, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = scheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Bạn cần dịch vụ gì?",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f).basicMarquee()
            )
        }
    }
}

@Composable
private fun HomeHeaderActionIcons(
    cartItemCount: Int,
    notificationCount: Int,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val notifLabel = if (notificationCount > 0) "Thông báo, $notificationCount chưa đọc" else "Thông báo"
    val cartLabel = if (cartItemCount > 0) "Giỏ hàng, $cartItemCount sản phẩm" else "Giỏ hàng"

    Row(verticalAlignment = Alignment.CenterVertically) {
        HcBadgedIconButton(
            icon = Icons.Default.Notifications,
            contentDescription = notifLabel,
            badgeCount = notificationCount,
            onClick = onNotificationsClick,
            iconTint = scheme.onSurface,
            badgeContainerColor = scheme.error,
            badgeContentColor = scheme.onError
        )
        HcBadgedIconButton(
            icon = Icons.Default.ShoppingCart,
            contentDescription = cartLabel,
            badgeCount = cartItemCount,
            onClick = onCartClick,
            iconTint = scheme.onSurface,
            badgeContainerColor = scheme.error,
            badgeContentColor = scheme.onError
        )
    }
}

@Composable
private fun ServiceQuickShortcutsRow(
    onShortcutClick: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
    ) {
        QUICK_SERVICE_SHORTCUTS.forEach { shortcut ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = HcSpacing.xs)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(HcRadius.md))
                    .clickable(onClick = onSearchClick),
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(HcRadius.md))
                    .clickable { onShortcutClick(shortcut.categoryHint) }
                    .padding(vertical = HcSpacing.xs, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(HcRadius.md))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = shortcut.icon,
                        contentDescription = null,
                        tint = scheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Tìm dịch vụ sửa chữa, bảo dưỡng...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceQuickShortcutsRow(
    onShortcutClick: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
    ) {
        QUICK_SERVICE_SHORTCUTS.forEach { shortcut ->
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 78.dp)
                    .clip(RoundedCornerShape(HcRadius.md))
                    .clickable { onShortcutClick(shortcut.categoryHint) },
                shape = RoundedCornerShape(HcRadius.md),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = shortcut.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = shortcut.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = shortcut.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth().basicMarquee()
                )
            }
        }
    }
}

@Composable
private fun ActiveServiceStatusSection(
    activeBookings: List<BookingDto>,
    activeBookingsError: String?,
    onRetry: () -> Unit,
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
            val needsCustomerAction = activeBooking.hasPendingExtraCostApproval ||
                activeBooking.status.equals("COMPLETED_PENDING_ACCEPTANCE", ignoreCase = true)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBooking(activeBooking.id) },
                shape = RoundedCornerShape(HcRadius.md),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                shape = RoundedCornerShape(HcRadius.lg),
                colors = CardDefaults.cardColors(
                    containerColor = if (needsCustomerAction) {
                        MaterialTheme.hcSemanticColors.warningContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none)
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
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = HcSpacing.sm)
                        )
                        HcStatusBadge(status = activeBooking.status, domain = StatusDomain.BOOKING)
                    }

                    if (needsCustomerAction) {
                        Text(
                            text = if (activeBooking.hasPendingExtraCostApproval) {
                                "Cần bạn xác nhận chi phí phát sinh"
                            } else {
                                "Kỹ thuật viên đã hoàn thành · Chờ bạn nghiệm thu"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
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
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = scheduleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = activeBooking.displayAddress,
                        style = MaterialTheme.typography.bodySmall,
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
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Chi tiết",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        } else if (activeBookingsError != null) {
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
                        text = "Không tải được trạng thái lịch dịch vụ hiện tại.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(HcRadius.md),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Thử lại", style = MaterialTheme.typography.labelLarge)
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
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onBookService,
                        shape = RoundedCornerShape(HcRadius.md),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Tìm dịch vụ đặt lịch", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Tìm dịch vụ đặt lịch",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.basicMarquee()
                        )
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
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TextButton(
            onClick = onActionClick,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.basicMarquee()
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
    val isQuoteRequired = service.isQuoteRequired
    val thumbUrl = service.thumbnailUrl
        ?.takeIf { it.isNotBlank() }
        ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none)
    ) {
        Row(
            modifier = Modifier.padding(HcSpacing.base),
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.md),
            verticalAlignment = Alignment.Top
        ) {
            HcNetworkImage(
                model = thumbUrl,
                contentDescription = service.name,
                compactFallback = true,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(HcRadius.md))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatBookingServiceName(service.category),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = HcSpacing.xs)
                    )

                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isQuoteRequired) MaterialTheme.hcSemanticColors.infoContainer else MaterialTheme.hcSemanticColors.successContainer,
                                shape = RoundedCornerShape(HcRadius.sm)
                            )
                            .padding(horizontal = HcSpacing.sm, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isQuoteRequired) "Khảo sát báo giá" else "Đặt trực tiếp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isQuoteRequired) MaterialTheme.hcSemanticColors.info else MaterialTheme.hcSemanticColors.success
                        )
                    }
                }

                Text(
                    text = service.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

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
                        style = MaterialTheme.typography.bodySmall,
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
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
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "~$duration phút",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
            .width(176.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.lg),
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
                    .height(112.dp)
            )
            Column(
                modifier = Modifier.padding(HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = product.formattedPrice,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(HcRadius.sm),
                        color = if (product.isAvailableInStock) {
                            MaterialTheme.hcSemanticColors.successContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = HcSpacing.xs)
                    ) {
                        Text(
                            text = product.formattedPrice,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = if (product.inStock) "Còn hàng" else "Hết hàng",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (product.inStock) MaterialTheme.hcSemanticColors.success else MaterialTheme.colorScheme.onErrorContainer
                            text = product.stockLabelVi,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (product.isAvailableInStock) {
                                MaterialTheme.hcSemanticColors.success
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onAddToCart,
                        enabled = product.isAvailableInStock,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.secondary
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
        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.card)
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
                if (!product.isAvailableInStock) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(HcSpacing.sm)
                            .background(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(HcRadius.xs)
                            )
                            .padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                    ) {
                        Text(
                            text = "Hết hàng",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                } else if (product.hasWarranty) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(HcSpacing.sm)
                            .background(
                                color = MaterialTheme.hcSemanticColors.successContainer,
                                shape = RoundedCornerShape(HcRadius.xs)
                            )
                            .padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                    ) {
                        Text(
                            text = "BH ${product.warrantyMonths} tháng",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.hcSemanticColors.success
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
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = product.merchantName?.takeIf { it.isNotBlank() } ?: "Cửa hàng đối tác",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = product.formattedPrice,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.formattedPrice,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                        text = product.stockLabelVi,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (product.isAvailableInStock) {
                            MaterialTheme.hcSemanticColors.success
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = HcSpacing.xs)
                    )
                    FilledTonalIconButton(
                        onClick = onAddToCart,
                        enabled = product.isAvailableInStock,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.secondary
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
