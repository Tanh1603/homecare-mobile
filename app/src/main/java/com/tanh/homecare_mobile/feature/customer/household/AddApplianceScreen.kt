package com.tanh.homecare_mobile.feature.customer.household

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.ui.components.HcDiscardChangesDialog
import com.tanh.homecare_mobile.ui.components.HcSearchableDropdownField
import com.tanh.homecare_mobile.ui.theme.HcRadius
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddApplianceScreen(
    householdId: String,
    viewModel: HouseholdViewModel,
    onBackClick: () -> Unit,
    onDeviceCreated: (deviceId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState by viewModel.uiState.collectAsState()
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            isSubmitting = false
            snackbarHostState.showSnackbar("Lỗi: $msg")
            viewModel.clearError()
        }
    }

    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var serialNumber by remember { mutableStateOf("") }
    var purchaseDate by remember { mutableStateOf("2026-01-01") }

    val deviceTypes = listOf(
        "AIR_CONDITIONER" to "Điều hòa / Máy lạnh",
        "WASHING_MACHINE" to "Máy giặt",
        "REFRIGERATOR" to "Tủ lạnh",
        "WATER_PURIFIER" to "Máy lọc nước",
        "WATER_HEATER" to "Bình nóng lạnh",
        "ELECTRICAL" to "Điện dân dụng",
        "PLUMBING" to "Nước / Ống nước",
        "OTHER_APPLIANCE" to "Thiết bị gia dụng khác"
    )

    var selectedTypeIndex by remember { mutableStateOf(0) }
    var capacityBtuText by remember { mutableStateOf("") }
    var loadKgText by remember { mutableStateOf("") }
    var refrigerantText by remember { mutableStateOf("") }
    var inverterChoice by remember { mutableStateOf<Boolean?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val selectedTypeCode = deviceTypes[selectedTypeIndex].first

    val hasUnsavedChanges = name.isNotBlank() ||
        brand.isNotBlank() ||
        model.isNotBlank() ||
        serialNumber.isNotBlank() ||
        selectedTypeIndex != 0 ||
        purchaseDate != "2026-01-01" ||
        capacityBtuText.isNotBlank() ||
        loadKgText.isNotBlank() ||
        refrigerantText.isNotBlank() ||
        inverterChoice != null

    val attemptBack: () -> Unit = {
        when {
            isSubmitting -> Unit
            hasUnsavedChanges -> showDiscardDialog = true
            else -> onBackClick()
        }
    }

    BackHandler(enabled = isSubmitting || hasUnsavedChanges) {
        attemptBack()
    }

    if (showDiscardDialog) {
        HcDiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                onBackClick()
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thêm thiết bị mới") },
                navigationIcon = {
                    IconButton(onClick = attemptBack, enabled = !isSubmitting) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Thông tin thiết bị trong nhà",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tên gọi gợi nhớ *") },
                placeholder = { Text("VD: Điều hòa phòng khách") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            // Loại thiết bị Searchable Picker
            HcSearchableDropdownField(
                label = "Loại thiết bị *",
                selectedText = deviceTypes[selectedTypeIndex].second,
                sheetTitle = "Chọn loại thiết bị",
                searchPlaceholder = "Tìm loại thiết bị...",
                items = deviceTypes,
                itemKey = { it.first },
                itemLabel = { it.second },
                selectedKey = deviceTypes[selectedTypeIndex].first,
                enabled = !isSubmitting,
                onSelect = { picked ->
                    val idx = deviceTypes.indexOfFirst { it.first == picked.first }
                    if (idx >= 0) selectedTypeIndex = idx
                }
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Hãng sản xuất *") },
                    placeholder = { Text("VD: Daikin, LG...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Mã Model (tùy chọn)") },
                    placeholder = { Text("VD: FTKC25") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            OutlinedTextField(
                value = serialNumber,
                onValueChange = { serialNumber = it },
                label = { Text("Số Serial / S/N (nếu có)") },
                placeholder = { Text("Xem trên tem dán thiết bị") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            OutlinedTextField(
                value = purchaseDate,
                onValueChange = { purchaseDate = it },
                label = { Text("Ngày mua (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            if (selectedTypeCode == "AIR_CONDITIONER" || selectedTypeCode == "WASHING_MACHINE") {
                Text(
                    text = "Thông số kỹ thuật (tùy chọn — giúp kiểm tra tương thích gói dịch vụ)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedTypeCode == "AIR_CONDITIONER") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = capacityBtuText,
                            onValueChange = { capacityBtuText = it },
                            label = { Text("Công suất (BTU)") },
                            placeholder = { Text("VD: 12000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = refrigerantText,
                            onValueChange = { refrigerantText = it },
                            label = { Text("Loại gas") },
                            placeholder = { Text("R32 / R410A") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = loadKgText,
                        onValueChange = { loadKgText = it },
                        label = { Text("Khối lượng giặt (kg)") },
                        placeholder = { Text("VD: 9") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = inverterChoice == null,
                        onClick = { inverterChoice = null },
                        label = { Text("Inverter: Chưa rõ") }
                    )
                    FilterChip(
                        selected = inverterChoice == true,
                        onClick = { inverterChoice = true },
                        label = { Text("Có Inverter") }
                    )
                    FilterChip(
                        selected = inverterChoice == false,
                        onClick = { inverterChoice = false },
                        label = { Text("Thường") }
                    )
                }
            }

            Text(
                text = "Lưu ý: Thiết bị đăng ký thủ công dùng để lưu nhật ký sửa chữa và nhắc bảo dưỡng; không thay thế xác nhận bảo hành từ hãng sản xuất.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (name.isBlank() || brand.isBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Vui lòng điền Tên thiết bị và Hãng sản xuất (*)")
                        }
                        return@Button
                    }

                    val specsMap = buildMap<String, JsonPrimitive> {
                        if (selectedTypeCode == "AIR_CONDITIONER") {
                            capacityBtuText.trim().toLongOrNull()?.takeIf { it > 0 }?.let {
                                put("cooling_capacity_btu", JsonPrimitive(it))
                            }
                            refrigerantText.trim().takeIf { it.isNotEmpty() }?.let {
                                put("refrigerant", JsonPrimitive(it.uppercase()))
                            }
                            inverterChoice?.let { put("inverter", JsonPrimitive(it)) }
                        } else if (selectedTypeCode == "WASHING_MACHINE") {
                            loadKgText.trim().toLongOrNull()?.takeIf { it > 0 }?.let {
                                put("load_capacity_kg", JsonPrimitive(it))
                            }
                            inverterChoice?.let { put("inverter", JsonPrimitive(it)) }
                        }
                    }

                    isSubmitting = true
                    viewModel.createDevice(
                        householdId = householdId,
                        name = name.trim(),
                        deviceType = selectedTypeCode,
                        brand = brand.trim(),
                        model = model.trim().ifEmpty { null },
                        serialNumber = serialNumber.trim().ifEmpty { null },
                        purchaseDate = purchaseDate.trim().ifEmpty { null },
                        specs = specsMap.takeIf { it.isNotEmpty() },
                        onSuccess = { created ->
                            isSubmitting = false
                            onDeviceCreated(created.id)
                        }
                    )
                },
                shape = RoundedCornerShape(HcRadius.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Đang lưu thiết bị...")
                } else {
                    Text("Lưu thiết bị vào ngôi nhà", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
