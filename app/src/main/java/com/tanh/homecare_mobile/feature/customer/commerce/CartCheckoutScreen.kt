package com.tanh.homecare_mobile.feature.customer.commerce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.customer.household.SavedAddressSelector
import com.tanh.homecare_mobile.feature.customer.household.UserAddressDto
import com.tanh.homecare_mobile.ui.components.LocalNetworkAvailable
import com.tanh.homecare_mobile.ui.components.formatVnd
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutScreen(
    viewModel: CommerceCheckoutViewModel,
    onBackClick: () -> Unit,
    onPaymentResult: (orderId: String, status: String) -> Unit,
    onCodOrderConfirmed: (orderId: String) -> Unit = {},
    savedAddresses: List<UserAddressDto> = emptyList(),
    onManageAddressesClick: () -> Unit = {},
    installationOfferingId: String? = null,
    installationOffering: ServiceOfferingItemDto? = null,
    modifier: Modifier = Modifier
) {
    val cartItems by viewModel.cartManager.items.collectAsState()
    val hasPendingCartMutations by viewModel.cartManager.hasPendingMutations.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val codEnabled by viewModel.codEnabled.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val cartScope = rememberCoroutineScope()
    val networkAvailable = LocalNetworkAvailable.current
    var selectedPaymentMethod by remember { mutableStateOf("VNPAY") }
    var confirmedCodOrder by remember { mutableStateOf<OrderResponse?>(null) }
    var isRefreshingCart by remember { mutableStateOf(false) }
    var resolvedInstallationOffering by remember(installationOffering, installationOfferingId) {
        mutableStateOf(installationOffering)
    }
    var installOfferingLoading by remember { mutableStateOf(false) }
    var installOfferingError by remember { mutableStateOf<String?>(null) }
    var installOfferingRetryKey by remember { mutableStateOf(0) }
    var syncingInstallation by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadCapabilities()
        viewModel.cartManager.syncFromServer()
    }

    LaunchedEffect(installationOfferingId, cartItems, installOfferingRetryKey) {
        val targetId = installationOfferingId
        val merchantId = viewModel.cartManager.currentMerchantId
        if (targetId == null) {
            installOfferingLoading = false
            installOfferingError = null
            return@LaunchedEffect
        }
        if (resolvedInstallationOffering?.id == targetId) {
            installOfferingLoading = false
            installOfferingError = null
            return@LaunchedEffect
        }
        if (merchantId.isNullOrBlank()) {
            installOfferingLoading = false
            installOfferingError = "Không xác định được nhà cung cấp dịch vụ lắp đặt."
            return@LaunchedEffect
        }
        val targetInstallCategory = cartItems.firstOrNull { it.product.installable }?.product?.defaultInstallCategory
        if (targetInstallCategory.isNullOrBlank()) {
            installOfferingLoading = false
            installOfferingError = "Sản phẩm chưa cấu hình danh mục dịch vụ lắp đặt phù hợp."
            return@LaunchedEffect
        }
        installOfferingLoading = true
        installOfferingError = null
        val result = com.tanh.homecare_mobile.feature.customer.CustomerDependencies.commerceRepository
            .getAffiliatedServices(merchantId, targetInstallCategory)
        val found = result.getOrNull()?.firstOrNull { it.id == targetId }
        if (found != null) {
            resolvedInstallationOffering = found
            viewModel.cartManager.setInstallationOffering(found)
            installOfferingError = null
        } else {
            installOfferingError = "Không thể tải đơn giá dịch vụ lắp đặt. Vui lòng thử lại hoặc bỏ lắp đặt."
        }
        installOfferingLoading = false
    }

    var selectedAddressId by remember(savedAddresses) {
        mutableStateOf(savedAddresses.firstOrNull { it.defaultShipping }?.id ?: savedAddresses.firstOrNull()?.id)
    }

    var shippingAddress by remember { mutableStateOf("") }
    var orderNotes by remember { mutableStateOf("") }
    var installationSelected by remember(installationOfferingId) { mutableStateOf(installationOfferingId != null) }
    // Reset consent whenever the offering, provider, or authoritative installation basePrice changes.
    var installConsentAccepted by remember(
        installationOfferingId,
        resolvedInstallationOffering?.providerId,
        resolvedInstallationOffering?.basePrice,
        resolvedInstallationOffering?.priceType
    ) { mutableStateOf(false) }
    var unknownCompatAckByKey by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var serviceAddressId by remember(selectedAddressId) { mutableStateOf(selectedAddressId) }
    var showInstallationFallback by remember { mutableStateOf(false) }
    val totalInstallableQty = cartItems.filter { it.product.installable }.sumOf { it.quantity }
    val canAttachInstall = installationOfferingId != null && totalInstallableQty == 1
    val hasIncompatiblePart = cartItems.any { it.targetDeviceId != null && it.compatibilityStatus == "INCOMPATIBLE" }
    val unknownCompatItems = cartItems.filter {
        it.targetDeviceId != null && it.compatibilityStatus != "VERIFIED_COMPATIBLE" && it.compatibilityStatus != "INCOMPATIBLE"
    }
    val requiresUnknownCompatAck = unknownCompatItems.isNotEmpty()
    val allUnknownCompatAcknowledged = unknownCompatItems.all { unknownCompatAckByKey[it.selectionKey] == true }
    val attachInstallNow = installationSelected && canAttachInstall
    val installPricing = evaluateInstallationCheckoutPricing(
        attachInstallNow = attachInstallNow,
        loading = installOfferingLoading,
        loadError = installOfferingError,
        offering = resolvedInstallationOffering
    )
    val installPricingResolved = installPricing.resolved
    val codAvailableNow = codEnabled && !attachInstallNow
    LaunchedEffect(codAvailableNow) {
        if (!codAvailableNow && selectedPaymentMethod == "COD") {
            selectedPaymentMethod = "VNPAY"
        }
    }
    val installFee: Long? = installPricing.fee
    val grandTotal: Long? = installFee?.let { viewModel.cartManager.totalAmount + it }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is CheckoutUiState.CodOrderConfirmed -> {
                confirmedCodOrder = state.order
                viewModel.resetState()
            }
            is CheckoutUiState.PaymentSuccess -> {
                viewModel.resetState()
                onPaymentResult(state.orderId, "00")
            }
            is CheckoutUiState.PaymentFailed -> {
                viewModel.resetState()
                onPaymentResult(state.orderId, state.responseCode)
            }
            is CheckoutUiState.Error -> {
                val message = state.message.lowercase()
                if (viewModel.hasInstallationRequest()
                    && ("installation" in message || "lắp đặt" in message)
                    && ("unavailable" in message || "coverage" in message || "hỗ trợ" in message)
                ) {
                    showInstallationFallback = true
                }
                snackbarHostState.showSnackbar(state.message)
            }
            else -> {}
        }
    }

    val launching = uiState as? CheckoutUiState.LaunchingPayment
    if (launching != null) {
        VnpayPaymentWebViewScreen(
            paymentUrl = launching.paymentUrl,
            onPaymentFinished = { isSuccess, responseCode ->
                viewModel.handlePaymentResult(isSuccess, launching.orderId, responseCode)
            },
            onCancel = {
                val pendingOrderId = launching.orderId
                viewModel.resetState()
                onPaymentResult(pendingOrderId, "24")
            },
            modifier = modifier
        )
        return
    }

    confirmedCodOrder?.let { codOrder ->
        AlertDialog(
            onDismissRequest = {
                val id = codOrder.id
                confirmedCodOrder = null
                onCodOrderConfirmed(id)
            },
            title = { Text("Đã xác nhận đơn hàng COD") },
            text = {
                Text(
                    "Đơn hàng đã được xác nhận và giữ tồn kho. " +
                        "Vui lòng chuẩn bị ${codOrder.formattedTotalAmount} để thanh toán trực tiếp khi nhận đủ hàng."
                )
            },
            confirmButton = {
                Button(onClick = {
                    val id = codOrder.id
                    confirmedCodOrder = null
                    onCodOrderConfirmed(id)
                }) { Text("Xem đơn hàng") }
            }
        )
    }

    if (showInstallationFallback) {
        AlertDialog(
            onDismissRequest = { showInstallationFallback = false },
            title = { Text("Chưa hỗ trợ lắp đặt") },
            text = { Text("HomeCare chưa có nhà cung cấp lắp đặt tại địa chỉ này. Bạn vẫn có thể mua sản phẩm và đặt lắp đặt sau.") },
            confirmButton = {
                Button(onClick = {
                    showInstallationFallback = false
                    installationSelected = false
                    viewModel.continueWithoutInstallation(shippingAddress, selectedAddressId)
                }) { Text("Tiếp tục mua sản phẩm") }
            },
            dismissButton = {
                Button(onClick = { showInstallationFallback = false }) { Text("Đổi địa chỉ") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Giỏ hàng & Thanh toán") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        bottomBar = {
            if (cartItems.isNotEmpty()) {
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Tổng thanh toán:", fontSize = 15.sp)
                                if (attachInstallNow) {
                                    Text(
                                        text = if (installFee != null) {
                                            "Sản phẩm: ${String.format(java.util.Locale.GERMANY, "%,d ₫", viewModel.cartManager.totalAmount)} + Lắp đặt: ${String.format(java.util.Locale.GERMANY, "%,d ₫", installFee)}"
                                        } else {
                                            "Sản phẩm: ${String.format(java.util.Locale.GERMANY, "%,d ₫", viewModel.cartManager.totalAmount)} + Lắp đặt: Chưa xác định"
                                        },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = grandTotal?.let { formatVnd(it) } ?: "Đang cập nhật",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Button(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = HcTouchTarget.buttonHeight),
                            shape = RoundedCornerShape(12.dp),
                            enabled = uiState !is CheckoutUiState.CreatingOrder && networkAvailable &&
                                    !hasPendingCartMutations &&
                                    !hasIncompatiblePart &&
                                    (!requiresUnknownCompatAck || allUnknownCompatAcknowledged) &&
                                    (!attachInstallNow || (installPricingResolved && installConsentAccepted)) &&
                                    !syncingInstallation,
                            onClick = {
                                val attachInstall = installationSelected && canAttachInstall
                                val effectivePaymentMethod = if (attachInstall || !codEnabled) "VNPAY" else selectedPaymentMethod
                                viewModel.checkout(
                                    shippingAddress = shippingAddress,
                                    shippingAddressId = selectedAddressId,
                                    installOfferingId = if (attachInstall) installationOfferingId else null,
                                    serviceAddressId = if (attachInstall) serviceAddressId else null,
                                    installProviderId = if (attachInstall) resolvedInstallationOffering?.providerId else null,
                                    installConsentAccepted = if (attachInstall) installConsentAccepted else null,
                                    acknowledgeUnknownCompatibility = allUnknownCompatAcknowledged,
                                    acknowledgeUnknownCompatibilityMap = unknownCompatAckByKey,
                                    paymentMethod = effectivePaymentMethod
                                )
                            }
                        ) {
                            if (uiState is CheckoutUiState.CreatingOrder) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Default.Payment, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (selectedPaymentMethod == "COD" && codAvailableNow) {
                                        "Đặt hàng (Thanh toán khi nhận hàng)"
                                    } else {
                                        "Đặt hàng & Thanh toán VNPAY"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshingCart,
            onRefresh = {
                if (isRefreshingCart) return@PullToRefreshBox
                cartScope.launch {
                    isRefreshingCart = true
                    try {
                        viewModel.loadCapabilities()
                        val res = viewModel.cartManager.syncFromServer()
                        if (res is CartSyncResult.Failure) {
                            snackbarHostState.showSnackbar(res.message)
                        }
                    } finally {
                        isRefreshingCart = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
        if (cartItems.isEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("Giỏ hàng của bạn đang trống", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text("Kéo xuống để đồng bộ giỏ hàng mới nhất", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onBackClick,
                            shape = RoundedCornerShape(HcRadius.md),
                            modifier = Modifier.heightIn(min = HcTouchTarget.minSize)
                        ) {
                            Text("Tiếp tục mua sắm")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Tiêu đề Merchant
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(12.dp)
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = viewModel.cartManager.currentMerchantName ?: "Cửa hàng đối tác",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                // Danh sách sản phẩm trong giỏ
                items(cartItems, key = { it.selectionKey }) { item ->
                    Card(
                        shape = RoundedCornerShape(HcRadius.lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.product.name,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                    if (item.targetDeviceId != null) {
                                        val (compatLabel, compatColor) = when (item.compatibilityStatus?.uppercase()) {
                                            "VERIFIED_COMPATIBLE", "COMPATIBLE" ->
                                                "Tương thích đã xác minh với thiết bị đã chọn" to MaterialTheme.colorScheme.primary
                                            "INCOMPATIBLE" ->
                                                "Cảnh báo: không tương thích với thiết bị đã chọn" to MaterialTheme.colorScheme.error
                                            else ->
                                                "Chưa xác minh độ tương thích với thiết bị đã chọn" to MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Text(
                                            text = compatLabel,
                                            fontSize = 12.sp,
                                            color = compatColor
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = item.product.formattedPrice,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 14.sp
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            viewModel.cartManager.updateQuantityDebounced(
                                                itemIdOrProductId = item.serverItemId ?: item.selectionKey,
                                                newQuantity = item.quantity - 1,
                                                scope = cartScope
                                            ) { res ->
                                                if (res is CartSyncResult.VersionConflict) {
                                                    cartScope.launch {
                                                        snackbarHostState.showSnackbar("Giỏ hàng vừa thay đổi. Đã tải lại giỏ mới nhất.")
                                                    }
                                                } else if (res is CartSyncResult.Failure) {
                                                    cartScope.launch {
                                                        snackbarHostState.showSnackbar(res.message)
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            if (item.quantity == 1) Icons.Default.Delete else Icons.Default.Remove,
                                            contentDescription = "Giảm số lượng",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Text(
                                        text = "${item.quantity}",
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )

                                    IconButton(
                                        onClick = {
                                            viewModel.cartManager.updateQuantityDebounced(
                                                itemIdOrProductId = item.serverItemId ?: item.selectionKey,
                                                newQuantity = item.quantity + 1,
                                                scope = cartScope
                                            ) { res ->
                                                if (res is CartSyncResult.VersionConflict) {
                                                    cartScope.launch {
                                                        snackbarHostState.showSnackbar("Giỏ hàng vừa thay đổi. Đã tải lại giỏ mới nhất.")
                                                    }
                                                } else if (res is CartSyncResult.Failure) {
                                                    cartScope.launch {
                                                        snackbarHostState.showSnackbar(res.message)
                                                    }
                                                }
                                            }
                                        },
                                        enabled = item.quantity < item.product.availableQty,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Tăng số lượng",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (item.targetDeviceId != null
                                && item.compatibilityStatus != "VERIFIED_COMPATIBLE"
                                && item.compatibilityStatus != "INCOMPATIBLE"
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = unknownCompatAckByKey[item.selectionKey] == true,
                                        onCheckedChange = { checked ->
                                            unknownCompatAckByKey = unknownCompatAckByKey.toMutableMap().apply {
                                                put(item.selectionKey, checked)
                                            }
                                        }
                                    )
                                    Text(
                                        text = "Tôi hiểu linh kiện chưa được xác minh độ tương thích với thiết bị đã chọn và vẫn muốn đặt hàng.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Địa chỉ giao hàng & Ghi chú
                item {
                    Spacer(Modifier.height(8.dp))
                    if (totalInstallableQty >= 2) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Dịch vụ lắp đặt kèm theo",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Dịch vụ lắp đặt kèm theo hiện chỉ hỗ trợ tối đa 1 thiết bị/đơn hàng. Vui lòng tách riêng từng thiết bị nếu bạn cần đặt kèm lắp đặt.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    } else if (installationOfferingId != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = installationSelected && canAttachInstall,
                                enabled = canAttachInstall && !syncingInstallation,
                                onCheckedChange = { checked ->
                                    cartScope.launch {
                                        syncingInstallation = true
                                        try {
                                            if (!checked) {
                                                when (val res = viewModel.cartManager.clearInstallationSynced()) {
                                                    is CartSyncResult.Success -> {
                                                        installationSelected = false
                                                        installConsentAccepted = false
                                                        resolvedInstallationOffering = null
                                                    }
                                                    is CartSyncResult.VersionConflict -> {
                                                        snackbarHostState.showSnackbar("Giỏ hàng vừa thay đổi. Đã tải lại giỏ mới nhất.")
                                                    }
                                                    is CartSyncResult.Failure -> {
                                                        snackbarHostState.showSnackbar(res.message)
                                                    }
                                                    is CartSyncResult.MixedMerchantConflict -> Unit
                                                }
                                            } else {
                                                val installableProduct = cartItems.firstOrNull { it.product.installable }?.product
                                                if (installableProduct != null) {
                                                    when (val res = viewModel.cartManager.setInstallationSynced(installationOfferingId, installableProduct.id)) {
                                                        is CartSyncResult.Success -> {
                                                            installationSelected = true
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
                                            }
                                        } finally {
                                            syncingInstallation = false
                                        }
                                    }
                                }
                            )
                            Column {
                                Text(
                                    text = resolvedInstallationOffering?.let {
                                        "Thêm lắp đặt: ${it.name} (${it.formattedPrice})"
                                    } ?: if (installOfferingLoading) "Đang tải đơn giá lắp đặt..." else "Dịch vụ lắp đặt (chưa tải được giá)",
                                    fontWeight = FontWeight.Medium
                                )
                                resolvedInstallationOffering?.providerName?.let { provider ->
                                    Text(
                                        text = "Đơn vị thực hiện: $provider",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (installPricing.blockingReason != null && attachInstallNow) {
                                    Text(
                                        text = installPricing.blockingReason,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { installOfferingRetryKey++ }) {
                                            Text("Thử lại")
                                        }
                                        TextButton(
                                            enabled = !syncingInstallation,
                                            onClick = {
                                                cartScope.launch {
                                                    syncingInstallation = true
                                                    try {
                                                        val res = viewModel.cartManager.clearInstallationSynced()
                                                        if (res is CartSyncResult.Success) {
                                                            installationSelected = false
                                                            installConsentAccepted = false
                                                            resolvedInstallationOffering = null
                                                        } else if (res is CartSyncResult.Failure) {
                                                            snackbarHostState.showSnackbar(res.message)
                                                        }
                                                    } finally {
                                                        syncingInstallation = false
                                                    }
                                                }
                                            }
                                        ) {
                                            Text("Bỏ lắp đặt")
                                        }
                                    }
                                }
                                if (!canAttachInstall) {
                                    Text(
                                        text = "Lắp đặt kèm chỉ áp dụng khi số lượng sản phẩm lắp đặt là 1.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                    if (hasIncompatiblePart) {
                        Text(
                            text = "Giỏ hàng có linh kiện không tương thích với thiết bị đã chọn. Vui lòng xóa hoặc chọn linh kiện phù hợp.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                    if (requiresUnknownCompatAck && !allUnknownCompatAcknowledged) {
                        Text(
                            text = "Vui lòng tick xác nhận rủi ro tương thích trên từng dòng linh kiện gắn thiết bị chưa xác minh.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (installationSelected && canAttachInstall) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = installConsentAccepted,
                                onCheckedChange = { installConsentAccepted = it }
                            )
                            Text(
                                text = "Tôi đồng ý để ${installationOffering?.providerName ?: "đơn vị được chỉ định"} thực hiện lắp đặt (${installationOffering?.formattedPrice ?: "theo giá niêm yết"}) tại địa chỉ đã chọn.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            "Khung giờ mong muốn được giữ làm ưu tiên; lịch kỹ thuật viên sẽ được xác nhận sau khi đơn hàng giao thành công.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        if (savedAddresses.isNotEmpty()) {
                            SavedAddressSelector(
                                addresses = savedAddresses,
                                selectedAddressId = serviceAddressId,
                                onSelectAddress = { addr -> serviceAddressId = addr?.id },
                                onManageAddressesClick = onManageAddressesClick
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Thông tin giao hàng", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))

                    if (savedAddresses.isNotEmpty()) {
                        SavedAddressSelector(
                            addresses = savedAddresses,
                            selectedAddressId = selectedAddressId,
                            onSelectAddress = { addr ->
                                selectedAddressId = addr?.id
                            },
                            onManageAddressesClick = onManageAddressesClick
                        )
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Chưa có địa chỉ nhận hàng chuẩn",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Thêm địa chỉ theo chuẩn Tỉnh/TP → Phường/Xã trong Sổ địa chỉ để đặt hàng.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onManageAddressesClick,
                                    shape = RoundedCornerShape(HcRadius.md),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = HcTouchTarget.minSize)
                                ) {
                                    Text("Mở Sổ địa chỉ")
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = orderNotes,
                        onValueChange = { orderNotes = it },
                        label = { Text("Ghi chú cho người bán (nếu có)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                // Phương thức thanh toán (VNPAY / COD)
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("Phương thức thanh toán", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))

                    val vnpaySelected = selectedPaymentMethod == "VNPAY"
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (vnpaySelected) 1.5.dp else 1.dp,
                            if (vnpaySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (vnpaySelected) {
                                MaterialTheme.hcSemanticColors.successContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPaymentMethod = "VNPAY" }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = vnpaySelected,
                                onClick = { selectedPaymentMethod = "VNPAY" }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Thanh toán VNPay",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Thanh toán trực tuyến qua VNPAY QR / ATM / Visa",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val codSelected = selectedPaymentMethod == "COD" && codAvailableNow
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (codSelected) 1.5.dp else 1.dp,
                            if (codSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                codSelected -> MaterialTheme.hcSemanticColors.successContainer
                                !codAvailableNow -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = codAvailableNow) { selectedPaymentMethod = "COD" }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = codSelected,
                                enabled = codAvailableNow,
                                onClick = { if (codAvailableNow) selectedPaymentMethod = "COD" }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Thanh toán khi nhận hàng (COD)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (codAvailableNow) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = when {
                                        attachInstallNow -> "Không áp dụng COD cho đơn có yêu cầu lắp đặt"
                                        !codEnabled -> "Tạm ngưng hỗ trợ thanh toán khi nhận hàng"
                                        else -> "Trả tiền trực tiếp khi nhận đủ hàng"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(30.dp))
                }
            }
        }
        }
    }
}

internal data class InstallationCheckoutPricing(
    val resolved: Boolean,
    val fee: Long?,
    val blockingReason: String? = null
)

internal fun evaluateInstallationCheckoutPricing(
    attachInstallNow: Boolean,
    loading: Boolean,
    loadError: String?,
    offering: ServiceOfferingItemDto?
): InstallationCheckoutPricing {
    if (!attachInstallNow) {
        return InstallationCheckoutPricing(resolved = true, fee = 0L)
    }
    if (loading) {
        return InstallationCheckoutPricing(resolved = false, fee = null)
    }
    if (loadError != null || offering == null) {
        return InstallationCheckoutPricing(
            resolved = false,
            fee = null,
            blockingReason = loadError ?: "Không thể xác minh đơn giá dịch vụ lắp đặt."
        )
    }
    if (offering.priceType.equals("QUOTE_REQUIRED", ignoreCase = true)) {
        return InstallationCheckoutPricing(
            resolved = false,
            fee = null,
            blockingReason = "Dịch vụ lắp đặt yêu cầu khảo sát báo giá nên không thể thanh toán cố định cùng đơn hàng."
        )
    }
    val authoritativePrice = offering.basePrice
    if (authoritativePrice == null || authoritativePrice < 0L) {
        return InstallationCheckoutPricing(
            resolved = false,
            fee = null,
            blockingReason = "Dịch vụ lắp đặt chưa có đơn giá cố định từ hệ thống."
        )
    }
    return InstallationCheckoutPricing(resolved = true, fee = authoritativePrice)
}
