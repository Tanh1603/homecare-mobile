package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.compose.foundation.background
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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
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
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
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

    val activeFilterCount = listOfNotNull(
        catalogState.priceType,
        catalogState.minPrice,
        catalogState.maxPrice,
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
            TopAppBar(
                title = { Text("Dịch vụ sửa chữa & Bảo dưỡng") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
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
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background)
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "catalog-search-band") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.primary)
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = catalogState.searchQuery,
                            onValueChange = { viewModel.updateSearchQuery(it) },
                            placeholder = { Text("Tìm dịch vụ hoặc đơn vị...") },
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(if (showSearchSuggestions) scheme.surface else scheme.background)
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(if (showSearchSuggestions) 0.dp else HcSpacing.md)
        ) {
            item(key = "catalog-search-band") {
                val useSurfaceHeader = presentation != CatalogPresentation.Standalone
                val useTintedInput = presentation == CatalogPresentation.Tab
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (useSurfaceHeader) scheme.surface else scheme.primary)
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
                                    tint = scheme.onSurface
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
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = scheme.surface,
                                unfocusedContainerColor = scheme.surface,
                                focusedBorderColor = scheme.surface,
                                unfocusedBorderColor = scheme.surface
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        Button(
                            onClick = { showFilterSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.surface,
                                contentColor = scheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (activeFilterCount > 0) "Lọc ($activeFilterCount)" else "Lọc",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item(key = "catalog-categories-band") {
                Surface(color = scheme.surface) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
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
                                    ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }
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
                                    color = scheme.error
                                )
                                TextButton(onClick = { viewModel.loadCategories() }) {
                                    Text("Thử lại", fontSize = 12.sp)
                                }
                            }
                        }

                        HorizontalDivider(color = scheme.outlineVariant)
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
                                focusedContainerColor = if (useTintedInput) scheme.surfaceVariant.copy(alpha = 0.55f) else scheme.surface,
                                unfocusedContainerColor = if (useTintedInput) scheme.surfaceVariant.copy(alpha = 0.55f) else scheme.surface,
                                focusedBorderColor = if (useSurfaceHeader) scheme.primary else scheme.surface,
                                unfocusedBorderColor = when {
                                    presentation == CatalogPresentation.Search -> scheme.primary
                                    presentation == CatalogPresentation.Tab -> scheme.outlineVariant
                                    else -> scheme.surface
                                }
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
                                border = if (useSurfaceHeader && !hasActiveFilters) {
                                    BorderStroke(1.dp, scheme.outlineVariant)
                                } else {
                                    null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        hasActiveFilters -> scheme.primaryContainer
                                        presentation == CatalogPresentation.Search -> scheme.surfaceVariant
                                        else -> scheme.surface
                                    },
                                    contentColor = if (hasActiveFilters) scheme.onPrimaryContainer else scheme.onSurface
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

            when {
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
                    items(catalogState.services, key = { it.id }) { srv ->
                        val thumbUrl = srv.thumbnailUrl?.takeIf { it.isNotBlank() }
                            ?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }
                        Card(
                            onClick = {
                                recordCurrentSearchQuery()
                                if (onServiceDetailClick != null) {
                                    onServiceDetailClick(srv.id)
                                } else {
                                    onServiceSelected(srv.id, srv.providerId)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = scheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                            shape = RoundedCornerShape(HcRadius.lg),
                            colors = CardDefaults.cardColors(containerColor = scheme.surface),
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HcSpacing.base)
                        ) {
                                Column(modifier = Modifier.padding(HcSpacing.base)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        com.tanh.homecare_mobile.ui.components.HcNetworkImage(
                                            model = thumbUrl,
                                            contentDescription = srv.name,
                                            compactFallback = true,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = srv.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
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
                                        }
                                    }

                                    val summary = srv.shortDescription ?: srv.description
                                    if (!summary.isNullOrBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = srv.formattedPrice,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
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
                                                modifier = Modifier.basicMarquee()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (catalogState.hasMore) {
                            item {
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
        CatalogFilterBottomSheet(
            state = catalogState,
            onDismiss = { showFilterSheet = false },
            onReset = {
                viewModel.resetFilters()
                showFilterSheet = false
            },
            onApply = { priceType, minPrice, maxPrice, minRating, attrFilters, sort ->
                viewModel.applyFilters(priceType, minPrice, maxPrice, minRating, attrFilters, sort)
                showFilterSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CatalogFilterBottomSheet(
    state: ServiceCatalogUiState,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onApply: (String?, Long?, Long?, Double?, Map<String, String>, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sortDraft by remember(state.sort) { mutableStateOf(state.sort) }
    var priceTypeDraft by remember(state.priceType) { mutableStateOf(state.priceType) }
    var minPriceDraft by remember(state.minPrice) { mutableStateOf(state.minPrice?.toString() ?: "") }
    var maxPriceDraft by remember(state.maxPrice) { mutableStateOf(state.maxPrice?.toString() ?: "") }
    var minRatingDraft by remember(state.minRating) { mutableStateOf(state.minRating) }
    var attrDraft by remember(state.attributeFilters) { mutableStateOf(state.attributeFilters) }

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
                        label = { Text("Từ (VNĐ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = maxPriceDraft,
                        onValueChange = { maxPriceDraft = it },
                        label = { Text("Đến (VNĐ)") },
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
                                    label = { Text("Nhập giá trị lọc") },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                    Text("Đặt lại")
                }
                Button(
                    onClick = {
                        onApply(
                            priceTypeDraft,
                            minPriceDraft.trim().toLongOrNull(),
                            maxPriceDraft.trim().toLongOrNull(),
                            minRatingDraft,
                            attrDraft,
                            sortDraft
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Áp dụng")
                }
            }
        }
    }
}
