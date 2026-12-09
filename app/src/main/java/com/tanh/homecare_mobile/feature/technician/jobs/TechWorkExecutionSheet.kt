package com.tanh.homecare_mobile.feature.technician.jobs

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.components.HcDiscardChangesDialog
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.components.LocalNetworkAvailable
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TechWorkExecutionSheet(
    sheetState: SheetState,
    bookingId: String,
    actionKind: String, // ARRIVED, DIAGNOSED, IN_PROGRESS, NOTE, COMPLETED
    isLoading: Boolean,
    isSurvey: Boolean = false,
    hasPendingExtraCostApproval: Boolean = false,
    evidenceUploads: List<EvidenceUploadItem> = emptyList(),
    onPickEvidenceUris: ((List<Uri>) -> Unit)? = null,
    onRetryEvidence: (localId: String) -> Unit = {},
    onRemoveEvidence: (localId: String) -> Unit = {},
    onUploadEvidence: (fileName: String, contentType: String, bytes: ByteArray, onUploaded: (String) -> Unit) -> Unit = { _, _, _, _ -> },
    onCreatePartsRequest: (partName: String, quantity: Int, partSource: String, unitPrice: Long?, compatibilityNote: String?, evidenceRef: String?) -> Unit = { _, _, _, _, _, _ -> },
    onRefuseCustomerPart: (partName: String, refusalReason: String, evidenceRef: String?) -> Unit = { _, _, _ -> },
    onRecordPartsUsage: (partName: String, quantity: Int, partSource: String, unitPrice: Long?, partsWarrantyStatus: String, warrantyIssuer: String?, warrantyDays: Int, evidenceRef: String?) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDismiss: () -> Unit,
    onSubmit: (
        kind: String,
        note: String,
        extraCost: Long,
        evidenceIds: List<String>,
        partSource: String?,
        partOrderLineId: String?
    ) -> Unit
) {
    val context = LocalContext.current
    var note by remember { mutableStateOf("") }
    var suggestedMaterials by remember { mutableStateOf("") }
    val isSurveyResult = isSurvey && actionKind == "DIAGNOSED"
    val networkAvailable = LocalNetworkAvailable.current
    val legacyUploadedIds = remember { mutableStateListOf<String>() }
    val uploadedEvidenceIds = remember(evidenceUploads, legacyUploadedIds.size) {
        if (evidenceUploads.isNotEmpty()) {
            evidenceUploads.mapNotNull {
                if (it.status == EvidenceUploadStatus.UPLOADED) it.mediaId else null
            }
        } else {
            legacyUploadedIds.toList()
        }
    }
    val hasActiveUploads = evidenceUploads.any { it.status == EvidenceUploadStatus.UPLOADING }
    val failedUploads = evidenceUploads.filter { it.status == EvidenceUploadStatus.FAILED }

    val multiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty() && onPickEvidenceUris != null) {
            onPickEvidenceUris(uris)
        }
    }
    val legacyImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            if (onPickEvidenceUris != null) {
                onPickEvidenceUris(listOf(uri))
            } else {
                val contentType = context.contentResolver.getType(uri) ?: "image/jpeg"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    val fileName = "evidence_${System.currentTimeMillis()}.jpg"
                    onUploadEvidence(fileName, contentType, bytes) { evId ->
                        legacyUploadedIds.add(evId)
                    }
                }
            }
        }
    }

    var partName by remember { mutableStateOf("") }
    var partQuantityText by remember { mutableStateOf("1") }
    var partUnitPriceText by remember { mutableStateOf("") }
    var partWarrantyDaysText by remember { mutableStateOf("0") }
    var partSource by remember { mutableStateOf<String?>(null) }
    var partsWarrantyStatus by remember { mutableStateOf("UNVERIFIED") }
    var warrantyIssuer by remember { mutableStateOf("PROVIDER") }
    var partEvidenceRef by remember { mutableStateOf("") }
    var customerPartRefusalReason by remember { mutableStateOf("") }

    val resolvedPartEvidenceRef = partEvidenceRef.trim().ifBlank { uploadedEvidenceIds.firstOrNull().orEmpty() }
    val parsedQty = partQuantityText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val parsedUnitPrice = partUnitPriceText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val totalExtraCost = if (partName.isNotBlank() && parsedUnitPrice > 0L) parsedUnitPrice * parsedQty else 0L

    val quickChips = if (isSurvey) emptyList() else when (actionKind) {
        "ARRIVED" -> listOf(
            "Đã có mặt tại địa chỉ khách hàng đúng hẹn",
            "Đã chụp ảnh hiện trạng máy trước khi tháo kiểm tra",
            "Khách hàng đã mở cửa và bàn giao thiết bị"
        )
        "DIAGNOSED" -> listOf(
            "Phát hiện tụ đề yếu và thiếu áp suất gas R32",
            "Cảm biến nhiệt dàn lạnh bị đứt mạch, cần thay mới",
            "Ống thoát nước ngưng bị nghẹt rêu bẩn, không hư linh kiện"
        )
        "IN_PROGRESS", "STARTED", "NOTE" -> listOf(
            "Đang tháo vệ sinh lồng quạt và dàn trao đổi nhiệt",
            "Đang thay thế linh kiện theo báo giá khách đã duyệt",
            "Đang nạp bổ sung gas và đo dòng tải máy nén"
        )
        "COMPLETED" -> listOf(
            "Thiết bị vận hành êm, độ lạnh sâu đạt chuẩn, khách đã nghiệm thu",
            "Đã thay linh kiện mới, dán tem bảo hành và vệ sinh khu vực làm việc"
        )
        else -> emptyList()
    }

    val checklistItems = remember {
        mutableStateListOf(
            "Thiết bị vận hành ổn định, dòng điện đạt chuẩn" to false,
            "Đã chụp ảnh nghiệm thu sau sửa chữa" to false,
            "Đã dọn vệ sinh sạch sẽ khu vực làm việc" to false,
            "Khách hàng đã kiểm tra và xác nhận hoàn thành" to false
        )
    }
    var showPartsSection by remember { mutableStateOf(false) }
    val allChecklistConfirmed = checklistItems.all { it.second }

    var showDiscardDialog by remember { mutableStateOf(false) }
    val hasUnsavedChanges = note.isNotBlank() ||
        partName.isNotBlank() ||
        evidenceUploads.isNotEmpty() ||
        uploadedEvidenceIds.isNotEmpty() ||
        partEvidenceRef.isNotBlank() ||
        customerPartRefusalReason.isNotBlank()

    val attemptDismiss: () -> Unit = {
        when {
            isLoading -> Unit
            hasUnsavedChanges -> showDiscardDialog = true
            else -> onDismiss()
        }
    }

    if (showDiscardDialog) {
        HcDiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                onDismiss()
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = attemptDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HcSpacing.lg)
                .padding(bottom = HcSpacing.xxl)
        ) {
            Text(
                text = when (actionKind) {
                    "ARRIVED" -> if (isSurvey) "Đến nơi khảo sát" else "Bước 1/4: Check-in Đã đến nơi & Chụp ảnh trước sửa"
                    "DIAGNOSED" -> if (isSurvey) "Kết quả khảo sát" else "Bước 2/4: Chẩn đoán & Báo giá vật tư phát sinh"
                    "IN_PROGRESS", "STARTED" -> "Bước 3/4: Bắt đầu thực hiện sửa chữa"
                    "COMPLETED" -> "Bước 4/4: Nghiệm thu & Bàn giao thiết bị"
                    else -> "Ghi chú kỹ thuật bổ sung"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(HcSpacing.xs))

            Text(
                text = if (isSurvey) "Tổ chức dùng kết quả khảo sát để lập báo giá."
                else "Cập nhật hiện trường được gửi đến khách hàng.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(HcSpacing.md))

            // 1. Before / After Evidence Photo Capture Section (for ARRIVED, DIAGNOSED, COMPLETED)
            if (!isSurvey && actionKind in setOf("ARRIVED", "DIAGNOSED", "COMPLETED")) {
                Text(
                    text = if (actionKind == "COMPLETED") "Ảnh hiện trường SAU sửa chữa (Nghiệm thu):"
                    else "Ảnh hiện trường TRƯỚC sửa chữa (Hiện trạng):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        hasActiveUploads -> "Đang tải lên ảnh minh chứng..."
                        uploadedEvidenceIds.isNotEmpty() -> "Đã xác nhận ${uploadedEvidenceIds.size} ảnh minh chứng."
                        else -> "Chọn ảnh hiện trường rõ nét (JPG, PNG, WEBP · tối đa 5MB)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(HcSpacing.md))
            }

            // 2. Collapsible Parts Request / Usage Section
            if (!isSurvey && (actionKind == "DIAGNOSED" || actionKind == "IN_PROGRESS")) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .clickable { showPartsSection = !showPartsSection }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (partName.isNotBlank()) {
                            "Linh kiện thay thế: ${partName.trim()}"
                        } else {
                            "Thêm linh kiện / vật tư thay thế (nếu có)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showPartsSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                if (showPartsSection) {
                    Spacer(modifier = Modifier.height(8.dp))

                    HcTextField(
                        value = partName,
                        onValueChange = { partName = it },
                        label = "Tên linh kiện",
                        placeholder = "VD: Tụ đề máy nén 35uF",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HcTextField(
                        value = partUnitPriceText,
                        onValueChange = { partUnitPriceText = it.filter { ch -> ch.isDigit() } },
                        label = "Đơn giá (VNĐ)",
                        placeholder = "VD: 185000",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HcTextField(
                            value = partQuantityText,
                            onValueChange = { partQuantityText = it.filter { ch -> ch.isDigit() } },
                            label = "Số lượng",
                            modifier = Modifier.weight(1f)
                        )
                        HcTextField(
                            value = partWarrantyDaysText,
                            onValueChange = { partWarrantyDaysText = it.filter { ch -> ch.isDigit() } },
                            label = "Bảo hành (ngày)",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Nguồn linh kiện",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "PROVIDER_INVENTORY" to "Kho đối tác",
                            "PROVIDER_SUPPLIER" to "NCC của đối tác",
                            "EXTERNAL_SUPPLIER" to "Mua ngoài (cần quản lý duyệt)",
                            "CUSTOMER_SUPPLIED" to "Khách cung cấp"
                        ).forEach { (value, label) ->
                            FilterChip(
                                selected = partSource == value,
                                onClick = {
                                    partSource = value
                                    if (value == "CUSTOMER_SUPPLIED") {
                                        partsWarrantyStatus = "NONE"
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    if (partSource != null && partSource != "CUSTOMER_SUPPLIED") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Trạng thái bảo hành linh kiện",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "AVAILABLE" to "Có bảo hành",
                                "UNVERIFIED" to "Chưa xác minh",
                                "NONE" to "Không bảo hành"
                            ).forEach { (value, label) ->
                                FilterChip(
                                    selected = partsWarrantyStatus == value,
                                    onClick = { partsWarrantyStatus = value },
                                    label = { Text(label) }
                                )
                            }
                        }
                        if (partsWarrantyStatus == "AVAILABLE") {
                            Text(
                                text = "Bên chịu trách nhiệm BH linh kiện",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "PROVIDER" to "Đơn vị cung cấp",
                                    "SUPPLIER" to "Nhà cung cấp",
                                    "MANUFACTURER" to "Hãng sản xuất"
                                ).forEach { (value, label) ->
                                    FilterChip(
                                        selected = warrantyIssuer == value,
                                        onClick = { warrantyIssuer = value },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                        HcTextField(
                            value = partEvidenceRef,
                            onValueChange = { partEvidenceRef = it },
                            label = "Minh chứng linh kiện (tự lấy ảnh đã tải nếu để trống)",
                            placeholder = "https://... hoặc mã chứng từ"
                        )
                    }
                    if (partSource == "CUSTOMER_SUPPLIED") {
                        Spacer(modifier = Modifier.height(6.dp))
                        HcTextField(
                            value = customerPartRefusalReason,
                            onValueChange = { customerPartRefusalReason = it },
                            label = "Lý do từ chối linh kiện khách (nếu không tương thích)",
                            placeholder = "VD: Sai thông số điện áp / hư hỏng sẵn"
                        )
                        OutlinedButton(
                            onClick = {
                                onRefuseCustomerPart(
                                    partName.trim(),
                                    customerPartRefusalReason.trim(),
                                    resolvedPartEvidenceRef.ifBlank { null }
                                )
                            },
                            enabled = !isLoading && networkAvailable && customerPartRefusalReason.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Từ chối linh kiện khách (chuyển chờ linh kiện)")
                        }
                    }
                    if (partName.isNotBlank() && partSource != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onCreatePartsRequest(
                                        partName.trim(),
                                        parsedQty,
                                        partSource!!,
                                        parsedUnitPrice.takeIf { it > 0L },
                                        note.trim().takeIf { it.isNotBlank() },
                                        resolvedPartEvidenceRef.ifBlank { null }
                                    )
                                },
                                enabled = !isLoading && networkAvailable,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Yêu cầu cấp linh kiện")
                            }
                            OutlinedButton(
                                onClick = {
                                    val effectiveWarrantyStatus =
                                        if (partSource == "CUSTOMER_SUPPLIED") "NONE" else partsWarrantyStatus
                                    onRecordPartsUsage(
                                        partName.trim(),
                                        parsedQty,
                                        partSource!!,
                                        parsedUnitPrice.takeIf { it > 0L },
                                        effectiveWarrantyStatus,
                                        if (effectiveWarrantyStatus == "AVAILABLE") warrantyIssuer else null,
                                        partWarrantyDaysText.toIntOrNull() ?: 0,
                                        resolvedPartEvidenceRef.ifBlank { null }
                                    )
                                },
                                enabled = !isLoading && networkAvailable &&
                                    !(partsWarrantyStatus == "AVAILABLE" && partSource != "CUSTOMER_SUPPLIED" && resolvedPartEvidenceRef.isBlank()),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ghi nhận đã lắp")
                            }
                        }
                    }

                    if (totalExtraCost > 0L) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.hcSemanticColors.warningContainer)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.tech_work_extra_cost_notice,
                                    String.format(java.util.Locale.GERMANY, "%,d ₫", totalExtraCost)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.hcSemanticColors.warning
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(HcSpacing.md))
            }

            // 3. Quick suggestion chips
            Text(
                text = stringResource(R.string.tech_work_quick_notes_title),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(HcSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                quickChips.forEach { chipText ->
                    FilterChip(
                        selected = note == chipText,
                        onClick = { note = chipText },
                        label = { Text(chipText, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(HcSpacing.md))

            // 4. Pre-completion Checklist for COMPLETED
            if (actionKind == "COMPLETED") {
                Text(
                    text = "Checklist an toàn & nghiệm thu:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.hcSemanticColors.success
                )
                Spacer(modifier = Modifier.height(HcSpacing.xs))
                checklistItems.forEachIndexed { index, pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                checklistItems[index] = pair.first to !pair.second
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = pair.second,
                            onCheckedChange = { checked ->
                                checklistItems[index] = pair.first to checked
                            },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.hcSemanticColors.success)
                        )
                        Text(
                            text = pair.first,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(HcSpacing.md))
            }

            // 5. Note Text Field
            HcTextField(
                value = note,
                onValueChange = { note = it },
                label = when {
                    isSurveyResult -> "Tình trạng và kết quả kiểm tra"
                    actionKind == "COMPLETED" -> "Biên bản kết quả nghiệm thu (bắt buộc)"
                    else -> "Ghi chú hiện trường"
                },
                placeholder = "Nhập kết quả kiểm tra, thông số kỹ thuật...",
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(HcSpacing.md))

            if (isSurveyResult) {
                HcTextField(
                    value = suggestedMaterials,
                    onValueChange = { suggestedMaterials = it },
                    label = "Vật tư đề xuất (không bắt buộc)",
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(HcSpacing.md))
            }

            OutlinedButton(
                onClick = {
                    if (onPickEvidenceUris != null) {
                        multiImagePickerLauncher.launch("image/*")
                    } else {
                        legacyImagePickerLauncher.launch("image/*")
                    }
                },
                enabled = !isLoading && networkAvailable,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    when {
                        hasActiveUploads -> "Đang tải ảnh minh chứng..."
                        uploadedEvidenceIds.isEmpty() -> "Đính kèm ảnh minh chứng"
                        else -> "Đã tải ${uploadedEvidenceIds.size} ảnh minh chứng (thêm)"
                    }
                )
            }

            if (evidenceUploads.isNotEmpty()) {
                Spacer(modifier = Modifier.height(HcSpacing.sm))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(evidenceUploads, key = { it.localId }) { upload ->
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = upload.localUriString,
                                contentDescription = upload.fileName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (upload.status == EvidenceUploadStatus.UPLOADING) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(
                                            progress = { (upload.progress.coerceIn(0, 100)) / 100f },
                                            modifier = Modifier.size(28.dp),
                                            color = Color.White,
                                            strokeWidth = 2.5.dp
                                        )
                                        Text(
                                            text = "${upload.progress}%",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            } else if (upload.status == EvidenceUploadStatus.FAILED) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IconButton(
                                        onClick = { onRetryEvidence(upload.localId) }
                                    ) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Thử lại ${upload.fileName}",
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onRemoveEvidence(upload.localId) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Xóa ${upload.fileName}",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (failedUploads.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                failedUploads.forEach { failed ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${failed.fileName}: ${failed.errorMessage ?: "Tải ảnh thất bại"}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onRetryEvidence(failed.localId) },
                            enabled = !isLoading && networkAvailable
                        ) {
                            Text("Thử lại")
                        }
                    }
                }
            }

            if ((actionKind == "COMPLETED" || actionKind == "CUSTOMER_NO_SHOW") &&
                (hasPendingExtraCostApproval || !allChecklistConfirmed || uploadedEvidenceIds.isEmpty() || note.isBlank())
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        actionKind == "COMPLETED" && hasPendingExtraCostApproval -> "Khách hàng chưa phê duyệt chi phí phát sinh — chưa thể hoàn tất đơn."
                        actionKind == "COMPLETED" && !allChecklistConfirmed -> "Vui lòng xác nhận đủ 4 mục kiểm tra an toàn & nghiệm thu."
                        uploadedEvidenceIds.isEmpty() -> if (actionKind == "CUSTOMER_NO_SHOW") "Bắt buộc đính kèm ảnh hiện trường khi báo khách vắng mặt." else "Bắt buộc đính kèm ít nhất 1 ảnh minh chứng hoàn thành."
                        else -> if (actionKind == "CUSTOMER_NO_SHOW") "Bắt buộc nhập ghi chú lịch sử cuộc gọi với khách hàng." else "Bắt buộc nhập biên bản tóm tắt công việc đã hoàn thành."
                    },
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (actionKind == "WAITING_FOR_PARTS" && note.isBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Vui lòng nhập lý do chờ linh kiện (tối đa 14 ngày).",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(HcSpacing.lg))

            HcPrimaryButton(
                text = when {
                    hasActiveUploads -> "Đang tải ảnh minh chứng..."
                    actionKind == "ARRIVED" -> "Xác nhận đã đến nơi"
                    actionKind == "DIAGNOSED" -> if (isSurvey) "Hoàn tất khảo sát" else if (totalExtraCost > 0) "Lưu chẩn đoán & báo giá (+${String.format(java.util.Locale.GERMANY, "%,d ₫", totalExtraCost)})" else "Xác nhận đã chẩn đoán"
                    actionKind == "IN_PROGRESS" || actionKind == "STARTED" -> "Xác nhận bắt đầu sửa chữa"
                    actionKind == "WAITING_FOR_PARTS" -> "Xác nhận chờ linh kiện"
                    actionKind == "CUSTOMER_NO_SHOW" -> "Báo khách vắng mặt"
                    actionKind == "COMPLETED" -> "Gửi nghiệm thu cho khách hàng"
                    else -> "Lưu ghi chú kỹ thuật"
                },
                onClick = {
                    val partsSummary = if (partName.isNotBlank()) {
                        val costSuffix = if (totalExtraCost > 0L) " (+${String.format(java.util.Locale.GERMANY, "%,d ₫", totalExtraCost)})" else ""
                        " [Linh kiện: ${partName.trim()} × $parsedQty$costSuffix]"
                    } else ""
                    val baseNote = if (note.isBlank()) {
                        quickChips.firstOrNull() ?: if (isSurvey) "Đã đến nơi khảo sát" else "Đã cập nhật bước $actionKind"
                    } else note

                    val savedNote = if (isSurveyResult && suggestedMaterials.isNotBlank()) {
                        "${baseNote.trim()}\nVật tư đề xuất: ${suggestedMaterials.trim()}"
                    } else "$baseNote$partsSummary"
                    onSubmit(
                        actionKind,
                        savedNote,
                        if (isSurvey) 0L else totalExtraCost,
                        uploadedEvidenceIds.toList(),
                        partSource.takeUnless { isSurvey },
                        null
                    )
                },
                isLoading = isLoading,
                enabled = networkAvailable && !isLoading && !hasActiveUploads && (!isSurveyResult || note.isNotBlank()) &&
                    !(actionKind == "COMPLETED" && (hasPendingExtraCostApproval || !allChecklistConfirmed || uploadedEvidenceIds.isEmpty() || note.isBlank())) &&
                    !(actionKind == "CUSTOMER_NO_SHOW" && (uploadedEvidenceIds.isEmpty() || note.isBlank())) &&
                    !(actionKind == "WAITING_FOR_PARTS" && note.isBlank()),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
