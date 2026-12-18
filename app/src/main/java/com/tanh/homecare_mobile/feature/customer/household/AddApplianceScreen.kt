package com.tanh.homecare_mobile.feature.customer.household

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.tanh.homecare_mobile.ui.components.HcDiscardChangesDialog
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcSearchableDropdownField
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    var name by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable { mutableStateOf("") }
    var serialNumber by rememberSaveable { mutableStateOf("") }
    var purchaseDate by rememberSaveable { mutableStateOf("") }

    var selectedTypeCode by rememberSaveable { mutableStateOf(HOUSEHOLD_DEVICE_CATEGORIES.first().code) }
    var capacityBtuText by rememberSaveable { mutableStateOf("") }
    var loadKgText by rememberSaveable { mutableStateOf("") }
    var refrigerantText by rememberSaveable { mutableStateOf("") }
    var inverterChoice by rememberSaveable { mutableStateOf<Boolean?>(null) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var brandError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var btuError by remember { mutableStateOf<String?>(null) }
    var refrigerantError by remember { mutableStateOf<String?>(null) }
    var loadKgError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val selectedCategory = HOUSEHOLD_DEVICE_CATEGORIES.firstOrNull { it.code == selectedTypeCode }
        ?: HOUSEHOLD_DEVICE_CATEGORIES.first()

    val hasUnsavedChanges = name.isNotBlank() ||
        brand.isNotBlank() ||
        model.isNotBlank() ||
        serialNumber.isNotBlank() ||
        selectedTypeCode != HOUSEHOLD_DEVICE_CATEGORIES.first().code ||
        purchaseDate.isNotBlank() ||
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
        val scheme = MaterialTheme.colorScheme
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(HcSpacing.base)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(HcSpacing.base)
        ) {
            Text(
                text = "Thông tin thiết bị trong nhà",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface
            )

            HcTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = "Tên gọi gợi nhớ *",
                placeholder = "VD: Điều hòa phòng khách",
                errorMessage = nameError
            )

            HcSearchableDropdownField(
                label = "Loại thiết bị *",
                selectedText = selectedCategory.labelVi,
                sheetTitle = "Chọn loại thiết bị",
                searchPlaceholder = "Tìm loại thiết bị...",
                items = HOUSEHOLD_DEVICE_CATEGORIES,
                itemKey = { it.code },
                itemLabel = { it.labelVi },
                selectedKey = selectedCategory.code,
                enabled = !isSubmitting,
                onSelect = { picked ->
                    selectedTypeCode = picked.code
                    btuError = null
                    refrigerantError = null
                    loadKgError = null
                }
            )

            HcTextField(
                value = brand,
                onValueChange = {
                    brand = it
                    brandError = null
                },
                label = "Hãng sản xuất *",
                placeholder = "VD: Daikin, LG, Electrolux...",
                errorMessage = brandError
            )

            HcTextField(
                value = model,
                onValueChange = { model = it },
                label = "Mã Model (tùy chọn)",
                placeholder = "VD: FTKC25UAVMV"
            )

            HcTextField(
                value = serialNumber,
                onValueChange = { serialNumber = it },
                label = "Số Serial / S/N (nếu có)",
                placeholder = "Xem trên tem dán thiết bị"
            )

            HouseholdDatePickerField(
                label = "Ngày mua (tùy chọn)",
                isoDate = purchaseDate,
                placeholder = "Chọn ngày mua trên lịch",
                allowClear = true,
                enabled = !isSubmitting,
                errorText = dateError,
                onDateSelected = { picked ->
                    purchaseDate = picked
                    dateError = null
                }
            )

            if (selectedTypeCode == "AIR_CONDITIONER" || selectedTypeCode == "WASHING_MACHINE") {
                Text(
                    text = "Thông số kỹ thuật (tùy chọn)",
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface
                )
                if (selectedTypeCode == "AIR_CONDITIONER") {
                    HcTextField(
                        value = capacityBtuText,
                        onValueChange = {
                            capacityBtuText = it
                            btuError = null
                        },
                        label = "Công suất làm lạnh (BTU)",
                        placeholder = "VD: 12000",
                        errorMessage = btuError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    HcTextField(
                        value = refrigerantText,
                        onValueChange = {
                            refrigerantText = it
                            refrigerantError = null
                        },
                        label = "Loại gas",
                        placeholder = "VD: R32 hoặc R410A",
                        errorMessage = refrigerantError
                    )
                } else {
                    HcTextField(
                        value = loadKgText,
                        onValueChange = {
                            loadKgText = it
                            loadKgError = null
                        },
                        label = "Khối lượng giặt (kg)",
                        placeholder = "VD: 9",
                        errorMessage = loadKgError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                    Text(
                        text = "Công nghệ Inverter",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        FilterChip(
                            selected = inverterChoice == null,
                            onClick = { inverterChoice = null },
                            label = { Text("Chưa rõ", style = MaterialTheme.typography.labelMedium) }
                        )
                        FilterChip(
                            selected = inverterChoice == true,
                            onClick = { inverterChoice = true },
                            label = { Text("Có Inverter", style = MaterialTheme.typography.labelMedium) }
                        )
                        FilterChip(
                            selected = inverterChoice == false,
                            onClick = { inverterChoice = false },
                            label = { Text("Không Inverter", style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            Text(
                text = "Lưu ý: Thiết bị đăng ký thủ công dùng để lưu nhật ký chăm sóc và nhắc bảo dưỡng; không thay thế xác nhận bảo hành từ hãng sản xuất.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )

            Spacer(Modifier.height(HcSpacing.xs))

            HcPrimaryButton(
                text = if (isSubmitting) "Đang lưu thiết bị..." else "Lưu thiết bị vào ngôi nhà",
                isLoading = isSubmitting,
                enabled = !isSubmitting,
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedBrand = brand.trim()
                    nameError = if (trimmedName.isEmpty()) "Vui lòng nhập tên gợi nhớ thiết bị." else null
                    brandError = if (trimmedBrand.isEmpty()) "Vui lòng nhập hãng sản xuất." else null

                    val normalizedDate = purchaseDate.trim()
                    dateError = if (normalizedDate.isNotEmpty() && parseStrictIsoDateUtcMillis(normalizedDate) == null) {
                        "Ngày mua không hợp lệ."
                    } else null

                    val specsResult = buildMergedDeviceSpecs(
                        deviceType = selectedTypeCode,
                        originalSpecs = null,
                        input = EditableSpecsInput(
                            capacityBtuText = capacityBtuText,
                            refrigerantText = refrigerantText,
                            loadKgText = loadKgText,
                            inverterChoice = inverterChoice
                        ),
                        isEdit = false
                    )
                    btuError = specsResult.capacityBtuError
                    refrigerantError = specsResult.refrigerantError
                    loadKgError = specsResult.loadKgError

                    if (nameError != null || brandError != null || dateError != null || specsResult.hasError) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Vui lòng kiểm tra lại thông tin thiết bị.")
                        }
                        return@HcPrimaryButton
                    }

                    isSubmitting = true
                    viewModel.createDevice(
                        householdId = householdId,
                        name = trimmedName,
                        deviceType = selectedTypeCode,
                        brand = trimmedBrand,
                        model = model.trim().ifEmpty { null },
                        serialNumber = serialNumber.trim().ifEmpty { null },
                        purchaseDate = normalizedDate.ifEmpty { null },
                        specs = specsResult.specs,
                        onSuccess = { created ->
                            isSubmitting = false
                            onDeviceCreated(created.id)
                        }
                    )
                }
            )
        }
    }
}
