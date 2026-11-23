package com.tanh.homecare_mobile.feature.customer.household

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.tanh.homecare_mobile.ui.components.HcStatusBadge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplianceDetailScreen(
    deviceId: String,
    viewModel: HouseholdViewModel,
    onBackClick: () -> Unit,
    onClaimWarrantyClick: (deviceId: String, warrantyId: String) -> Unit,
    onBookMaintenanceClick: (deviceId: String) -> Unit,
    onBuyCompatiblePartClick: (
        product: com.tanh.homecare_mobile.feature.customer.commerce.ProductDto,
        deviceId: String
    ) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(deviceId) {
        viewModel.loadDeviceDetail(deviceId)
    }

    val device = uiState.selectedDevice
    val warranties = uiState.warranties
    val careRecords = uiState.careRecords
    val schedules = uiState.maintenanceSchedules

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(device?.name ?: "Chi tiết thiết bị") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier
    ) { paddingValues ->
        if (device == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Header tóm tắt thiết bị
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = device.brand.take(2).uppercase(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(Modifier.width(14.dp))

                    Column {
                        Text(
                            text = device.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${device.brand} • ${device.model}",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    }
                }

                PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Thông tin", fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Bảo hành", fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTabIndex == 2,
                        onClick = { selectedTabIndex = 2 },
                        text = { Text("Nhật ký", fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedTabIndex == 3,
                        onClick = { selectedTabIndex = 3 },
                        text = { Text("Định kỳ", fontSize = 13.sp) }
                    )
                }

                when (selectedTabIndex) {
                    0 -> ApplianceInfoTab(
                        device = device,
                        warranties = warranties,
                        lifecycle = uiState.lifecycle,
                        compatibleParts = uiState.compatibleParts,
                        onRebookClick = { onBookMaintenanceClick(device.id) },
                        onBuyCompatiblePartClick = { product ->
                            onBuyCompatiblePartClick(product, device.id)
                        }
                    )
                    1 -> ApplianceWarrantyTab(
                        deviceId = device.id,
                        warranties = warranties,
                        onClaimWarrantyClick = onClaimWarrantyClick
                    )
                    2 -> ApplianceCareRecordsTab(
                        careRecords = careRecords,
                        onBookRepairClick = { onBookMaintenanceClick(device.id) }
                    )
                    3 -> ApplianceMaintenanceTab(
                        schedules = schedules,
                        onCompleteSchedule = { scheduleId ->
                            viewModel.completeMaintenanceSchedule(device.id, scheduleId)
                        },
                        onBookMaintenanceClick = { onBookMaintenanceClick(device.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplianceInfoTab(
    device: DeviceDto,
    warranties: List<WarrantyDto>,
    lifecycle: DeviceLifecycleDto?,
    compatibleParts: List<CompatiblePartRecommendationDto>,
    onRebookClick: () -> Unit,
    onBuyCompatiblePartClick: (com.tanh.homecare_mobile.feature.customer.commerce.ProductDto) -> Unit
) {
    val autoWarranty = warranties.firstOrNull { it.isAutoActivated }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (lifecycle != null) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Vòng đời thiết bị", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        InfoRow("Lắp đặt", formatInstallationStatusVi(lifecycle.installationStatus))
                        InfoRow("Nguồn kích hoạt bảo hành", formatWarrantySourceVi(lifecycle.warrantySource))
                        InfoRow("Đăng ký hãng", formatManufacturerStatusVi(lifecycle.manufacturerRegistrationStatus))
                        if (lifecycle.linkedPartOrders.isNotEmpty()) {
                            InfoRow("Đơn linh kiện liên kết", lifecycle.linkedPartOrders.joinToString())
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onRebookClick) {
                            Text("Đặt lại dịch vụ")
                        }
                    }
                }
            }
        }

        if (compatibleParts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Linh kiện tương thích", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        compatibleParts.forEach { rec ->
                            val isVerified = rec.compatibilityStatus == "VERIFIED_COMPATIBLE"
                            val isIncompatible = rec.compatibilityStatus == "INCOMPATIBLE"
                            val badgeText = when (rec.compatibilityStatus) {
                                "VERIFIED_COMPATIBLE" -> "Tương thích đã xác minh"
                                "INCOMPATIBLE" -> "Không tương thích"
                                else -> "Chưa xác minh tương thích"
                            }
                            val badgeColor = when (rec.compatibilityStatus) {
                                "VERIFIED_COMPATIBLE" -> Color(0xFF1B5E20)
                                "INCOMPATIBLE" -> Color(0xFFB71C1C)
                                else -> Color(0xFF9A3412)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rec.product.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = rec.product.formattedPrice,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = badgeText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = badgeColor
                                )
                                if (!isIncompatible) {
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { onBuyCompatiblePartClick(rec.product) },
                                        enabled = rec.product.inStock
                                    ) {
                                        Text(if (isVerified) "Mua cho thiết bị này" else "Đặt mua (chưa xác minh)")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (autoWarranty != null) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Nguồn gốc: ORDER_AUTO_ACTIVATED",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20),
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Thiết bị mua từ đơn hàng trên HomeCare và đã được kích hoạt bảo hành điện tử chính hãng.",
                                fontSize = 12.sp,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Thông số kỹ thuật", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(12.dp))
                    InfoRow(label = "Loại thiết bị", value = device.displayTypeVi)
                    InfoRow(label = "Hãng sản xuất", value = device.brand)
                    InfoRow(label = "Mã Model", value = device.model)
                    InfoRow(label = "Số Serial (S/N)", value = device.serialNumber ?: "Chưa cập nhật")
                    InfoRow(label = "Ngày mua", value = device.purchaseDate ?: "Chưa rõ")
                    InfoRow(label = "Trạng thái vận hành", value = if (device.status == "ACTIVE") "Đang hoạt động tốt" else "Cần bảo trì")
                }
            }
        }
    }
}

@Composable
private fun ApplianceWarrantyTab(
    deviceId: String,
    warranties: List<WarrantyDto>,
    onClaimWarrantyClick: (deviceId: String, warrantyId: String) -> Unit
) {
    if (warranties.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(60.dp), tint = Color.LightGray)
                Spacer(Modifier.height(16.dp))
                Text("Chưa có hồ sơ bảo hành cho thiết bị này", color = Color.Gray, fontWeight = FontWeight.Medium)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(warranties, key = { it.id }) { war ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (war.isActive) Color(0xFFF1F8E9) else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = war.providerName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (war.isActive) Color(0xFF1B5E20) else Color.DarkGray
                            )
                            Text(
                                text = if (war.isActive) "CÒN HẠN BẢO HÀNH" else "HẾT HẠN",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (war.isActive) Color(0xFF2E7D32) else Color.Gray
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "Thời hạn: Từ ${war.startsOn ?: "---"} đến ${war.endsOn ?: "---"}",
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )

                        if (!war.notes.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Ghi chú: ${war.notes}",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        // Nút yêu cầu bảo hành 0 ₫
                        Button(
                            onClick = { onClaimWarrantyClick(deviceId, war.id) },
                            enabled = war.isActive,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Yêu cầu bảo hành miễn phí 0 ₫", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplianceCareRecordsTab(
    careRecords: List<CareRecordDto>,
    onBookRepairClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Lịch sử chăm sóc & sửa chữa", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            OutlinedButton(onClick = onBookRepairClick, shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.Handyman, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Đặt thợ", fontSize = 12.sp)
            }
        }

        if (careRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Chưa có ghi nhận sửa chữa nào", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(careRecords, key = { it.id }) { cr ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cr.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(cr.displayKindVi, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            if (!cr.notes.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(cr.notes, fontSize = 12.sp, color = Color.DarkGray)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Ngày thực hiện: ${cr.occurredAt ?: "---"}", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplianceMaintenanceTab(
    schedules: List<MaintenanceScheduleDto>,
    onCompleteSchedule: (scheduleId: String) -> Unit,
    onBookMaintenanceClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (schedules.isNotEmpty()) {
            item {
                Text("Lịch bảo dưỡng định kỳ (${schedules.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            items(schedules, key = { it.id }) { ms ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ms.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            HcStatusBadge(status = ms.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Chu kỳ: ${ms.cadenceMonths ?: 6} tháng • Hạn bảo dưỡng: ${ms.dueOn ?: "---"}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ms.status != "COMPLETED") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onCompleteSchedule(ms.id) }) {
                                    Text("Đánh dấu hoàn tất", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFFE65100))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Gợi ý chu kỳ bảo dưỡng",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFBF360C),
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Bảo dưỡng định kỳ 6 tháng một lần giúp máy lạnh tiết kiệm 20% điện năng và tăng tuổi thọ lốc máy.",
                            fontSize = 12.sp,
                            color = Color(0xFFE65100)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onBookMaintenanceClick,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Build, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Đặt lịch bảo dưỡng ngay")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = Color.Gray)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

private fun formatInstallationStatusVi(status: String?): String = when (status) {
    "COMPLETED" -> "Đã hoàn tất lắp đặt"
    "PENDING", "SCHEDULED" -> "Đang chờ lắp đặt"
    else -> status ?: "Chưa cập nhật"
}

private fun formatWarrantySourceVi(source: String?): String = when (source) {
    "INSTALLATION_COMPLETED" -> "Hoàn tất lắp đặt"
    "ORDER_LINE_DELIVERED" -> "Giao hàng đơn hàng"
    "ORDER_AUTO_ACTIVATED" -> "Tự động từ đơn hàng"
    "MANUAL" -> "Tạo thủ công"
    else -> source ?: "Chưa xác định"
}

private fun formatManufacturerStatusVi(status: String?): String = when (status) {
    "VERIFIED" -> "Đã xác minh hãng"
    "EXTERNAL_REQUIRED" -> "Cần đăng ký hãng ngoài"
    "NOT_VERIFIED", null -> "Chưa xác minh hãng"
    else -> status
}
