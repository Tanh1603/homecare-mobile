package com.tanh.homecare_mobile.feature.customer.household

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import com.tanh.homecare_mobile.ui.theme.HcBrandPrimary
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcLightBorder
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusInfoContainer
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccessContainer
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressBookScreen(
    viewModel: HouseholdViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadAddresses()
        viewModel.loadProvinces()
    }

    AddressBookContent(
        addresses = uiState.addresses,
        provinces = uiState.provinces,
        wards = uiState.wards,
        isLoading = uiState.isLoadingAddresses,
        isSaving = uiState.isSavingAddress,
        errorMessage = uiState.errorMessage,
        onBackClick = onBackClick,
        onProvinceSelected = { viewModel.loadWards(it.officialCode) },
        onCreateAddress = { req, onDone ->
            viewModel.createAddress(req, onSuccess = { onDone() })
        },
        onSetDefault = { viewModel.setDefaultAddress(it) },
        onDeleteAddress = { viewModel.deleteAddress(it) },
        showAddDialog = showAddDialog,
        onToggleAddDialog = { showAddDialog = it },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressBookContent(
    addresses: List<UserAddressDto>,
    provinces: List<LocationDto>,
    wards: List<LocationDto>,
    isLoading: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    onProvinceSelected: (LocationDto) -> Unit,
    onCreateAddress: (CreateUserAddressRequest, onDone: () -> Unit) -> Unit,
    onSetDefault: (String) -> Unit,
    onDeleteAddress: (String) -> Unit,
    showAddDialog: Boolean,
    onToggleAddDialog: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteAddress by remember { mutableStateOf<UserAddressDto?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Sổ địa chỉ", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        if (addresses.isNotEmpty()) {
                            Text(
                                text = "${addresses.size} địa chỉ đã lưu",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.size(HcTouchTarget.iconButton)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onToggleAddDialog(true) },
                icon = { Icon(Icons.Default.Add, contentDescription = "Thêm địa chỉ") },
                text = { Text("Thêm địa chỉ", fontWeight = FontWeight.SemiBold) },
                containerColor = HcBrandPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(HcRadius.lg),
                modifier = Modifier.semantics { testTag = "fab_add_address" }
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                addresses.isEmpty() -> {
                    HcEmptyState(
                        icon = Icons.Default.LocationOn,
                        title = "Chưa có địa chỉ nào",
                        description = "Thêm địa chỉ nhận hàng hoặc sửa chữa để đặt lịch và thanh toán nhanh hơn.",
                        actionLabel = "Thêm địa chỉ mới",
                        onActionClick = { onToggleAddDialog(true) },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(HcSpacing.base),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.md),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (!errorMessage.isNullOrBlank()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(HcRadius.md),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errorMessage,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(HcSpacing.md)
                                    )
                                }
                            }
                        }
                        items(addresses, key = { it.id }) { addr ->
                            UserAddressCard(
                                address = addr,
                                onSetDefault = { onSetDefault(addr.id) },
                                onDeleteClick = { pendingDeleteAddress = addr }
                            )
                        }
                        item { Spacer(Modifier.height(84.dp)) }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAddressBottomSheet(
            provinces = provinces,
            wards = wards,
            isSubmitting = isSaving,
            onProvinceSelected = onProvinceSelected,
            onDismiss = { onToggleAddDialog(false) },
            onConfirm = { req ->
                onCreateAddress(req) { onToggleAddDialog(false) }
            }
        )
    }

    pendingDeleteAddress?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAddress = null },
            title = { Text("Xóa địa chỉ?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Địa chỉ \"${target.label}\" sẽ bị ẩn khỏi Sổ địa chỉ. Các đơn hàng và lịch đặt trước đây vẫn được giữ nguyên.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteAddress = null
                        onDeleteAddress(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAddress = null }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun UserAddressCard(
    address: UserAddressDto,
    onSetDefault: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val labelIcon = when {
        address.label.contains("công ty", ignoreCase = true) ||
            address.label.contains("văn phòng", ignoreCase = true) -> Icons.Default.Business
        address.label.contains("nhà", ignoreCase = true) -> Icons.Default.Home
        else -> Icons.Default.LocationOn
    }

    Card(
        shape = RoundedCornerShape(HcRadius.lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (address.defaultShipping) {
            BorderStroke(1.5.dp, HcBrandPrimary)
        } else {
            BorderStroke(1.dp, HcLightBorder)
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (address.defaultShipping) HcElevation.card else HcElevation.none),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(HcSpacing.base)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (address.defaultShipping) HcStatusInfoContainer else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = labelIcon,
                            contentDescription = null,
                            tint = if (address.defaultShipping) HcBrandPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(HcSpacing.md))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(address.label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            if (address.defaultShipping) {
                                Spacer(Modifier.width(HcSpacing.sm))
                                Surface(
                                    color = HcStatusInfoContainer,
                                    shape = RoundedCornerShape(HcRadius.full)
                                ) {
                                    Text(
                                        text = "Mặc định",
                                        color = HcBrandPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${address.recipientName} · ${address.phoneNumber}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(HcTouchTarget.iconButton)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Xóa địa chỉ",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(HcSpacing.md))
            Text(
                text = address.formattedAddress,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            val hasGps = address.latitude != null && address.longitude != null
            if (hasGps || !address.defaultShipping) {
                Spacer(Modifier.height(HcSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasGps) {
                        Surface(
                            color = HcStatusSuccessContainer,
                            shape = RoundedCornerShape(HcRadius.full)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.MyLocation,
                                    contentDescription = null,
                                    tint = HcStatusSuccess,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Đã gắn tọa độ GPS",
                                    color = HcStatusSuccess,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    if (!address.defaultShipping) {
                        OutlinedButton(
                            onClick = onSetDefault,
                            shape = RoundedCornerShape(HcRadius.sm),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Đặt mặc định", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAddressBottomSheet(
    provinces: List<LocationDto>,
    wards: List<LocationDto>,
    isSubmitting: Boolean,
    onProvinceSelected: (LocationDto) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (CreateUserAddressRequest) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf("Nhà riêng") }
    var recipientName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var addressLine by remember { mutableStateOf("") }
    var selectedProvince by remember { mutableStateOf<LocationDto?>(null) }
    var selectedWard by remember { mutableStateOf<LocationDto?>(null) }
    var provinceExpanded by remember { mutableStateOf(false) }
    var wardExpanded by remember { mutableStateOf(false) }
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }
    var defaultShipping by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = HcRadius.xl, topEnd = HcRadius.xl),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HcSpacing.lg)
                .padding(bottom = HcSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
        ) {
            Text("Thêm địa chỉ mới", fontWeight = FontWeight.Bold, fontSize = 19.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                listOf("Nhà riêng", "Công ty", "Nhà ba mẹ").forEach { preset ->
                    FilterChip(
                        selected = label == preset,
                        onClick = { label = preset },
                        label = { Text(preset, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HcStatusInfoContainer,
                            selectedLabelColor = HcBrandPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Nhãn gợi nhớ *") },
                singleLine = true,
                shape = RoundedCornerShape(HcRadius.md),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text("Người nhận *") },
                    singleLine = true,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Số điện thoại *") },
                    singleLine = true,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = HcLightBorder)
            Text(
                text = "Khu vực hành chính",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ExposedDropdownMenuBox(
                expanded = provinceExpanded,
                onExpandedChange = { provinceExpanded = !provinceExpanded }
            ) {
                OutlinedTextField(
                    value = selectedProvince?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tỉnh / Thành phố *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded) },
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = provinceExpanded,
                    onDismissRequest = { provinceExpanded = false }
                ) {
                    provinces.forEach { province ->
                        DropdownMenuItem(
                            text = { Text(province.name) },
                            onClick = {
                                selectedProvince = province
                                selectedWard = null
                                provinceExpanded = false
                                onProvinceSelected(province)
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = wardExpanded,
                onExpandedChange = {
                    if (selectedProvince != null) wardExpanded = !wardExpanded
                }
            ) {
                OutlinedTextField(
                    value = selectedWard?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    enabled = selectedProvince != null,
                    label = { Text("Phường / Xã *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = wardExpanded) },
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = selectedProvince != null)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = wardExpanded,
                    onDismissRequest = { wardExpanded = false }
                ) {
                    wards.forEach { ward ->
                        DropdownMenuItem(
                            text = { Text(ward.name) },
                            onClick = {
                                selectedWard = ward
                                wardExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = addressLine,
                onValueChange = { addressLine = it },
                label = { Text("Số nhà, tên đường *") },
                shape = RoundedCornerShape(HcRadius.md),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text("Vĩ độ (tuỳ chọn)") },
                    singleLine = true,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lngText,
                    onValueChange = { lngText = it },
                    label = { Text("Kinh độ (tuỳ chọn)") },
                    singleLine = true,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Đặt làm địa chỉ mặc định", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Switch(checked = defaultShipping, onCheckedChange = { defaultShipping = it })
            }

            if (!validationError.isNullOrBlank()) {
                Text(validationError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HcSpacing.md)
            ) {
                OutlinedButton(
                    enabled = !isSubmitting,
                    onClick = onDismiss,
                    shape = RoundedCornerShape(HcRadius.md),
                    modifier = Modifier
                        .weight(1f)
                        .height(HcTouchTarget.buttonHeight)
                ) {
                    Text("Hủy")
                }
                Button(
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(HcRadius.md),
                    colors = ButtonDefaults.buttonColors(containerColor = HcBrandPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(HcTouchTarget.buttonHeight),
                    onClick = {
                        val ward = selectedWard
                        val lat = latText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                        val lng = lngText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                        val hasPartialGps = (latText.isNotBlank() != lngText.isNotBlank()) ||
                            (latText.isNotBlank() && (lat == null || lng == null))
                        when {
                            label.isBlank() || recipientName.isBlank() || phoneNumber.isBlank() || addressLine.isBlank() ->
                                validationError = "Vui lòng điền đầy đủ thông tin bắt buộc."
                            ward == null ->
                                validationError = "Vui lòng chọn Tỉnh/Thành phố và Phường/Xã."
                            hasPartialGps ->
                                validationError = "Vui lòng nhập đủ cặp Vĩ độ và Kinh độ hợp lệ."
                            lat != null && (lat < -90.0 || lat > 90.0 || lng!! < -180.0 || lng > 180.0) ->
                                validationError = "Tọa độ GPS nằm ngoài phạm vi hợp lệ."
                            else -> {
                                validationError = null
                                onConfirm(
                                    CreateUserAddressRequest(
                                        label = label.trim(),
                                        recipientName = recipientName.trim(),
                                        phoneNumber = phoneNumber.trim(),
                                        addressLine = addressLine.trim(),
                                        locationCode = ward.officialCode,
                                        latitude = lat,
                                        longitude = lng,
                                        defaultShipping = defaultShipping
                                    )
                                )
                            }
                        }
                    }
                ) {
                    Text(if (isSubmitting) "Đang lưu..." else "Lưu địa chỉ", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SavedAddressSelector(
    addresses: List<UserAddressDto>,
    selectedAddressId: String?,
    onSelectAddress: (UserAddressDto?) -> Unit,
    onManageAddressesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Chọn từ Sổ địa chỉ", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            TextButton(onClick = onManageAddressesClick) {
                Text("Quản lý", fontWeight = FontWeight.SemiBold)
            }
        }
        addresses.forEach { addr ->
            val selected = addr.id == selectedAddressId
            Card(
                shape = RoundedCornerShape(HcRadius.md),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) HcBrandPrimary else HcLightBorder
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) HcStatusInfoContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectAddress(addr) }
            ) {
                Row(
                    modifier = Modifier.padding(HcSpacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = if (selected) HcBrandPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(HcSpacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${addr.label} · ${addr.recipientName}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            if (addr.defaultShipping) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Mặc định",
                                    color = HcBrandPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = addr.formattedAddress,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        FilterChip(
            selected = selectedAddressId == null,
            onClick = { onSelectAddress(null) },
            leadingIcon = {
                Icon(Icons.Default.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text("Nhập địa chỉ khác", fontSize = 12.sp) }
        )
    }
}
