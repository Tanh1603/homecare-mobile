package com.tanh.homecare_mobile.feature.technician.jobs

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.feature.technician.SparePartQuoteItem
import com.tanh.homecare_mobile.ui.components.HcDiscardChangesDialog
import com.tanh.homecare_mobile.ui.components.HcPrimaryButton
import com.tanh.homecare_mobile.ui.components.HcTextField
import com.tanh.homecare_mobile.ui.components.LocalNetworkAvailable
import com.tanh.homecare_mobile.ui.theme.HcBrandPrimary
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TechWorkExecutionSheet(
    sheetState: SheetState,
    bookingId: String,
    actionKind: String, // ARRIVED, DIAGNOSED, IN_PROGRESS, NOTE, COMPLETED
    isLoading: Boolean,
    hasPendingExtraCostApproval: Boolean = false,
    onUploadEvidence: (fileName: String, contentType: String, bytes: ByteArray, onUploaded: (String) -> Unit) -> Unit = { _, _, _, _ -> },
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
    val networkAvailable = LocalNetworkAvailable.current
    val uploadedEvidenceIds = remember { mutableStateListOf<String>() }
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val contentType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null && bytes.isNotEmpty()) {
                val fileName = "evidence_${System.currentTimeMillis()}.jpg"
                onUploadEvidence(fileName, contentType, bytes) { evId ->
                    uploadedEvidenceIds.add(evId)
                }
            }
        }
    }

    val availableParts = remember {
        listOf(
            SparePartQuoteItem("p1", "Nạp bổ sung gas lạnh R32/R410A", 250_000L),
            SparePartQuoteItem("p2", "Thay tụ đề máy nén chính hãng", 180_000L),
            SparePartQuoteItem("p3", "Thay van cấp nước / cảm biến nhiệt", 220_000L),
            SparePartQuoteItem("p4", "Vệ sinh chuyên sâu dàn nóng & máng nước", 150_000L)
        )
    }
    val selectedPartIds = remember { mutableStateListOf<String>() }
    var partSource by remember { mutableStateOf<String?>(null) }
    var partOrderLineId by remember { mutableStateOf("") }

    val totalExtraCost = availableParts
        .filter { selectedPartIds.contains(it.id) }
        .sumOf { it.totalPrice }

    val quickChips = when (actionKind) {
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
            "Thiết bị vận hành ổn định, dòng điện đạt chuẩn" to true,
            "Đã chụp ảnh nghiệm thu sau sửa chữa" to true,
            "Đã dọn vệ sinh sạch sẽ khu vực làm việc" to true,
            "Khách hàng đã kiểm tra và xác nhận hoàn thành" to true
        )
    }

    var showDiscardDialog by remember { mutableStateOf(false) }
    val hasUnsavedChanges = note.isNotBlank() ||
        selectedPartIds.isNotEmpty() ||
        uploadedEvidenceIds.isNotEmpty() ||
        partOrderLineId.isNotBlank()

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
                    "ARRIVED" -> "Bước 1/4: Check-in Đã đến nơi & Chụp ảnh trước sửa"
                    "DIAGNOSED" -> "Bước 2/4: Chẩn đoán & Báo giá vật tư phát sinh"
                    "IN_PROGRESS", "STARTED" -> "Bước 3/4: Bắt đầu thực hiện sửa chữa"
                    "COMPLETED" -> "Bước 4/4: Nghiệm thu & Bàn giao thiết bị"
                    else -> "Ghi chú kỹ thuật bổ sung"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(HcSpacing.xs))

            Text(
                text = "Mọi cập nhật kèm hình ảnh hiện trường và vật tư được đồng bộ tức thì tới ứng dụng của khách hàng.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(HcSpacing.md))

            // 1. Before / After Evidence Photo Capture Section (for ARRIVED, DIAGNOSED, COMPLETED)
            if (actionKind == "ARRIVED" || actionKind == "DIAGNOSED" || actionKind == "COMPLETED") {
                Text(
                    text = if (actionKind == "COMPLETED") "Ảnh hiện trường SAU sửa chữa (Nghiệm thu):"
                    else "Ảnh hiện trường TRƯỚC sửa chữa (Hiện trạng):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Chưa có ảnh nào được tải lên. Chỉ gửi bằng chứng sau khi chức năng tải ảnh khả dụng.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(HcSpacing.md))
            }

            // 2. Supplementary Spare Parts & Cost Quote Section (for DIAGNOSED)
            if (actionKind == "DIAGNOSED") {
                Text(
                    text = "Vật tư & Chi phí phát sinh đề xuất (nếu có):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = HcBrandPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                availableParts.forEach { part ->
                    val isSelected = selectedPartIds.contains(part.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) HcBrandPrimary.copy(alpha = 0.08f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                            .clickable {
                                if (isSelected) selectedPartIds.remove(part.id)
                                else selectedPartIds.add(part.id)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = {
                                    if (it) selectedPartIds.add(part.id)
                                    else selectedPartIds.remove(part.id)
                                }
                            )
                            Text(
                                text = part.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = part.formattedPrice,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = HcBrandPrimary
                        )
                    }
                }

                Text(
                    text = "Nguồn linh kiện",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "CUSTOMER_SUPPLIED" to "Khách cung cấp",
                        "PROVIDER_STOCK" to "Kho đối tác",
                        "HOMECARE_ORDER" to "Đơn HomeCare"
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = partSource == value,
                            onClick = { partSource = value },
                            label = { Text(label) }
                        )
                    }
                }
                if (partSource == "HOMECARE_ORDER") {
                    HcTextField(
                        value = partOrderLineId,
                        onValueChange = { partOrderLineId = it },
                        label = "Mã dòng đơn linh kiện"
                    )
                }

                if (totalExtraCost > 0L) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFF7ED))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Đề xuất ${String.format(java.util.Locale.GERMANY, "%,d ₫", totalExtraCost)} sẽ được gửi cho khách duyệt. Chỉ tiếp tục sau khi khách xác nhận trên ứng dụng.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9A3412)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(HcSpacing.md))
            }

            // 3. Quick suggestion chips
            Text(
                text = "Mẫu ghi chú thao tác nhanh:",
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
                            selectedContainerColor = HcBrandSecondary.copy(alpha = 0.15f),
                            selectedLabelColor = HcBrandSecondary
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
                    color = HcStatusSuccess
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
                            colors = CheckboxDefaults.colors(checkedColor = HcStatusSuccess)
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
                label = if (actionKind == "COMPLETED") "Biên bản kết quả nghiệm thu (bắt buộc)" else "Ghi chú hiện trường",
                placeholder = "Nhập kết quả kiểm tra, thông số kỹ thuật...",
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(HcSpacing.md))

            OutlinedButton(
                onClick = { imagePickerLauncher.launch("image/*") },
                enabled = !isLoading && networkAvailable,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (uploadedEvidenceIds.isEmpty()) "Đính kèm ảnh minh chứng"
                    else "Đã tải ${uploadedEvidenceIds.size} ảnh minh chứng (thêm)"
                )
            }

            if ((actionKind == "COMPLETED" || actionKind == "CUSTOMER_NO_SHOW") && (hasPendingExtraCostApproval || uploadedEvidenceIds.isEmpty() || note.isBlank())) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        actionKind == "COMPLETED" && hasPendingExtraCostApproval -> "Khách hàng chưa phê duyệt chi phí phát sinh — chưa thể hoàn tất đơn."
                        uploadedEvidenceIds.isEmpty() -> if (actionKind == "CUSTOMER_NO_SHOW") "Bắt buộc đính kèm ảnh hiện trường khi báo khách vắng mặt (D-26)." else "Bắt buộc đính kèm ít nhất 1 ảnh minh chứng hoàn thành (D-11.2)."
                        else -> if (actionKind == "CUSTOMER_NO_SHOW") "Bắt buộc nhập ghi chú lịch sử cuộc gọi với khách hàng (D-26)." else "Bắt buộc nhập biên bản tóm tắt công việc đã hoàn thành (D-11.2)."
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
                text = when (actionKind) {
                    "ARRIVED" -> "Xác nhận Đã đến nơi (ARRIVED)"
                    "DIAGNOSED" -> if (totalExtraCost > 0) "Lưu Chẩn đoán & Báo giá (+${String.format(java.util.Locale.GERMANY, "%,d ₫", totalExtraCost)})" else "Xác nhận Đã chẩn đoán (DIAGNOSED)"
                    "IN_PROGRESS", "STARTED" -> "Xác nhận Bắt đầu sửa chữa (IN_PROGRESS)"
                    "WAITING_FOR_PARTS" -> "Xác nhận Chờ linh kiện (WAITING_FOR_PARTS)"
                    "CUSTOMER_NO_SHOW" -> "Báo Khách vắng mặt (CUSTOMER_NO_SHOW)"
                    "COMPLETED" -> "Gửi nghiệm thu cho khách hàng"
                    else -> "Lưu ghi chú kỹ thuật"
                },
                onClick = {
                    val partsSummary = if (actionKind == "DIAGNOSED" && selectedPartIds.isNotEmpty()) {
                        val names = availableParts.filter { selectedPartIds.contains(it.id) }.joinToString(", ") { it.name }
                        " [Vật tư phát sinh: $names (+${String.format(java.util.Locale.GERMANY, "%,d ₫", totalExtraCost)})]"
                    } else ""
                    val baseNote = if (note.isBlank()) {
                        quickChips.firstOrNull() ?: "Đã cập nhật bước $actionKind"
                    } else note

                    onSubmit(
                        actionKind,
                        "$baseNote$partsSummary",
                        totalExtraCost,
                        uploadedEvidenceIds.toList(),
                        partSource,
                        partOrderLineId.trim().ifBlank { null }
                    )
                },
                isLoading = isLoading,
                enabled = networkAvailable &&
                    !(actionKind == "COMPLETED" && (hasPendingExtraCostApproval || uploadedEvidenceIds.isEmpty() || note.isBlank())) &&
                    !(actionKind == "CUSTOMER_NO_SHOW" && (uploadedEvidenceIds.isEmpty() || note.isBlank())) &&
                    !(actionKind == "WAITING_FOR_PARTS" && note.isBlank()),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
