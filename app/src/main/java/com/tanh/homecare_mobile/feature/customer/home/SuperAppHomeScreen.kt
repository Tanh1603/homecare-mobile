package com.tanh.homecare_mobile.feature.customer.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.format.formatBookingServiceName
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.ui.components.HcBadgedIconButton
import com.tanh.homecare_mobile.ui.components.HcInlineRatingBadge
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcNetworkImage
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

private fun categoryIconForCode(code: String?): ImageVector {
    val upper = code.orEmpty().uppercase()
    return when {
        upper.contains("AC") || upper.contains("AIR") -> Icons.Default.AcUnit
        upper.contains("WASHER") || upper.contains("WASHING") -> Icons.Default.LocalLaundryService
        upper.contains("PURIFIER") || upper.contains("WATER") -> Icons.Default.WaterDrop
        upper.contains("FRIDGE") || upper.contains("REFRIGERATOR") -> Icons.Default.Kitchen
        upper.contains("ELECTRICAL") -> Icons.Default.ElectricalServices
        upper.contains("PLUMBING") -> Icons.Default.Plumbing
        else -> Icons.Default.Build
    }
}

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
    onNavigateToActivity: () -> Unit = { onQuickActionClick("activity") },
    onNavigateToAiAssistant: () -> Unit = {}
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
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
            val homeSidePadding = HcSpacing.md
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = HcSpacing.md, bottom = HcSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
            ) {
                item(key = "homecare-ai-entry-card") {
                    HomeCareAiEntryCard(
                        onClick = onNavigateToAiAssistant,
                        modifier = Modifier.padding(horizontal = homeSidePadding)
                    )
                }

                item(key = "service-categories-section") {
                    ServiceCategoriesSection(
                        categories = uiState.serviceCategories,
                        onShortcutClick = onNavigateToServices,
                        modifier = Modifier.padding(horizontal = homeSidePadding)
                    )
                }

                item(key = "featured-services-header") {
                    SectionHeaderRow(
                        title = "Dịch vụ nổi bật",
                        subtitle = null,
                        actionLabel = "Xem tất cả",
                        onActionClick = { onNavigateToServices(null) },
                        modifier = Modifier.padding(horizontal = homeSidePadding)
                    )
                }

                if (uiState.isLoading && uiState.featuredServices.isEmpty()) {
                    item(key = "services-loading") {
                        HcListSkeleton(
                            itemCount = 3,
                            itemHeight = 104.dp,
                            modifier = Modifier.padding(horizontal = homeSidePadding)
                        )
                    }
                } else if (uiState.featuredServices.isEmpty()) {
                    item(key = "services-empty") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = homeSidePadding),
                            shape = RoundedCornerShape(HcRadius.md),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(HcSpacing.md),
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
                            modifier = Modifier.padding(horizontal = homeSidePadding)
                        )
                    }
                }

                item(key = "products-shelf-header") {
                    Column(
                        modifier = Modifier.padding(top = HcSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = homeSidePadding))
                        SectionHeaderRow(
                            title = "Sản phẩm & linh kiện",
                            subtitle = null,
                            actionLabel = "Khám phá",
                            onActionClick = onNavigateToProductSearch,
                            modifier = Modifier.padding(horizontal = homeSidePadding)
                        )
                    }
                }

                if (uiState.products.isEmpty()) {
                    item(key = "products-empty-link") {
                        OutlinedButton(
                            onClick = onNavigateToProductSearch,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = homeSidePadding)
                                .heightIn(min = 48.dp)
                        ) {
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
                    val productRows = uiState.products.take(10).chunked(2)
                    items(
                        items = productRows,
                        key = { row -> "home-product-row-${row.first().id}" }
                    ) { rowProducts ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            rowProducts.forEach { product ->
                                ProductGridCard(
                                    product = product,
                                    onClick = { onNavigateToProductDetail(product.id) },
                                    onAddToCart = { onAddToCartClick(product) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            if (rowProducts.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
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
        shadowElevation = if (isCollapsed) HcElevation.card else HcElevation.none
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
                                color = scheme.onPrimary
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
        color = scheme.surface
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
            iconTint = scheme.onPrimary,
            badgeContainerColor = scheme.error,
            badgeContentColor = scheme.onError
        )
        HcBadgedIconButton(
            icon = Icons.Default.ShoppingCart,
            contentDescription = cartLabel,
            badgeCount = cartItemCount,
            onClick = onCartClick,
            iconTint = scheme.onPrimary,
            badgeContainerColor = scheme.error,
            badgeContentColor = scheme.onError
        )
    }
}

@Composable
private fun ServiceCategoriesSection(
    categories: List<ServiceCategoryDto>,
    onShortcutClick: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
    ) {
        SectionHeaderRow(
            title = "Dịch vụ",
            subtitle = null,
            actionLabel = "Xem tất cả",
            onActionClick = { onShortcutClick(null) }
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(HcRadius.lg),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HcSpacing.sm, vertical = HcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                if (categories.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        repeat(4) { idx ->
                            ShortcutItemCell(
                                label = if (idx == 3) "Tất cả" else "Dịch vụ",
                                icon = categoryIconForCode(null),
                                thumbnailUrl = null,
                                onClick = { onShortcutClick(null) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else if (categories.size <= 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        categories.forEach { category ->
                            CategoryShortcutTile(
                                category = category,
                                onClick = { onShortcutClick(category.code) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - categories.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else if (!expanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        categories.take(3).forEach { category ->
                            CategoryShortcutTile(
                                category = category,
                                onClick = { onShortcutClick(category.code) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ShortcutItemCell(
                            label = "Xem thêm",
                            icon = Icons.Default.GridView,
                            thumbnailUrl = null,
                            onClick = { expanded = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    val rows = categories.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                        rows.forEachIndexed { rowIndex, rowCategories ->
                            val isLastRow = rowIndex == rows.lastIndex
                            val showCollapseInLastRow = isLastRow && rowCategories.size < 4
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                            ) {
                                rowCategories.forEach { category ->
                                    CategoryShortcutTile(
                                        category = category,
                                        onClick = { onShortcutClick(category.code) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (showCollapseInLastRow) {
                                    ShortcutItemCell(
                                        label = "Thu gọn",
                                        icon = Icons.Default.ExpandLess,
                                        thumbnailUrl = null,
                                        onClick = { expanded = false },
                                        modifier = Modifier.weight(1f)
                                    )
                                    repeat(3 - rowCategories.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                } else if (rowCategories.size < 4) {
                                    repeat(4 - rowCategories.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        if (categories.size % 4 == 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                            ) {
                                ShortcutItemCell(
                                    label = "Thu gọn",
                                    icon = Icons.Default.ExpandLess,
                                    thumbnailUrl = null,
                                    onClick = { expanded = false },
                                    modifier = Modifier.weight(1f)
                                )
                                repeat(3) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryShortcutTile(
    category: ServiceCategoryDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedThumb = category.thumbnailUrl
        ?.takeIf { it.isNotBlank() }
        ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }
    ShortcutItemCell(
        label = category.name,
        icon = categoryIconForCode(category.code),
        thumbnailUrl = resolvedThumb,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun ShortcutItemCell(
    label: String,
    icon: ImageVector,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(HcRadius.md))
            .clickable(onClick = onClick)
            .padding(vertical = HcSpacing.xs, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(HcRadius.lg))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            if (!thumbnailUrl.isNullOrBlank()) {
                HcNetworkImage(
                    model = thumbnailUrl,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    compactFallback = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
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
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            modifier = Modifier.padding(HcSpacing.md),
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

                HcInlineRatingBadge(
                    ratingAvg = service.providerRatingAvg,
                    reviewCount = service.providerReviewCount,
                    scopeLabel = "Đánh giá đơn vị cung cấp"
                )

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
fun ProductGridCard(
    product: ProductDto,
    onClick: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedImageUrl = product.imageUrl
        ?.takeIf { it.isNotBlank() }
        ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }
    val hasStock = product.inStock && product.availableQty > 0

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(HcRadius.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.card)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
            ) {
                HcNetworkImage(
                    model = resolvedImageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (!hasStock) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .background(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(HcRadius.xs)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Hết hàng",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                } else if (product.hasWarranty) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .background(
                                color = MaterialTheme.hcSemanticColors.successContainer,
                                shape = RoundedCornerShape(HcRadius.xs)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "BH ${product.warrantyMonths} tháng",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.hcSemanticColors.success
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        text = if (hasStock) "SL: ${product.availableQty}" else "Hết hàng",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (hasStock) MaterialTheme.hcSemanticColors.success else MaterialTheme.colorScheme.error
                    )

                    HcInlineRatingBadge(
                        ratingAvg = product.ratingAvg,
                        reviewCount = product.reviewCount,
                        scopeLabel = "Đánh giá sản phẩm"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.formattedPrice,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).basicMarquee()
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (hasStock) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(
                                enabled = hasStock,
                                role = Role.Button,
                                onClick = onAddToCart
                            )
                            .semantics {
                                contentDescription = "Thêm ${product.name} vào giỏ"
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AddShoppingCart,
                                contentDescription = null,
                                tint = if (hasStock) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCareAiEntryCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Trợ lý HomeCare AI. Tìm dịch vụ, kiểm tra thiết bị và lịch bảo dưỡng."
            },
        shape = RoundedCornerShape(HcRadius.lg),
        color = scheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HcSpacing.base, vertical = HcSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Trợ lý HomeCare AI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tìm dịch vụ, kiểm tra thiết bị và lịch bảo dưỡng.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Hỏi trợ lý AI",
                tint = scheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
