package com.tanh.homecare_mobile.feature.customer.household

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import com.tanh.homecare_mobile.ui.components.HcErrorView
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.theme.HcElevation
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.HcTypography
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApplianceInventoryListScreen(
    viewModel: HouseholdViewModel,
    onNavigateToAddAppliance: (householdId: String) -> Unit,
    onNavigateToApplianceDetail: (deviceId: String) -> Unit,
    onNavigateToMaintenanceBooking: (deviceId: String?) -> Unit,
    onManageAddressesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val snackbarHostState = remember { SnackbarHostState() }
    var showHouseholdSheet by remember { mutableStateOf(false) }
    var showCreateHouseholdDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedStatusFilter by rememberSaveable { mutableStateOf("ACTIVE") }
    var showStatusMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadAddresses()
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    if (showHouseholdSheet) {
        HouseholdSelectionModalBottomSheet(
            sheetState = sheetState,
            households = uiState.households,
            selectedHouseholdId = uiState.selectedHousehold?.id,
            onSelectHousehold = { home ->
                viewModel.selectHousehold(home)
            },
            onAddNewHouseholdClick = {
                showCreateHouseholdDialog = true
            },
            onDismissRequest = { showHouseholdSheet = false }
        )
    }

    if (showCreateHouseholdDialog) {
        CreateHouseholdDialog(
            savedAddresses = uiState.addresses,
            isSubmitting = uiState.isCreatingHousehold,
            onManageAddressesClick = onManageAddressesClick,
            onDismissRequest = {
                if (!uiState.isCreatingHousehold) {
                    showCreateHouseholdDialog = false
                }
            },
            onConfirm = { name, defaultServiceAddressId ->
                viewModel.createHousehold(
                    name = name,
                    defaultServiceAddressId = defaultServiceAddressId,
                    onComplete = {
                        showCreateHouseholdDialog = false
                    }
                )
            }
        )
    }

    val statusOptions = remember {
        listOf(
            "ACTIVE" to "Đang dùng",
            "ARCHIVED" to "Đã lưu trữ",
            "ALL" to "Tất cả trạng thái"
        )
    }
    val categoryOptions = remember {
        listOf("ALL" to "Tất cả loại") + HOUSEHOLD_DEVICE_CATEGORIES.map { it.code to it.labelVi }
    }

    val selectedStatusLabel = statusOptions.firstOrNull { it.first == selectedStatusFilter }?.second ?: "Đang dùng"
    val selectedCategoryLabel = categoryOptions.firstOrNull { it.first == selectedCategoryFilter }?.second ?: "Tất cả loại"

    val filteredDevices = remember(uiState.devices, selectedStatusFilter, selectedCategoryFilter) {
        uiState.devices.filter { dev ->
            val matchesStatus = when (selectedStatusFilter) {
                "ACTIVE" -> !dev.isArchived
                "ARCHIVED" -> dev.isArchived
                else -> true
            }
            val matchesCategory = selectedCategoryFilter == "ALL" ||
                dev.deviceType.equals(selectedCategoryFilter, ignoreCase = true)
            matchesStatus && matchesCategory
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        val scheme = MaterialTheme.colorScheme
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background)
                .padding(paddingValues)
        ) {
            // Header chọn nhà
            val scheme = MaterialTheme.colorScheme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.primary)
                    .clickable { showHouseholdSheet = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(scheme.onPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = scheme.onPrimary
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = uiState.selectedHousehold?.name ?: "Chưa chọn ngôi nhà",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = scheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Đổi nhà",
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = uiState.selectedHousehold?.address ?: "Bấm vào để chọn hoặc thêm nhà mới",
                        fontSize = 12.sp,
                        color = scheme.onPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val filteredDevices = uiState.devices.filter { dev ->
                val matchesStatus = when (selectedStatusFilter) {
                    "ACTIVE" -> !dev.isArchived
                    "ARCHIVED" -> dev.isArchived
                    else -> true
                }
                val matchesCategory = selectedCategoryFilter == "ALL" || dev.deviceType == selectedCategoryFilter
                matchesStatus && matchesCategory
            }

            val showAddDeviceTopButton = filteredDevices.isNotEmpty()
            val statusOptions = listOf(
                "ACTIVE" to "Đang sử dụng",
                "ARCHIVED" to "Đã lưu trữ",
                "ALL" to "Tất cả"
            )
            val filterOptions = listOf(
                "ALL" to "Tất cả loại",
                "AIR_CONDITIONER" to "Máy lạnh",
                "REFRIGERATOR" to "Tủ lạnh",
                "WASHING_MACHINE" to "Máy giặt",
                "WATER_PURIFIER" to "Lọc nước",
                "WATER_HEATER" to "Bình nóng lạnh"
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.background),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Thanh tác vụ cùng màu header (cuộn theo danh sách)
                item(key = "devices-actions-band") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(scheme.primary)
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showAddDeviceTopButton) {
            Surface(color = scheme.surface) {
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
                            text = "Thiết bị gia đình",
                            style = MaterialTheme.typography.headlineLarge,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = HcSpacing.sm)
                        )
                        if (uiState.selectedHousehold != null) {
                            Button(
                                onClick = {
                                    uiState.selectedHousehold?.let { onNavigateToAddAppliance(it.id) }
                                },
                                enabled = uiState.selectedHousehold != null,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.surface,
                                    contentColor = scheme.primary
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Thêm thiết bị", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        OutlinedButton(
                            onClick = { onNavigateToMaintenanceBooking(null) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, scheme.onPrimary.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bảo dưỡng định kỳ", fontSize = 13.sp)
                        }
                    }
                }

                // Dải bộ lọc nền surface phân tách rõ khối header xanh với danh sách
                item(key = "devices-filters-band") {
                    Surface(color = scheme.surface) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(statusOptions) { (key, label) ->
                                    FilterChip(
                                        selected = selectedStatusFilter == key,
                                        onClick = { selectedStatusFilter = key },
                                        label = { Text(label, fontSize = 12.sp) }
                                    )
                                }
                            }

                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filterOptions) { (key, label) ->
                                    FilterChip(
                                        selected = selectedCategoryFilter == key,
                                        onClick = { selectedCategoryFilter = key },
                                        label = { Text(label, fontSize = 12.sp) }
                                    )
                                }
                            }

                            HorizontalDivider(color = scheme.outlineVariant)
                        }
                    }
                }

                when {
                    uiState.isLoading -> {
                        item(key = "devices-loading") {
                            HcListSkeleton(
                                itemCount = 4,
                                itemHeight = 88.dp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                    uiState.selectedHousehold == null -> {
                        item(key = "devices-no-household") {
                            HcEmptyState(
                                icon = Icons.Default.LocationOn,
                                title = "Chưa có ngôi nhà nào",
                                description = "Tạo ngôi nhà đầu tiên để quản lý thiết bị, bảo hành và lịch bảo dưỡng định kỳ.",
                                actionLabel = "Thêm ngôi nhà mới",
                                onActionClick = { showCreateHouseholdDialog = true }
                            )
                        }
                    }
                    filteredDevices.isEmpty() -> {
                        item(key = "devices-empty") {
                            HcEmptyState(
                                icon = Icons.Default.Devices,
                                title = "Chưa có thiết bị nào trong ngôi nhà này",
                                description = "Thêm thiết bị mới để theo dõi bảo hành điện tử chính hãng và nhận cảnh báo bảo dưỡng thông minh từ HomeCare.",
                                actionLabel = "Thêm thiết bị ngay",
                                onActionClick = {
                                    uiState.selectedHousehold?.let { onNavigateToAddAppliance(it.id) }
                                }
                            )
                        }
                    }
                    else -> {
                        items(filteredDevices, key = { it.id }) { dev ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = scheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clickable { onNavigateToApplianceDetail(dev.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dev.brand.take(2).uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = HcSpacing.base, vertical = HcSpacing.sm),
                                modifier = Modifier
                                    .heightIn(min = HcTouchTarget.minSize)
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "Thêm thiết bị"
                                    }
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(HcSpacing.xs))
                                Text(
                                    text = "Thêm",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    // Compact current-household selector card
                    Surface(
                        shape = RoundedCornerShape(HcRadius.lg),
                        color = scheme.surface,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HcRadius.lg))
                            .clickable { showHouseholdSheet = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = HcTouchTarget.minSize)
                                .padding(horizontal = HcSpacing.md, vertical = HcSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(HcRadius.md))
                                    .background(scheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Home,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(HcSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ngôi nhà hiện tại",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                                Text(
                                    text = uiState.selectedHousehold?.name ?: "Chưa chọn ngôi nhà",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.selectedHousehold?.address ?: "Nhấn để chọn hoặc thêm nhà mới",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(HcSpacing.xs))
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = "Đổi ngôi nhà",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dev.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = if (dev.isArchived) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        val modelSuffix = dev.model?.takeIf { it.isNotBlank() }?.let { " • Model: $it" } ?: ""
                                        Text(
                                            text = "${dev.brand}$modelSuffix",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val badgeColor = when {
                                                dev.isArchived -> MaterialTheme.colorScheme.outline
                                                dev.isManualOrigin -> MaterialTheme.colorScheme.secondary
                                                else -> MaterialTheme.hcSemanticColors.success
                    // Single compact filter row (status + 8 categories)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            FilterDropdownTrigger(
                                label = selectedStatusLabel,
                                contentDescription = "Lọc trạng thái: $selectedStatusLabel",
                                onClick = { showStatusMenu = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = showStatusMenu,
                                onDismissRequest = { showStatusMenu = false }
                            ) {
                                statusOptions.forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
                                        trailingIcon = if (selectedStatusFilter == key) {
                                            {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = scheme.primary
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            selectedStatusFilter = key
                                            showStatusMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1.25f)) {
                            FilterDropdownTrigger(
                                label = selectedCategoryLabel,
                                contentDescription = "Lọc loại thiết bị: $selectedCategoryLabel",
                                onClick = { showCategoryMenu = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = showCategoryMenu,
                                onDismissRequest = { showCategoryMenu = false }
                            ) {
                                categoryOptions.forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
                                        trailingIcon = if (selectedCategoryFilter == key) {
                                            {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = scheme.primary
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            selectedCategoryFilter = key
                                            showCategoryMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = scheme.outlineVariant)

            val isRefreshing = (uiState.isLoading && uiState.households.isNotEmpty()) ||
                (uiState.isLoadingDevices && uiState.devices.isNotEmpty())

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    val activeHouseholdId = uiState.selectedHousehold?.id
                    if (activeHouseholdId != null && uiState.householdsError == null) {
                        viewModel.loadDevices(activeHouseholdId)
                    } else {
                        viewModel.loadHouseholds()
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    uiState.isLoading && uiState.households.isEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(HcSpacing.base)
                        ) {
                            item(key = "devices-loading-households") {
                                HcListSkeleton(itemCount = 4, itemHeight = 84.dp)
                            }
                        }
                    }

                    uiState.householdsError != null && uiState.households.isEmpty() -> {
                        HcErrorView(
                            message = uiState.householdsError.orEmpty(),
                            onRetry = { viewModel.loadHouseholds() }
                        )
                    }

                    uiState.selectedHousehold == null -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(HcSpacing.base)
                        ) {
                            item(key = "devices-no-household") {
                                HcEmptyState(
                                    icon = Icons.Default.LocationOn,
                                    title = "Chưa có ngôi nhà nào",
                                    description = "Tạo ngôi nhà đầu tiên để quản lý thiết bị, bảo hành và lịch bảo dưỡng định kỳ.",
                                    actionLabel = "Thêm ngôi nhà mới",
                                    onActionClick = { showCreateHouseholdDialog = true }
                                )
                            }
                        }
                    }

                    uiState.isLoadingDevices && uiState.devices.isEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(HcSpacing.base)
                        ) {
                            item(key = "devices-loading-list") {
                                HcListSkeleton(itemCount = 4, itemHeight = 84.dp)
                            }
                        }
                    }

                    uiState.devicesError != null && uiState.devices.isEmpty() -> {
                        HcErrorView(
                            message = uiState.devicesError.orEmpty(),
                            onRetry = { uiState.selectedHousehold?.let { viewModel.loadDevices(it.id) } }
                        )
                    }

                    uiState.devices.isEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(HcSpacing.base)
                        ) {
                            item(key = "devices-empty") {
                                HcEmptyState(
                                    icon = Icons.Default.Devices,
                                    title = "Chưa có thiết bị nào trong ngôi nhà này",
                                    description = "Thêm thiết bị mới để theo dõi bảo hành và nhắc bảo dưỡng định kỳ từ HomeCare.",
                                    actionLabel = "Thêm thiết bị ngay",
                                    onActionClick = {
                                        uiState.selectedHousehold?.let { onNavigateToAddAppliance(it.id) }
                                    }
                                )
                            }
                        }
                    }

                    filteredDevices.isEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(HcSpacing.base)
                        ) {
                            item(key = "devices-filtered-empty") {
                                HcEmptyState(
                                    icon = Icons.Default.Devices,
                                    title = "Không có thiết bị khớp bộ lọc",
                                    description = "Thử đổi bộ lọc trạng thái hoặc loại thiết bị để xem danh sách đầy đủ.",
                                    actionLabel = "Đặt lại bộ lọc",
                                    onActionClick = {
                                        selectedStatusFilter = "ACTIVE"
                                        selectedCategoryFilter = "ALL"
                                    }
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                horizontal = HcSpacing.base,
                                vertical = HcSpacing.md
                            ),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
                        ) {
                            if (uiState.devicesError != null || uiState.householdsError != null) {
                                item(key = "devices-refresh-error-banner") {
                                    Surface(
                                        shape = RoundedCornerShape(HcRadius.md),
                                        color = scheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = HcSpacing.md, vertical = HcSpacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = uiState.devicesError ?: uiState.householdsError.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onErrorContainer,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = HcSpacing.sm)
                                            )
                                            TextButton(
                                                onClick = {
                                                    uiState.selectedHousehold?.let { viewModel.loadDevices(it.id) }
                                                        ?: viewModel.loadHouseholds()
                                                },
                                                modifier = Modifier.heightIn(min = HcTouchTarget.minSize)
                                            ) {
                                                Text("Thử lại", color = scheme.onErrorContainer)
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "devices-summary-and-maintenance") {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${filteredDevices.size} thiết bị",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                    TextButton(
                                        onClick = { onNavigateToMaintenanceBooking(null) },
                                        contentPadding = PaddingValues(horizontal = HcSpacing.sm, vertical = HcSpacing.xs),
                                        modifier = Modifier.heightIn(min = HcTouchTarget.minSize)
                                    ) {
                                        Icon(
                                            Icons.Default.Build,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(HcSpacing.xs))
                                        Text(
                                            text = "Bảo dưỡng định kỳ",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }

                            items(filteredDevices, key = { it.id }) { dev ->
                                DeviceInventoryCard(
                                    device = dev,
                                    onClick = { onNavigateToApplianceDetail(dev.id) }
                                )
                            }

                            item(key = "devices-bottom-spacer") {
                                Spacer(Modifier.height(HcSpacing.sm))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterDropdownTrigger(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(HcRadius.md),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(HcRadius.md))
            .clickable(onClick = onClick)
            .heightIn(min = HcTouchTarget.minSize)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HcSpacing.md, vertical = HcSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = HcSpacing.xs)
            )
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DeviceInventoryCard(
    device: DeviceDto,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.hcSemanticColors
    val modelSuffix = device.model?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
    val statusLabel = when {
        device.isArchived -> "Đã lưu trữ"
        !device.isManualOrigin -> "Có bảo hành điện tử"
        else -> "Đang sử dụng"
    }
    val statusBg = when {
        device.isArchived -> scheme.surfaceVariant
        !device.isManualOrigin -> semantic.infoContainer
        else -> semantic.successContainer
    }
    val statusFg = when {
        device.isArchived -> scheme.onSurfaceVariant
        !device.isManualOrigin -> semantic.info
        else -> semantic.success
    }

    Card(
        shape = RoundedCornerShape(HcRadius.lg),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = HcElevation.none),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HcSpacing.base),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(HcRadius.md))
                    .background(if (device.isArchived) scheme.surfaceVariant else scheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = deviceCategoryIcon(device.deviceType),
                    contentDescription = null,
                    tint = if (device.isArchived) scheme.onSurfaceVariant else scheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(HcSpacing.md))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
            ) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (device.isArchived) scheme.onSurfaceVariant else scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${device.displayTypeVi} · ${device.brand}$modelSuffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(HcRadius.sm),
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        style = HcTypography.badgeLabel,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                    )
                }
            }

            Spacer(Modifier.width(HcSpacing.sm))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant
            )
        }
    }
}

internal fun deviceCategoryIcon(deviceType: String): ImageVector =
    when (deviceType.trim().uppercase()) {
        "AIR_CONDITIONER" -> Icons.Default.AcUnit
        "WASHING_MACHINE" -> Icons.Default.LocalLaundryService
        "REFRIGERATOR" -> Icons.Default.Kitchen
        "WATER_PURIFIER" -> Icons.Default.WaterDrop
        "WATER_HEATER" -> Icons.Default.Thermostat
        "ELECTRICAL" -> Icons.Default.Bolt
        "PLUMBING" -> Icons.Default.Plumbing
        else -> Icons.Default.Devices
    }
