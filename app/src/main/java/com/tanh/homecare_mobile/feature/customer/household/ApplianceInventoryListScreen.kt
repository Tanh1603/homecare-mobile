package com.tanh.homecare_mobile.feature.customer.household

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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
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
                                                fontSize = 11.sp,
                                                color = badgeColor,
                                                fontWeight = FontWeight.Medium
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
