package com.tanh.homecare_mobile.feature.customer.commerce

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.home.ProductGridCard
import com.tanh.homecare_mobile.ui.components.HcBadgedIconButton
import com.tanh.homecare_mobile.ui.components.HcProductGridShimmer
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private val PRODUCT_SORT_OPTIONS = listOf(
    null to "Mặc định",
    "price_asc" to "Giá thấp → cao",
    "price_desc" to "Giá cao → thấp",
    "rating" to "Đánh giá cao",
    "newest" to "Mới nhất"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductSearchCatalogScreen(
    repository: CommerceRepository,
    initialCategory: String? = null,
    initialQuery: String? = null,
    cartItemCount: Int = 0,
    onNavigateBack: () -> Unit,
    onNavigateToCart: (() -> Unit)? = null,
    onNavigateToProductDetail: (String) -> Unit,
    onAddToCart: (ProductDto) -> Unit
) {
    var searchQuery by remember(initialQuery) { mutableStateOf(initialQuery.orEmpty()) }
    var submittedQuery by remember(initialQuery) { mutableStateOf(initialQuery.orEmpty().trim()) }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var inStockOnly by remember { mutableStateOf(false) }
    var minPrice by remember { mutableStateOf<Long?>(null) }
    var maxPrice by remember { mutableStateOf<Long?>(null) }
    var selectedSort by remember { mutableStateOf<String?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val activeFilterCount = listOfNotNull(minPrice, maxPrice, selectedSort).size

    var products by remember { mutableStateOf<List<ProductDto>>(emptyList()) }
    var lastLoadedPage by remember { mutableIntStateOf(0) }
    var totalItems by remember { mutableLongStateOf(0L) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var searchFailed by remember { mutableStateOf(false) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }
    var retryCount by remember { mutableIntStateOf(0) }
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    fun submitSearch() {
        val query = searchQuery.trim()
        if (query != submittedQuery) submittedQuery = query
        else if (searchFailed && !isLoading) retryCount++
        focusManager.clearFocus()
    }

    LaunchedEffect(submittedQuery, selectedCategory, inStockOnly, minPrice, maxPrice, selectedSort, retryCount) {
        isLoading = true
        isLoadingMore = false
        searchFailed = false
        loadMoreError = null
        val result = repository.getProductsPage(
            query = submittedQuery.ifBlank { null },
            category = selectedCategory,
            minPrice = minPrice,
            maxPrice = maxPrice,
            inStock = if (inStockOnly) true else null,
            page = 1,
            size = 20,
            sort = selectedSort
        )
        coroutineContext.ensureActive()
        result.fold(
            onSuccess = { paged ->
                products = paged.items
                lastLoadedPage = paged.page
                totalItems = paged.totalItems
                hasMore = paged.hasNextPage
                searchFailed = false
            },
            onFailure = {
                products = emptyList()
                lastLoadedPage = 0
                totalItems = 0L
                hasMore = false
                searchFailed = true
            }
        )
        isLoading = false
    }

    fun loadNextPage() {
        if (isLoading || isLoadingMore || !hasMore) return
        val nextPage = lastLoadedPage + 1
        val querySnapshot = submittedQuery.ifBlank { null }
        val categorySnapshot = selectedCategory
        val inStockSnapshot = if (inStockOnly) true else null
        val minPriceSnapshot = minPrice
        val maxPriceSnapshot = maxPrice
        val sortSnapshot = selectedSort
        isLoadingMore = true
        loadMoreError = null
        coroutineScope.launch {
            val result = repository.getProductsPage(
                query = querySnapshot,
                category = categorySnapshot,
                minPrice = minPriceSnapshot,
                maxPrice = maxPriceSnapshot,
                inStock = inStockSnapshot,
                page = nextPage,
                size = 20,
                sort = sortSnapshot
            )
            // Ignore stale page if filters changed while request was in flight
            if (querySnapshot != submittedQuery.ifBlank { null } ||
                categorySnapshot != selectedCategory ||
                inStockSnapshot != (if (inStockOnly) true else null) ||
                minPriceSnapshot != minPrice ||
                maxPriceSnapshot != maxPrice ||
                sortSnapshot != selectedSort
            ) {
                return@launch
            }
            result.fold(
                onSuccess = { paged ->
                    products = (products + paged.items).distinctBy { it.id }
                    lastLoadedPage = paged.page
                    totalItems = paged.totalItems
                    hasMore = paged.hasNextPage
                    loadMoreError = null
                },
                onFailure = { err ->
                    loadMoreError = err.message ?: "Không tải thêm được trang $nextPage."
                }
            )
            isLoadingMore = false
        }
    }

    LaunchedEffect(gridState, hasMore, isLoading, isLoadingMore, loadMoreError) {
        if (!hasMore || isLoading || isLoadingMore || loadMoreError != null) return@LaunchedEffect
        snapshotFlow {
            val layout = gridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible to layout.totalItemsCount
        }.collect { (lastVisible, totalCount) ->
            if (totalCount > 0 && lastVisible >= totalCount - 4) {
                loadNextPage()
            }
        }
    }

    val categories = listOf(
        null to "Tất cả",
        "AIR_CONDITIONER_PARTS" to "Máy lạnh",
        "WATER_FILTER" to "Lọc nước",
        "WASHING_MACHINE_PARTS" to "Máy giặt",
        "TOOLS" to "Dụng cụ",
        "SUPPLY" to "Vật tư"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Tìm phụ tùng, linh kiện...",
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.basicMarquee()
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                        trailingIcon = {
                            Row {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Xóa từ khóa")
                                    }
                                }
                                IconButton(onClick = { submitSearch() }) {
                                    Icon(Icons.Filled.Search, contentDescription = "Tìm kiếm")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth().padding(end = 12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    if (onNavigateToCart != null) {
                        val cartLabel = if (cartItemCount > 0) "Giỏ hàng, $cartItemCount sản phẩm" else "Giỏ hàng"
                        HcBadgedIconButton(
                            icon = Icons.Default.ShoppingCart,
                            contentDescription = cartLabel,
                            badgeCount = cartItemCount,
                            onClick = onNavigateToCart
                        )
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Category & InStock Filter Chips
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Sort & Price Filter Sheet Trigger
                        item {
                            FilterChip(
                                selected = activeFilterCount > 0,
                                onClick = { showFilterSheet = true },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = if (activeFilterCount > 0) "Lọc ($activeFilterCount)" else "Lọc & Sắp xếp",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }

                        // In-stock Toggle Chip
                        item {
                            FilterChip(
                                selected = inStockOnly,
                                onClick = { inStockOnly = !inStockOnly },
                                shape = CircleShape,
                                label = { Text("Còn hàng", fontSize = 12.sp, maxLines = 1, softWrap = false) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.hcSemanticColors.successContainer,
                                    selectedLabelColor = MaterialTheme.hcSemanticColors.success,
                                    selectedLeadingIconColor = MaterialTheme.hcSemanticColors.success
                                )
                            )
                        }

                        items(categories) { (catKey, catLabel) ->
                            val isSelected = selectedCategory == catKey
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategory = catKey },
                                shape = CircleShape,
                                label = { Text(catLabel, fontSize = 12.sp, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // Products Grid
            PullToRefreshBox(
                isRefreshing = isLoading && products.isNotEmpty(),
                onRefresh = { if (!isLoading) retryCount++ },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
            if (isLoading && products.isEmpty()) {
                HcProductGridShimmer(
                    rows = 3,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
            } else if (products.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (searchFailed) "Không tải được kết quả. Nhấn Tìm kiếm để thử lại." else "Không tìm thấy sản phẩm")
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (totalItems > 0L) {
                        item(key = "products-count", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "Đang hiển thị ${products.size} / $totalItems sản phẩm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                    items(products, key = { it.id }) { product ->
                        ProductGridCard(
                            product = product,
                            onClick = { onNavigateToProductDetail(product.id) },
                            onAddToCart = { onAddToCart(product) }
                        )
                    }
                    if (loadMoreError != null) {
                        item(key = "products-load-more-error", span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = loadMoreError ?: "Không tải thêm được sản phẩm.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                OutlinedButton(onClick = { loadNextPage() }) {
                                    Text("Thử lại")
                                }
                            }
                        }
                    } else if (hasMore || isLoadingMore) {
                        item(key = "products-load-more", span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoadingMore) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    OutlinedButton(onClick = { loadNextPage() }) {
                                        Text("Xem thêm sản phẩm")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var sortDraft by remember(selectedSort) { mutableStateOf(selectedSort) }
        var minPriceDraft by remember(minPrice) { mutableStateOf(minPrice?.toString() ?: "") }
        var maxPriceDraft by remember(maxPrice) { mutableStateOf(maxPrice?.toString() ?: "") }

        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Lọc & sắp xếp sản phẩm", fontWeight = FontWeight.Bold, fontSize = 17.sp)

                Text("Sắp xếp theo", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PRODUCT_SORT_OPTIONS.forEach { (code, label) ->
                        FilterChip(
                            selected = sortDraft == code,
                            onClick = { sortDraft = code },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Khoảng giá (VNĐ)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minPriceDraft,
                        onValueChange = { minPriceDraft = it },
                        label = { Text("Từ (VNĐ)", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = maxPriceDraft,
                        onValueChange = { maxPriceDraft = it },
                        label = { Text("Đến (VNĐ)", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            minPrice = null
                            maxPrice = null
                            selectedSort = null
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Đặt lại")
                    }
                    Button(
                        onClick = {
                            minPrice = minPriceDraft.trim().toLongOrNull()
                            maxPrice = maxPriceDraft.trim().toLongOrNull()
                            selectedSort = sortDraft
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Áp dụng")
                    }
                }
            }
        }
    }
}
