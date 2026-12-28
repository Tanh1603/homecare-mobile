package com.tanh.homecare_mobile.feature.customer.commerce

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.tanh.homecare_mobile.ui.components.HcAdaptiveButtonRow
import com.tanh.homecare_mobile.ui.components.HcBadgedIconButton
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcNetworkImage
import com.tanh.homecare_mobile.ui.components.HcNoImagePlaceholder
import com.tanh.homecare_mobile.ui.components.HcSingleLineText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.feature.customer.review.ReviewRepository
import com.tanh.homecare_mobile.ui.components.HcInlineRatingBadge
import com.tanh.homecare_mobile.ui.components.HcRatingSummaryCard
import com.tanh.homecare_mobile.ui.components.HcReviewItemCard
import com.tanh.homecare_mobile.ui.components.HcReviewsErrorCard
import com.tanh.homecare_mobile.ui.components.HcReviewsLoadingRow
import com.tanh.homecare_mobile.ui.components.rememberHcReviewSectionState
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    repository: CommerceRepository,
    cartManager: CartManager,
    onBackClick: () -> Unit,
    onNavigateToCart: () -> Unit,
    isAuthenticated: Boolean = true,
    onRequireLogin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val reviewRepository = remember { ReviewRepository() }
    val reviewState = rememberHcReviewSectionState(
        targetKey = "product:$productId",
        fetchSummary = { reviewRepository.getProductReviewSummary(productId) },
        fetchPage = { page -> reviewRepository.listProductReviews(productId = productId, page = page, size = 10) }
    )
    var product by remember(productId) { mutableStateOf<ProductDto?>(null) }
    var isLoading by remember(productId) { mutableStateOf(true) }
    var errorMessage by remember(productId) { mutableStateOf<String?>(null) }
    var selectedQuantity by remember(productId) { mutableIntStateOf(1) }
    var conflictProduct by remember(productId) { mutableStateOf<ProductDto?>(null) }
    val cartItems by cartManager.items.collectAsState()
    val cartItemCount = cartItems.sumOf { it.quantity }
    val cartLabel = if (cartItemCount > 0) "Giỏ hàng, $cartItemCount sản phẩm" else "Giỏ hàng"
    var reloadKey by remember(productId) { mutableIntStateOf(0) }
    var installOfferings by remember(productId) { mutableStateOf<List<ServiceOfferingItemDto>>(emptyList()) }
    var selectedInstallOffering by remember(productId) { mutableStateOf<ServiceOfferingItemDto?>(null) }

    LaunchedEffect(productId, reloadKey) {
        isLoading = true
        errorMessage = null
        val res = repository.getProductDetail(productId)
        res.fold(
            onSuccess = { loaded ->
                product = loaded
                isLoading = false
                if (loaded.installable && !loaded.defaultInstallCategory.isNullOrBlank()) {
                    repository.getAffiliatedServices(
                        merchantOrgId = loaded.merchantId,
                        category = loaded.defaultInstallCategory
                    ).onSuccess { list ->
                        installOfferings = list
                    }
                } else {
                    installOfferings = emptyList()
                }
            },
            onFailure = {
                errorMessage = it.message ?: "Không thể tải chi tiết sản phẩm"
                isLoading = false
            }
        )
    }

    if (conflictProduct != null) {
        AlertDialog(
            onDismissRequest = { conflictProduct = null },
            title = { Text("Đổi cửa hàng mua sắm?") },
            text = {
                Text(
                    "Giỏ hàng của bạn đang có sản phẩm từ một cửa hàng khác. " +
                            "HomeCare chỉ hỗ trợ thanh toán mỗi đơn hàng từ một cửa hàng. " +
                            "Bạn có muốn xóa giỏ cũ để thêm sản phẩm này không?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val prd = conflictProduct ?: return@Button
                        conflictProduct = null
                        scope.launch {
                            when (val res = cartManager.addProductSynced(prd.id, selectedQuantity, replaceMerchant = true)) {
                                is CartSyncResult.Success -> {
                                    snackbarHostState.showSnackbar("Đã thay thế giỏ hàng và thêm sản phẩm")
                                }
                                is CartSyncResult.VersionConflict -> {
                                    snackbarHostState.showSnackbar("Giỏ hàng vừa thay đổi. Đã tải lại giỏ mới nhất.")
                                }
                                is CartSyncResult.Failure -> {
                                    snackbarHostState.showSnackbar(res.message)
                                }
                                is CartSyncResult.MixedMerchantConflict -> Unit
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Xóa giỏ cũ & Thêm")
                }
            },
            dismissButton = {
                TextButton(onClick = { conflictProduct = null }) {
                    Text("Hủy")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chi tiết sản phẩm", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    HcBadgedIconButton(
                        icon = Icons.Default.ShoppingCart,
                        contentDescription = cartLabel,
                        badgeCount = cartItemCount,
                        onClick = onNavigateToCart
                    )
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        bottomBar = {
            product?.let { prd ->
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    HcAdaptiveButtonRow(
                        horizontalSpacing = 12.dp,
                        verticalSpacing = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        OutlinedButton(
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                if (!isAuthenticated) {
                                    onRequireLogin()
                                    return@OutlinedButton
                                }
                                scope.launch {
                                    when (val result = cartManager.addProductSynced(prd.id, selectedQuantity)) {
                                        is CartSyncResult.Success -> {
                                            val offering = selectedInstallOffering
                                            if (prd.installable && selectedQuantity == 1 && offering != null) {
                                                when (val installRes = cartManager.setInstallationSynced(offering.id, prd.id)) {
                                                    is CartSyncResult.Success -> {
                                                        cartManager.setInstallationOffering(offering, prd.id)
                                                        snackbarHostState.showSnackbar("Đã thêm $selectedQuantity sản phẩm kèm lắp đặt vào giỏ")
                                                    }
                                                    is CartSyncResult.VersionConflict -> {
                                                        snackbarHostState.showSnackbar("Đã thêm sản phẩm nhưng giỏ hàng vừa thay đổi khi lưu lắp đặt.")
                                                    }
                                                    is CartSyncResult.Failure -> {
                                                        snackbarHostState.showSnackbar(installRes.message)
                                                    }
                                                    is CartSyncResult.MixedMerchantConflict -> Unit
                                                }
                                            } else {
                                                snackbarHostState.showSnackbar("Đã thêm $selectedQuantity sản phẩm vào giỏ")
                                            }
                                        }
                                        is CartSyncResult.MixedMerchantConflict -> {
                                            conflictProduct = prd
                                        }
                                        is CartSyncResult.VersionConflict -> {
                                            snackbarHostState.showSnackbar("Giỏ hàng vừa thay đổi trên thiết bị khác. Đã tải lại giỏ mới nhất.")
                                        }
                                        is CartSyncResult.Failure -> {
                                            snackbarHostState.showSnackbar(result.message)
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            HcSingleLineText("Thêm vào giỏ")
                        }

                        Button(
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                if (!isAuthenticated) {
                                    onRequireLogin()
                                    return@Button
                                }
                                scope.launch {
                                    when (val result = cartManager.addProductSynced(prd.id, selectedQuantity)) {
                                        is CartSyncResult.Success -> {
                                            val offering = selectedInstallOffering
                                            if (prd.installable && selectedQuantity == 1 && offering != null) {
                                                when (val installRes = cartManager.setInstallationSynced(offering.id, prd.id)) {
                                                    is CartSyncResult.Success -> {
                                                        cartManager.setInstallationOffering(offering, prd.id)
                                                        onNavigateToCart()
                                                    }
                                                    is CartSyncResult.VersionConflict -> {
                                                        snackbarHostState.showSnackbar("Giỏ hàng vừa thay đổi khi chọn lắp đặt. Vui lòng kiểm tra lại.")
                                                    }
                                                    is CartSyncResult.Failure -> {
                                                        snackbarHostState.showSnackbar(installRes.message)
                                                    }
                                                    is CartSyncResult.MixedMerchantConflict -> Unit
                                                }
                                            } else {
                                                onNavigateToCart()
                                            }
                                        }
                                        is CartSyncResult.MixedMerchantConflict -> {
                                            conflictProduct = prd
                                        }
                                        is CartSyncResult.VersionConflict -> {
                                            snackbarHostState.showSnackbar("Giỏ hàng vừa thay đổi trên thiết bị khác. Đã tải lại giỏ mới nhất.")
                                        }
                                        is CartSyncResult.Failure -> {
                                            snackbarHostState.showSnackbar(result.message)
                                        }
                                    }
                                }
                            }
                        ) {
                            HcSingleLineText("Mua ngay", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        when {
            isLoading -> {
                HcDetailSkeleton(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                )
            }
            errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { reloadKey++ },
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier.heightIn(min = HcTouchTarget.minSize)
                        ) {
                            Text("Thử lại")
                        }
                    }
                }
            }
            product != null -> {
                val prd = product!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                ) {
                    val productImages = listOfNotNull(
                        prd.imageUrl?.takeIf { it.isNotBlank() }?.let { resolveMediaUrl(it, BuildConfig.API_BASE_URL) }
                    )
                    if (productImages.size == 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            HcNetworkImage(
                                model = productImages.first(),
                                contentDescription = prd.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            )
                        }
                    } else if (productImages.size > 1) {
                        val pagerState = rememberPagerState(pageCount = { productImages.size })
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                HcNetworkImage(
                                    model = productImages[page],
                                    contentDescription = prd.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${productImages.size}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        HcNoImagePlaceholder(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                        )
                    }

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = prd.formattedPrice,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = prd.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(12.dp))

                        // Thông tin Cửa hàng bán
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = prd.merchantName ?: "Cửa hàng đối tác",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Cửa hàng đối tác trên HomeCare",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(16.dp))

                        // Chính sách hậu mãi 2 nhánh (After-Sales Policy Cards)
                        Text(
                            text = "Chính sách hậu mãi & Đảm bảo",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )

                        Spacer(Modifier.height(8.dp))

                        if (prd.hasWarranty) {
                            Card(
                                shape = RoundedCornerShape(HcRadius.lg),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.hcSemanticColors.successContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Default.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.hcSemanticColors.success,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Bảo hành tự động ${prd.warrantyMonths} tháng",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.hcSemanticColors.success,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Thiết bị lớn đủ điều kiện sẽ kích hoạt bảo hành điện tử ${prd.warrantyMonths} tháng khi đơn hàng hoàn tất. Hỗ trợ bảo hành áp dụng theo đúng thời hạn và phạm vi lỗi quy định.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.hcSemanticColors.success
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        if (prd.isReturnable) {
                            Card(
                                shape = RoundedCornerShape(HcRadius.lg),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.hcSemanticColors.infoContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.AssignmentReturn,
                                        contentDescription = null,
                                        tint = MaterialTheme.hcSemanticColors.info,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Đổi trả miễn phí ${prd.returnWindowDays} ngày",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.hcSemanticColors.info,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Vật tư phụ tùng hỗ trợ đổi trả nếu lỗi sản xuất hoặc sai quy cách trong ${prd.returnWindowDays} ngày.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.hcSemanticColors.info
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(16.dp))

                        // Bộ chọn số lượng
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Số lượng", fontWeight = FontWeight.Medium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (selectedQuantity > 1) selectedQuantity-- },
                                    enabled = selectedQuantity > 1
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Giảm")
                                }
                                Text(
                                    text = "$selectedQuantity",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                                IconButton(
                                    onClick = { if (selectedQuantity < prd.availableQty) selectedQuantity++ },
                                    enabled = selectedQuantity < prd.availableQty
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Tăng")
                                }
                            }
                        }

                        Text(
                            text = "Còn ${prd.availableQty} sản phẩm có sẵn",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (prd.installable && installOfferings.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Text("Gói lắp đặt kèm theo (tùy chọn, SL = 1)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(Modifier.height(8.dp))
                            if (selectedQuantity > 1) {
                                Text(
                                    text = "Lắp đặt kèm chỉ hỗ trợ khi chọn số lượng 1.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    installOfferings.take(3).forEach { offering ->
                                        val isPicked = selectedInstallOffering?.id == offering.id
                                        Surface(
                                            shape = RoundedCornerShape(HcRadius.md),
                                            color = if (isPicked) MaterialTheme.hcSemanticColors.successContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(offering.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                    Text(
                                                        "${offering.providerName ?: "Đơn vị lắp đặt"} • ${offering.formattedPrice}",
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                TextButton(onClick = {
                                                    selectedInstallOffering = if (isPicked) null else offering
                                                }) {
                                                    Text(if (isPicked) "Bỏ chọn" else "Chọn")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        // Mô tả sản phẩm
                        Text("Mô tả sản phẩm", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = prd.description ?: "Chưa có mô tả chi tiết từ nhà bán hàng.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(24.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(16.dp))

                        // Đánh giá sản phẩm
                        val totalProductReviews = reviewState.summary?.reviewCount ?: reviewState.totalItems
                        Text(
                            text = if (totalProductReviews > 0) "Đánh giá sản phẩm ($totalProductReviews)" else "Đánh giá sản phẩm",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        if (reviewState.summaryError != null && reviewState.summary == null) {
                            HcReviewsErrorCard(
                                message = reviewState.summaryError ?: "Không tải được tổng hợp đánh giá sản phẩm.",
                                onRetry = { reviewState.retrySummary() },
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        } else {
                            reviewState.summary?.let { summary ->
                                HcRatingSummaryCard(
                                    summary = summary,
                                    scopeLabel = "Đánh giá sản phẩm"
                                )
                                Spacer(Modifier.height(10.dp))
                            } ?: HcInlineRatingBadge(
                                ratingAvg = prd.ratingAvg,
                                reviewCount = prd.reviewCount,
                                scopeLabel = "Đánh giá sản phẩm",
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        if (reviewState.isInitialLoading && reviewState.reviews.isEmpty()) {
                            HcReviewsLoadingRow()
                        } else if (reviewState.listError != null && reviewState.reviews.isEmpty()) {
                            HcReviewsErrorCard(
                                message = reviewState.listError ?: "Không tải được đánh giá sản phẩm.",
                                onRetry = { reviewState.retryList() }
                            )
                        } else if (reviewState.reviews.isEmpty()) {
                            Text(
                                text = "Chưa có đánh giá nào cho sản phẩm này.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                reviewState.reviews.forEach { rev ->
                                    HcReviewItemCard(
                                        review = rev,
                                        verifiedLabel = "Đã mua hàng"
                                    )
                                }
                                if (reviewState.loadMoreError != null) {
                                    HcReviewsErrorCard(
                                        message = reviewState.loadMoreError ?: "Không tải thêm được đánh giá sản phẩm.",
                                        onRetry = { reviewState.loadMore() }
                                    )
                                } else if (reviewState.hasMore) {
                                    OutlinedButton(
                                        onClick = { reviewState.loadMore() },
                                        enabled = !reviewState.isLoadingMore,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (reviewState.isLoadingMore) "Đang tải thêm..." else "Xem thêm đánh giá")
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(40.dp))
                    }
                }
            }
        }
    }
}
