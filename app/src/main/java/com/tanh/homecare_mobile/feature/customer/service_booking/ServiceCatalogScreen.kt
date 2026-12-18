package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.components.HcCatalogCardSurface
import com.tanh.homecare_mobile.ui.components.HcCatalogPriceText
import com.tanh.homecare_mobile.ui.components.HcInlineRatingBadge
import com.tanh.homecare_mobile.ui.components.HcNetworkImage
import com.tanh.homecare_mobile.ui.components.HcSemanticPill
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.format.formatBookingServiceName
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.ui.components.HcAdaptiveButtonRow
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.components.HcSingleLineText
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

enum class CatalogPresentation { Tab, Standalone, Search }

private val SORT_OPTIONS = listOf(
    "rating" to "Đánh giá cao",
    "price_asc" to "Giá thấp → cao",
    "price_desc" to "Giá cao → thấp",
    "newest" to "Mới nhất"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ServiceCatalogScreen(
    viewModel: BookingViewModel,
    onBackClick: () -> Unit,
    onServiceSelected: (serviceId: String, providerId: String?) -> Unit,
    onProviderClick: (providerId: String) -> Unit,
    onServiceDetailClick: ((serviceId: String) -> Unit)? = null,
    presentation: CatalogPresentation = CatalogPresentation.Standalone,
    listState: LazyListState = rememberLazyListState(),
    recentSearchStore: RecentServiceSearchStore? = null,
    recentSearchSubject: String = "",
    modifier: Modifier = Modifier
) {
    val catalogState by viewModel.catalogState.collectAsState()
    val selectedCategory = catalogState.selectedCategory
    var showFilterSheet by remember { mutableStateOf(false) }
    var didRequestInitialFocus by rememberSaveable { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val recentSearches by remember(recentSearchStore, recentSearchSubject) {
        recentSearchStore?.observe(recentSearchSubject) ?: flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    LaunchedEffect(presentation) {
        if (presentation == CatalogPresentation.Search && !didRequestInitialFocus) {
            searchFocusRequester.requestFocus()
            keyboardController?.show()
            didRequestInitialFocus = true
        }
    }

    LaunchedEffect(
        listState,
        catalogState.hasMore,
        catalogState.isLoading,
        catalogState.isLoadingMore,
        catalogState.loadMoreError
    ) {
        if (!catalogState.hasMore ||
            catalogState.isLoading ||
            catalogState.isLoadingMore ||
            catalogState.loadMoreError != null
        ) {
            return@LaunchedEffect
        }
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible to layout.totalItemsCount
        }.collect { (lastVisible, totalCount) ->
            if (totalCount > 0 && lastVisible >= totalCount - 4) {
                viewModel.loadNextPage()
            }
        }
    }

    val activeFilterCount = listOfNotNull(
        catalogState.priceType,
        catalogState.minPrice,
        catalogState.maxPrice,
        catalogState.provinceCode,
        catalogState.minRating
    ).size + catalogState.attributeFilters.size + if (catalogState.sort != "rating") 1 else 0

    val showSearchSuggestions = presentation == CatalogPresentation.Search &&
        catalogState.searchQuery.isBlank() &&
        catalogState.selectedCategory == null &&
        activeFilterCount == 0

    val recordCurrentSearchQuery: () -> Unit = {
        if (presentation == CatalogPresentation.Search && recentSearchStore != null) {
            val trimmed = catalogState.searchQuery.trim()
            if (trimmed.isNotEmpty()) {
                coroutineScope.launch { recentSearchStore.record(recentSearchSubject, trimmed) }
            }
        }
    }

    Scaffold(
        contentWindowInsets = if (presentation == CatalogPresentation.Tab) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (presentation == CatalogPresentation.Standalone) {
                TopAppBar(
                    title = { Text("Dịch vụ sửa chữa & Bảo dưỡng") },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                        }
                    },
                    colors = hcPrimaryTopAppBarColors()
                )
            }
        },
        modifier = modifier
    ) { paddingValues ->
        val scheme = MaterialTheme.colorScheme
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(if (showSearchSuggestions) scheme.surface else scheme.background)
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(if (showSearchSuggestions) 0.dp else HcSpacing.md)
        ) {
            item(key = "catalog-search-band") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.primary)
                        .padding(start = HcSpacing.base, end = HcSpacing.base, top = HcSpacing.sm, bottom = HcSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (presentation == CatalogPresentation.Search) {
                            IconButton(
                                onClick = {
                                    keyboardController?.hide()
                                    onBackClick()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Quay lại",
                                    tint = scheme.onPrimary
                                )
                            }
                        }
                        OutlinedTextField(
                            value = catalogState.searchQuery,
                            onValueChange = { viewModel.updateSearchQuery(it) },
                            placeholder = {
                                Text(
                                    text = "Tìm dịch vụ...",
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = scheme.secondary
                                )
                            },
                            trailingIcon = {
                                if (catalogState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.updateSearchQuery("", debounced = false) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Xóa từ khóa")
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboardController?.hide()
                                    recordCurrentSearchQuery()
                                    viewModel.updateSearchQuery(catalogState.searchQuery, debounced = false)
                                }
                            ),
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = scheme.surface,
                                unfocusedContainerColor = scheme.surface,
                                focusedBorderColor = scheme.surface,
                                unfocusedBorderColor = scheme.surface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (presentation == CatalogPresentation.Search) {
                                        Modifier.focusRequester(searchFocusRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                        )

                        if (presentation != CatalogPresentation.Search || !showSearchSuggestions) {
                            val hasActiveFilters = activeFilterCount > 0
                            Button(
                                onClick = { showFilterSheet = true },
                                shape = RoundedCornerShape(HcRadius.md),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (hasActiveFilters) scheme.primaryContainer else scheme.surface,
                                    contentColor = if (hasActiveFilters) scheme.onPrimaryContainer else scheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 52.dp)
                            ) {
                                Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (activeFilterCount > 0) "Lọc ($activeFilterCount)" else "Lọc",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                }
            }

            if (!showSearchSuggestions) {
                item(key = "catalog-categories-band") {
                Surface(color = scheme.surface) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val chipColors = FilterChipDefaults.filterChipColors(
                            containerColor = scheme.surface,
                            selectedContainerColor = scheme.primaryContainer,
                            selectedLabelColor = scheme.onPrimaryContainer
                        )
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HcSpacing.base, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            item(key = "ALL") {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { viewModel.loadServices(null) },
                                    shape = CircleShape,
                                    colors = chipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selectedCategory == null,
                                        borderColor = scheme.outlineVariant,
                                        selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                                    ),
                                    label = {
                                        Text(
                                            text = "Tất cả",
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.basicMarquee()
                                        )
                                    }
                                )
                            }
                            items(catalogState.categories, key = { it.code }) { category ->
                                val thumbUrl = category.thumbnailUrl
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }
                                FilterChip(
                                    selected = selectedCategory == category.code,
                                    onClick = { viewModel.loadServices(category.code) },
                                    shape = CircleShape,
                                    colors = chipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selectedCategory == category.code,
                                        borderColor = scheme.outlineVariant,
                                        selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                                    ),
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
                                    label = {
                                        Text(
                                            text = category.name,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.basicMarquee()
                                        )
                                    }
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
                                    color = scheme.error
                                )
                                TextButton(onClick = { viewModel.loadCategories() }) {
                                    Text("Thử lại", fontSize = 12.sp)
                                }
                            }
                        }

                        HorizontalDivider(color = scheme.outlineVariant)
                    }
                }
            }
            }

            if (showSearchSuggestions) {
                item(key = "search-recent-queries") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(scheme.surface)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tìm kiếm gần đây",
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface
                            )
                            if (recentSearches.isNotEmpty() && recentSearchStore != null) {
                                TextButton(
                                    onClick = {
                                        coroutineScope.launch { recentSearchStore.clear(recentSearchSubject) }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Xóa tất cả", color = scheme.secondary)
                                }
                            }
                        }

                        if (recentSearches.isEmpty()) {
                            Text(
                                text = "Chưa có từ khóa tìm kiếm gần đây.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        } else {
                            recentSearches.forEach { term ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            keyboardController?.hide()
                                            coroutineScope.launch {
                                                recentSearchStore?.record(recentSearchSubject, term)
                                            }
                                            viewModel.updateSearchQuery(term, debounced = false)
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = term,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.weight(1f).basicMarquee()
                                    )
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                recentSearchStore?.remove(recentSearchSubject, term)
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Xóa $term",
                                            tint = scheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            color = scheme.outlineVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                item(key = "search-explore-categories") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(scheme.surface)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Khám phá dịch vụ",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface
                        )
                        when {
                            catalogState.categoriesLoading && catalogState.categories.isEmpty() -> {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            }
                            catalogState.categoriesError != null && catalogState.categories.isEmpty() -> {
                                Text(
                                    text = catalogState.categoriesError ?: "Không tải được danh mục dịch vụ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.error
                                )
                                OutlinedButton(
                                    onClick = { viewModel.loadCategories() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Thử lại")
                                }
                            }
                            catalogState.categories.isEmpty() -> {
                                Text(
                                    text = "Chưa có danh mục gợi ý.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            else -> {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    catalogState.categories.forEach { category ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                keyboardController?.hide()
                                                viewModel.loadServices(category.code)
                                            },
                                            shape = CircleShape,
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = scheme.surface,
                                                labelColor = scheme.onSurface
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = false,
                                                borderColor = scheme.outlineVariant
                                            ),
                                            label = {
                                                Text(
                                                    text = category.name,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.basicMarquee()
                                                )
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else when {
                catalogState.isLoading -> {
                    item(key = "catalog-loading") {
                        HcListSkeleton(
                            itemCount = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }
                catalogState.errorMessage != null && catalogState.services.isEmpty() -> {
                    item(key = "catalog-error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = catalogState.errorMessage ?: "Không thể tải danh sách dịch vụ",
                                color = scheme.error
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = { viewModel.retrySearch() }) {
                                Text("Thử lại")
                            }
                        }
                    }
                }
                catalogState.services.isEmpty() -> {
                    item(key = "catalog-empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("Không tìm thấy dịch vụ phù hợp", color = scheme.onSurfaceVariant)
                            if (activeFilterCount > 0 || catalogState.searchQuery.isNotBlank() || selectedCategory != null) {
                                Spacer(Modifier.height(10.dp))
                                TextButton(onClick = { viewModel.resetFilters() }) {
                                    Text("Đặt lại bộ lọc")
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (catalogState.totalElements > 0L) {
                        item(key = "catalog-count") {
                            Text(
                                text = "Đang hiển thị ${catalogState.services.size} / ${catalogState.totalElements} dịch vụ",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = HcSpacing.base)
                            )
                        }
                    }
                    items(catalogState.services, key = { it.id }) { srv ->
                        val isQuoteRequired = srv.priceType == "QUOTE_REQUIRED"
                        val thumbUrl = srv.thumbnailUrl?.takeIf { it.isNotBlank() }
                            ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }
                        HcCatalogCardSurface(
                            onClick = {
                                recordCurrentSearchQuery()
                                if (onServiceDetailClick != null) {
                                    onServiceDetailClick(srv.id)
                                } else {
                                    onServiceSelected(srv.id, srv.providerId)
                                }
                            },
                            modifier = Modifier.padding(horizontal = HcSpacing.base)
                        ) {
                            Column(modifier = Modifier.padding(HcSpacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.md),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    HcNetworkImage(
                                        model = thumbUrl,
                                        contentDescription = srv.name,
                                        compactFallback = true,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(HcRadius.md))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = formatBookingServiceName(srv.category),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f).padding(end = HcSpacing.xs)
                                            )
                                            HcSemanticPill(
                                                text = if (isQuoteRequired) "Khảo sát báo giá" else "Đặt trực tiếp",
                                                containerColor = if (isQuoteRequired) {
                                                    MaterialTheme.hcSemanticColors.infoContainer
                                                } else {
                                                    MaterialTheme.hcSemanticColors.successContainer
                                                },
                                                contentColor = if (isQuoteRequired) {
                                                    MaterialTheme.hcSemanticColors.info
                                                } else {
                                                    MaterialTheme.hcSemanticColors.success
                                                }
                                            )
                                        }
                                        Text(
                                            text = srv.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    onProviderClick(srv.providerId)
                                                }
                                        ) {
                                            Icon(
                                                Icons.Default.Storefront,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = srv.providerName ?: "Đơn vị cung cấp HomeCare",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        HcInlineRatingBadge(
                                            ratingAvg = srv.providerRatingAvg,
                                            reviewCount = srv.providerReviewCount,
                                            scopeLabel = "Đánh giá đơn vị cung cấp"
                                        )
                                    }
                                }

                                val summary = srv.shortDescription ?: srv.description
                                if (!summary.isNullOrBlank()) {
                                    Spacer(Modifier.height(HcSpacing.sm))
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(Modifier.height(HcSpacing.md))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = HcSpacing.sm),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        HcCatalogPriceText(text = srv.formattedPrice)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "~${srv.estimatedDurationMinutes} phút",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            recordCurrentSearchQuery()
                                            onServiceSelected(srv.id, srv.providerId)
                                        },
                                        shape = RoundedCornerShape(HcRadius.md),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .widthIn(min = 112.dp)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Đặt lịch",
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                        if (catalogState.loadMoreError != null) {
                            item(key = "catalog-load-more-error") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = catalogState.loadMoreError ?: "Không tải thêm được dịch vụ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.error
                                    )
                                    OutlinedButton(onClick = { viewModel.loadNextPage() }) {
                                        Text("Thử lại")
                                    }
                                }
                            }
                        } else if (catalogState.hasMore || catalogState.isLoadingMore) {
                            item(key = "catalog-load-more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (catalogState.isLoadingMore) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    } else {
                                        OutlinedButton(onClick = { viewModel.loadNextPage() }) {
                                            Text("Xem thêm dịch vụ")
                                        }
                                    }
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

    if (showFilterSheet) {
        LaunchedEffect(Unit) {
            viewModel.loadLocationOptions()
        }
        CatalogFilterBottomSheet(
            state = catalogState,
            onProvinceSelected = { code -> viewModel.loadWardsForProvince(code) },
            onDismiss = { showFilterSheet = false },
            onReset = {
                viewModel.resetFilters()
                showFilterSheet = false
            },
            onApply = { priceType, minPrice, maxPrice, minRating, attrFilters, sort, provCode, provName, wardCode, wardName ->
                viewModel.applyFilters(
                    priceType = priceType,
                    minPrice = minPrice,
                    maxPrice = maxPrice,
                    minRating = minRating,
                    attributeFilters = attrFilters,
                    sort = sort,
                    provinceCode = provCode,
                    provinceName = provName,
                    wardCode = wardCode,
                    wardName = wardName
                )
                showFilterSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CatalogFilterBottomSheet(
    state: ServiceCatalogUiState,
    onProvinceSelected: (String?) -> Unit,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onApply: (
        String?,
        Long?,
        Long?,
        Double?,
        Map<String, String>,
        String,
        String?,
        String?,
        String?,
        String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sortDraft by remember(state.sort) { mutableStateOf(state.sort) }
    var priceTypeDraft by remember(state.priceType) { mutableStateOf(state.priceType) }
    var minPriceDraft by remember(state.minPrice) { mutableStateOf(state.minPrice?.toString() ?: "") }
    var maxPriceDraft by remember(state.maxPrice) { mutableStateOf(state.maxPrice?.toString() ?: "") }
    var minRatingDraft by remember(state.minRating) { mutableStateOf(state.minRating) }
    var attrDraft by remember(state.attributeFilters) { mutableStateOf(state.attributeFilters) }
    var provinceCodeDraft by remember(state.provinceCode) { mutableStateOf(state.provinceCode) }
    var provinceNameDraft by remember(state.provinceName) { mutableStateOf(state.provinceName ?: "") }
    var wardCodeDraft by remember(state.wardCode) { mutableStateOf(state.wardCode) }
    var wardNameDraft by remember(state.wardName) { mutableStateOf(state.wardName ?: "") }
    var provinceQuery by remember(state.provinceName) { mutableStateOf(state.provinceName ?: "") }
    var wardQuery by remember(state.wardName) { mutableStateOf(state.wardName ?: "") }
    var provinceMenuExpanded by remember { mutableStateOf(false) }
    var wardMenuExpanded by remember { mutableStateOf(false) }

    val filteredProvinces = remember(state.provinces, provinceQuery) {
        val q = provinceQuery.trim()
        if (q.isEmpty() || q == provinceNameDraft) state.provinces
        else state.provinces.filter { it.name.contains(q, ignoreCase = true) }
    }
    val filteredWards = remember(state.wards, wardQuery) {
        val q = wardQuery.trim()
        if (q.isEmpty() || q == wardNameDraft) state.wards
        else state.wards.filter { it.name.contains(q, ignoreCase = true) }
    }

    val filterableFields = remember(state.categoryFields) {
        state.categoryFields.filter { it.active && it.filterable }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lọc kết quả dịch vụ", fontWeight = FontWeight.Bold, fontSize = 17.sp)

            Text("Khu vực phục vụ (Tỉnh/Thành & Phường/Xã)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if (state.savedAddresses.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.savedAddresses.take(3).forEach { addr ->
                        val isSelected = provinceCodeDraft == addr.provinceCode && wardCodeDraft == addr.wardCode
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    provinceCodeDraft = null
                                    provinceNameDraft = ""
                                    provinceQuery = ""
                                    wardCodeDraft = null
                                    wardNameDraft = ""
                                    wardQuery = ""
                                    onProvinceSelected(null)
                                } else {
                                    provinceCodeDraft = addr.provinceCode
                                    provinceNameDraft = addr.provinceName
                                    provinceQuery = addr.provinceName
                                    wardCodeDraft = addr.wardCode
                                    wardNameDraft = addr.wardName
                                    wardQuery = addr.wardName
                                    onProvinceSelected(addr.provinceCode)
                                }
                            },
                            label = {
                                Text(
                                    text = "${addr.label} · ${addr.wardName}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = provinceMenuExpanded,
                onExpandedChange = { provinceMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = provinceQuery,
                    onValueChange = {
                        provinceQuery = it
                        provinceMenuExpanded = true
                        if (it.isBlank()) {
                            provinceCodeDraft = null
                            provinceNameDraft = ""
                            wardCodeDraft = null
                            wardNameDraft = ""
                            wardQuery = ""
                            onProvinceSelected(null)
                        }
                    },
                    label = { HcSingleLineText("Tỉnh / Thành phố") },
                    placeholder = { Text("Chọn hoặc tìm tỉnh/thành...") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceMenuExpanded) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true)
                )
                ExposedDropdownMenu(
                    expanded = provinceMenuExpanded && filteredProvinces.isNotEmpty(),
                    onDismissRequest = { provinceMenuExpanded = false }
                ) {
                    filteredProvinces.take(30).forEach { prov ->
                        DropdownMenuItem(
                            text = { Text(prov.name) },
                            onClick = {
                                provinceCodeDraft = prov.officialCode
                                provinceNameDraft = prov.name
                                provinceQuery = prov.name
                                wardCodeDraft = null
                                wardNameDraft = ""
                                wardQuery = ""
                                provinceMenuExpanded = false
                                onProvinceSelected(prov.officialCode)
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = wardMenuExpanded && !provinceCodeDraft.isNullOrBlank(),
                onExpandedChange = { if (!provinceCodeDraft.isNullOrBlank()) wardMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = wardQuery,
                    onValueChange = {
                        wardQuery = it
                        wardMenuExpanded = true
                        if (it.isBlank()) {
                            wardCodeDraft = null
                            wardNameDraft = ""
                        }
                    },
                    enabled = !provinceCodeDraft.isNullOrBlank(),
                    label = { HcSingleLineText("Phường / Xã") },
                    placeholder = {
                        Text(
                            if (provinceCodeDraft.isNullOrBlank()) "Chọn Tỉnh/Thành trước"
                            else if (state.wardsLoading) "Đang tải phường/xã..."
                            else "Chọn hoặc tìm phường/xã..."
                        )
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = wardMenuExpanded) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = !provinceCodeDraft.isNullOrBlank())
                )
                ExposedDropdownMenu(
                    expanded = wardMenuExpanded && filteredWards.isNotEmpty(),
                    onDismissRequest = { wardMenuExpanded = false }
                ) {
                    filteredWards.take(30).forEach { ward ->
                        DropdownMenuItem(
                            text = { Text(ward.name) },
                            onClick = {
                                wardCodeDraft = ward.officialCode
                                wardNameDraft = ward.name
                                wardQuery = ward.name
                                wardMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Text("Sắp xếp theo", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SORT_OPTIONS.forEach { (code, label) ->
                    FilterChip(
                        selected = sortDraft == code,
                        onClick = { sortDraft = code },
                        label = { Text(label) }
                    )
                }
            }

            Text("Hình thức báo giá", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = priceTypeDraft == null,
                    onClick = { priceTypeDraft = null },
                    label = { Text("Tất cả") }
                )
                FilterChip(
                    selected = priceTypeDraft == "FIXED",
                    onClick = { priceTypeDraft = "FIXED" },
                    label = { Text("Giá cố định") }
                )
                FilterChip(
                    selected = priceTypeDraft == "QUOTE_REQUIRED",
                    onClick = {
                        priceTypeDraft = "QUOTE_REQUIRED"
                        minPriceDraft = ""
                        maxPriceDraft = ""
                    },
                    label = { Text("Khảo sát báo giá") }
                )
            }

            if (priceTypeDraft != "QUOTE_REQUIRED") {
                Text("Khoảng giá cố định (VNĐ)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minPriceDraft,
                        onValueChange = { minPriceDraft = it },
                        label = { HcSingleLineText("Từ (VNĐ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = maxPriceDraft,
                        onValueChange = { maxPriceDraft = it },
                        label = { HcSingleLineText("Đến (VNĐ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }

            Text("Đánh giá đơn vị tối thiểu", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = minRatingDraft == null,
                    onClick = { minRatingDraft = null },
                    label = { Text("Mọi mức") }
                )
                FilterChip(
                    selected = minRatingDraft == 4.0,
                    onClick = { minRatingDraft = 4.0 },
                    label = { Text("Từ 4.0 ★") }
                )
                FilterChip(
                    selected = minRatingDraft == 4.5,
                    onClick = { minRatingDraft = 4.5 },
                    label = { Text("Từ 4.5 ★") }
                )
            }

            if (filterableFields.isNotEmpty()) {
                Text("Thông số theo danh mục", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                filterableFields.forEach { field ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val title = if (!field.unit.isNullOrBlank()) "${field.label} (${field.unit})" else field.label
                        Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        when (field.fieldType) {
                            "BOOLEAN" -> {
                                val current = attrDraft[field.code]
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = current == null,
                                        onClick = { attrDraft = attrDraft - field.code },
                                        label = { Text("Bất kỳ") }
                                    )
                                    FilterChip(
                                        selected = current == "true",
                                        onClick = { attrDraft = attrDraft + (field.code to "true") },
                                        label = { Text("Có") }
                                    )
                                    FilterChip(
                                        selected = current == "false",
                                        onClick = { attrDraft = attrDraft + (field.code to "false") },
                                        label = { Text("Không") }
                                    )
                                }
                            }
                            "SELECT", "MULTI_SELECT" -> {
                                val current = attrDraft[field.code]
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    field.options.forEach { opt ->
                                        FilterChip(
                                            selected = current == opt.value,
                                            onClick = {
                                                attrDraft = if (current == opt.value) {
                                                    attrDraft - field.code
                                                } else {
                                                    attrDraft + (field.code to opt.value)
                                                }
                                            },
                                            label = { Text(opt.label) }
                                        )
                                    }
                                }
                            }
                            else -> {
                                OutlinedTextField(
                                    value = attrDraft[field.code] ?: "",
                                    onValueChange = { raw ->
                                        attrDraft = if (raw.isBlank()) {
                                            attrDraft - field.code
                                        } else {
                                            attrDraft + (field.code to raw.trim())
                                        }
                                    },
                                    label = { HcSingleLineText("Nhập giá trị lọc") },
                                    keyboardOptions = if (field.fieldType == "NUMBER") {
                                        KeyboardOptions(keyboardType = KeyboardType.Number)
                                    } else {
                                        KeyboardOptions.Default
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            HcAdaptiveButtonRow(
                horizontalSpacing = 10.dp,
                verticalSpacing = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 20.dp)
            ) {
                OutlinedButton(onClick = onReset) {
                    HcSingleLineText("Đặt lại")
                }
                Button(
                    onClick = {
                        onApply(
                            priceTypeDraft,
                            minPriceDraft.trim().toLongOrNull(),
                            maxPriceDraft.trim().toLongOrNull(),
                            minRatingDraft,
                            attrDraft,
                            sortDraft,
                            provinceCodeDraft,
                            provinceNameDraft.takeIf { it.isNotBlank() },
                            wardCodeDraft,
                            wardNameDraft.takeIf { it.isNotBlank() }
                        )
                    }
                ) {
                    HcSingleLineText("Áp dụng")
                }
            }
        }
    }
}
