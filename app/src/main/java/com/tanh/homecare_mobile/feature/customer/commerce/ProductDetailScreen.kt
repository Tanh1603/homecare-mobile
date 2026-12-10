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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.tanh.homecare_mobile.ui.components.HcBadgedIconButton
import com.tanh.homecare_mobile.ui.components.HcDetailSkeleton
import com.tanh.homecare_mobile.ui.components.HcNetworkImage
import com.tanh.homecare_mobile.ui.components.HcNoImagePlaceholder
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
import coil3.compose.AsyncImage
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.feature.customer.review.ReviewApiService
import com.tanh.homecare_mobile.feature.customer.review.ReviewDto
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
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var product by remember { mutableStateOf<ProductDto?>(null) }
    var reviews by remember { mutableStateOf<List<ReviewDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedQuantity by remember { mutableIntStateOf(1) }
    var conflictProduct by remember { mutableStateOf<ProductDto?>(null) }
    val cartItems by cartManager.items.collectAsState()
    val cartItemCount = cartItems.sumOf { it.quantity }
    val cartLabel = if (cartItemCount > 0) "Giỏ hàng, $cartItemCount sản phẩm" else "Giỏ hàng"
    var reloadKey by remember { mutableIntStateOf(0) }
    var installOfferings by remember { mutableStateOf<List<ServiceOfferingItemDto>>(emptyList()) }
    var selectedInstallOffering by remember { mutableStateOf<ServiceOfferingItemDto?>(null) }

    LaunchedEffect(productId, reloadKey) {
        isLoading = true
        errorMessage = null
        val res = repository.getProductDetail(productId)
        res.fold(
            onSuccess = { loaded ->
                product = loaded
                isLoading = false
                if (loaded.installable) {
                    repository.getAffiliatedServices(loaded.merchantId).onSuccess { list ->
                        installOfferings = list
                    }
                }
            },
            onFailure = {
                errorMessage = it.message ?: "Không thể tải chi tiết sản phẩm"
                isLoading = false
            }
        )
        try {
            val reviewApi = HomeCareApiClient.createService<ReviewApiService>()
            val revRes = reviewApi.listProductReviews(productId)
            if (revRes.isSuccessful) {
                reviews = revRes.body()?.data?.items ?: emptyList()
            }
        } catch (_: Exception) {}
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
                        cartManager.clearAndAdd(prd, selectedQuantity)
                        scope.launch {
                            snackbarHostState.showSnackbar("Đã thay thế giỏ hàng và thêm sản phẩm")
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                when (val result = cartManager.addProduct(prd, selectedQuantity)) {
                                    is AddCartResult.Success -> {
                                        if (prd.installable && selectedQuantity == 1) {
                                            cartManager.setInstallationOffering(selectedInstallOffering, prd.id)
                                        }
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Đã thêm $selectedQuantity sản phẩm vào giỏ")
                                        }
                                    }
                                    is AddCartResult.DifferentMerchantConflict -> {
                                        conflictProduct = prd
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Thêm vào giỏ")
                        }

                        Button(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                when (val result = cartManager.addProduct(prd, selectedQuantity)) {
                                    is AddCartResult.Success -> {
                                        if (prd.installable && selectedQuantity == 1) {
                                            cartManager.setInstallationOffering(selectedInstallOffering, prd.id)
                                        }
                                        onNavigateToCart()
                                    }
                                    is AddCartResult.DifferentMerchantConflict -> {
                                        conflictProduct = prd
                                    }
                                }
                            }
                        ) {
                            Text("Mua ngay", fontWeight = FontWeight.Bold)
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
                                shape = RoundedCornerShape(HcRadius.md),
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
<<<<<<< HEAD
                                shape = RoundedCornerShape(HcRadius.md),
=======
                                shape = RoundedCornerShape(HcRadius.lg),
>>>>>>> 3fb01f335a539cf9bec729757c58ae8af7bc05bd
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
                        Text(
                            text = "Đánh giá sản phẩm (${reviews.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        if (reviews.isEmpty()) {
                            Text(
                                text = "Chưa có đánh giá nào cho sản phẩm này.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                reviews.forEach { rev ->
                                    Surface(
                                        shape = RoundedCornerShape(HcRadius.md),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    repeat(rev.rating.coerceIn(1, 5)) {
                                                        Icon(
                                                            imageVector = Icons.Default.Star,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.tertiary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = rev.createdAt?.take(10) ?: "",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = rev.comment.ifBlank { "Đánh giá ${rev.rating}/5 sao" },
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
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
