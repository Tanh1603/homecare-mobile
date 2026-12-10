package com.tanh.homecare_mobile.feature.customer.commerce

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.home.ProductGridCard
import com.tanh.homecare_mobile.ui.components.HcBadgedIconButton
import com.tanh.homecare_mobile.ui.components.HcProductGridShimmer
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.ensureActive

@OptIn(ExperimentalMaterial3Api::class)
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

    var products by remember { mutableStateOf<List<ProductDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchFailed by remember { mutableStateOf(false) }
    var retryCount by remember { mutableIntStateOf(0) }
    val focusManager = LocalFocusManager.current

    fun submitSearch() {
        val query = searchQuery.trim()
        if (query != submittedQuery) submittedQuery = query
        else if (searchFailed && !isLoading) retryCount++
        focusManager.clearFocus()
    }

    LaunchedEffect(submittedQuery, selectedCategory, inStockOnly, retryCount) {
        isLoading = true
        searchFailed = false
        val result = repository.getProducts(
            query = submittedQuery.ifBlank { null },
            category = selectedCategory,
            inStock = if (inStockOnly) true else null
        )
        coroutineContext.ensureActive()
        products = result.getOrDefault(emptyList())
        searchFailed = result.isFailure
        isLoading = false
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
                        // In-stock Toggle Chip
                        item {
                            FilterChip(
                                selected = inStockOnly,
                                onClick = { inStockOnly = !inStockOnly },
                                label = { Text("Còn hàng", fontSize = 12.sp) },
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
                                label = { Text(catLabel, fontSize = 12.sp) },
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
            if (isLoading) {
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
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(products, key = { it.id }) { product ->
                        ProductGridCard(
                            product = product,
                            onClick = { onNavigateToProductDetail(product.id) },
                            onAddToCart = { onAddToCart(product) }
                        )
                    }
                }
            }
        }
    }
}
