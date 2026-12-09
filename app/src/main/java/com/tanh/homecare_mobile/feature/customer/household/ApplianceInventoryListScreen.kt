package com.tanh.homecare_mobile.feature.customer.household

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showHouseholdSheet by remember { mutableStateOf(false) }
    var showCreateHouseholdDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }
    var selectedStatusFilter by remember { mutableStateOf("ACTIVE") }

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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = HcSpacing.sm)
                        )
                        if (uiState.selectedHousehold != null) {
                            Button(
                                onClick = {
                                    uiState.selectedHousehold?.let { onNavigateToAddAppliance(it.id) }
                                },
                                shape = RoundedCornerShape(HcRadius.md),
                                contentPadding = PaddingValues(horizontal = HcSpacing.md, vertical = HcSpacing.sm),
                                modifier = Modifier.heightIn(min = HcTouchTarget.minSize)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Thêm thiết bị",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HcRadius.md))
                            .background(scheme.surfaceVariant.copy(alpha = 0.55f))
                            .clickable { showHouseholdSheet = true }
                            .heightIn(min = HcTouchTarget.minSize)
                            .padding(horizontal = HcSpacing.md, vertical = HcSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(HcSpacing.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = uiState.selectedHousehold?.name ?: "Chưa chọn ngôi nhà",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Đổi nhà",
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = uiState.selectedHousehold?.address ?: "Bấm vào để chọn hoặc thêm nhà mới",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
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
                verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
            ) {
                item(key = "devices-filters-band") {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.primaryContainer,
                        selectedLabelColor = scheme.onPrimaryContainer
                    )
                    Surface(color = scheme.surface) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = HcSpacing.base, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                            ) {
                                items(statusOptions) { (key, label) ->
                                    FilterChip(
                                        selected = selectedStatusFilter == key,
                                        onClick = { selectedStatusFilter = key },
                                        shape = CircleShape,
                                        colors = chipColors,
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.basicMarquee()
                                            )
                                        }
                                    )
                                }
                            }

                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = HcSpacing.base, end = HcSpacing.base, bottom = HcSpacing.sm),
                                horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                            ) {
                                items(filterOptions) { (key, label) ->
                                    FilterChip(
                                        selected = selectedCategoryFilter == key,
                                        onClick = { selectedCategoryFilter = key },
                                        shape = CircleShape,
                                        colors = chipColors,
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.basicMarquee()
                                            )
                                        }
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = HcSpacing.base, end = HcSpacing.base, bottom = HcSpacing.sm)
                            ) {
                                OutlinedButton(
                                    onClick = { onNavigateToMaintenanceBooking(null) },
                                    shape = RoundedCornerShape(HcRadius.md),
                                    border = BorderStroke(1.dp, scheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = HcTouchTarget.minSize)
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Bảo dưỡng định kỳ",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.basicMarquee()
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
                                shape = RoundedCornerShape(HcRadius.lg),
                                colors = CardDefaults.cardColors(containerColor = scheme.surface),
                                border = BorderStroke(1.dp, scheme.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = HcSpacing.base)
                                    .clickable { onNavigateToApplianceDetail(dev.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(HcSpacing.base),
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
                                    }

                                    Spacer(Modifier.width(14.dp))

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
                                            }
                                            val badgeText = when {
                                                dev.isArchived -> "Đã lưu trữ (chỉ đọc)"
                                                dev.isManualOrigin -> "Đăng ký thủ công"
                                                else -> "Thiết bị có bảo hành điện tử"
                                            }
                                            Icon(
                                                Icons.Default.Security,
                                                contentDescription = null,
                                                tint = badgeColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = badgeText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = badgeColor
                                            )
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
            }
        }
    }
}
