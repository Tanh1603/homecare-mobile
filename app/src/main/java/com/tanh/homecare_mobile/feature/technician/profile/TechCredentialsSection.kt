package com.tanh.homecare_mobile.feature.technician.profile

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.core.format.formatSpecialtyLabel
import com.tanh.homecare_mobile.core.media.ContentUriMediaSource
import com.tanh.homecare_mobile.core.media.MediaPurpose
import com.tanh.homecare_mobile.core.media.MediaUploadRepository
import com.tanh.homecare_mobile.feature.technician.TechCategoryEligibilityDto
import com.tanh.homecare_mobile.feature.technician.TechCredentialDocumentDto
import com.tanh.homecare_mobile.feature.technician.TechCredentialDocumentInput
import com.tanh.homecare_mobile.feature.technician.TechCredentialDto
import com.tanh.homecare_mobile.feature.technician.TechnicianDependencies
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import com.tanh.homecare_mobile.feature.technician.UpsertTechCredentialRequest
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import com.tanh.homecare_mobile.ui.components.HcOutlinedButton
import com.tanh.homecare_mobile.ui.components.HcSingleLineText
import com.tanh.homecare_mobile.ui.theme.HcLightSurfaceVariant
import com.tanh.homecare_mobile.ui.theme.HcLightTextSecondary
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcStatusDanger
import com.tanh.homecare_mobile.ui.theme.HcStatusDangerContainer
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccess
import com.tanh.homecare_mobile.ui.theme.HcStatusSuccessContainer
import com.tanh.homecare_mobile.ui.theme.HcStatusWarning
import com.tanh.homecare_mobile.ui.theme.HcStatusWarningContainer
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class CredentialCardUiModel(
    val credentialTypeId: String,
    val credentialTypeCode: String,
    val credentialTypeName: String,
    val requiresExpiry: Boolean,
    val required: Boolean,
    val effectiveStatus: String,
    val categoryCodes: List<String>,
    val statusReason: String?,
    val rejectionReason: String?,
    val expiresAt: String?,
    val certificateNumber: String?,
    val issuedBy: String?,
    val credentialId: String?,
    val deletable: Boolean,
    val documents: List<TechCredentialDocumentDto>
)

internal data class CredentialStatusVisual(
    val label: String,
    val containerColor: Color,
    val contentColor: Color
)

private val ALLOWED_CREDENTIAL_MIME_TYPES = setOf(
    "application/pdf",
    "image/jpeg",
    "image/jpg",
    "image/png",
    "image/webp"
)

private val EXPIRY_INPUT_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

internal fun credentialStatusVisual(status: String): CredentialStatusVisual = when (status.uppercase()) {
    "VERIFIED" -> CredentialStatusVisual("Đã duyệt", HcStatusSuccessContainer, HcStatusSuccess)
    "PENDING" -> CredentialStatusVisual("Chờ duyệt", HcStatusWarningContainer, HcStatusWarning)
    "REJECTED" -> CredentialStatusVisual("Bị từ chối", HcStatusDangerContainer, HcStatusDanger)
    "EXPIRED" -> CredentialStatusVisual("Đã hết hạn", HcStatusDangerContainer, HcStatusDanger)
    "REVOKED" -> CredentialStatusVisual("Đã thu hồi", HcStatusDangerContainer, HcStatusDanger)
    else -> CredentialStatusVisual("Chưa nộp", HcLightSurfaceVariant, HcLightTextSecondary)
}

@Composable
private fun resolveCredentialStatusVisual(status: String): CredentialStatusVisual {
    val semantic = MaterialTheme.hcSemanticColors
    val scheme = MaterialTheme.colorScheme
    return when (status.uppercase()) {
        "VERIFIED" -> CredentialStatusVisual("Đã duyệt", semantic.successContainer, semantic.success)
        "PENDING" -> CredentialStatusVisual("Chờ duyệt", semantic.warningContainer, semantic.warning)
        "REJECTED" -> CredentialStatusVisual("Bị từ chối", scheme.errorContainer, scheme.onErrorContainer)
        "EXPIRED" -> CredentialStatusVisual("Đã hết hạn", scheme.errorContainer, scheme.onErrorContainer)
        "REVOKED" -> CredentialStatusVisual("Đã thu hồi", scheme.errorContainer, scheme.onErrorContainer)
        else -> CredentialStatusVisual("Chưa nộp", scheme.surfaceVariant, scheme.onSurfaceVariant)
    }
}

internal fun formatCredentialDateVi(isoValue: String?): String? {
    if (isoValue.isNullOrBlank()) return null
    val normalized = isoValue.trim()
    val parsed: Date? = runCatching {
        if (EXPIRY_INPUT_REGEX.matches(normalized)) {
            SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(normalized)
        } else {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT).apply {
                isLenient = false
            }.parse(normalized.replace(Regex("""\.\d+(?=Z|[+-])"""), ""))
        }
    }.getOrNull()
    return parsed?.let {
        SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        }.format(it)
    }
}

internal fun toDateInputValue(isoValue: String?): String {
    if (isoValue.isNullOrBlank()) return ""
    val trimmed = isoValue.trim()
    return if (trimmed.length >= 10 && EXPIRY_INPUT_REGEX.matches(trimmed.substring(0, 10))) {
        trimmed.substring(0, 10)
    } else {
        ""
    }
}

internal fun validateAndToExpiryIso(dateInput: String, requiresExpiry: Boolean): Result<String?> {
    val trimmed = dateInput.trim()
    if (trimmed.isEmpty()) {
        return if (requiresExpiry) {
            Result.failure(IllegalArgumentException("Vui lòng nhập ngày hết hạn theo định dạng YYYY-MM-DD."))
        } else {
            Result.success(null)
        }
    }
    if (!EXPIRY_INPUT_REGEX.matches(trimmed)) {
        return Result.failure(IllegalArgumentException("Ngày hết hạn chưa đúng định dạng YYYY-MM-DD (VD: 2028-12-31)."))
    }
    val validDate = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(trimmed)
    }.getOrNull() ?: return Result.failure(IllegalArgumentException("Ngày hết hạn không hợp lệ."))
    val formatted = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(validDate)
    return Result.success("${formatted}T23:59:59Z")
}

private fun mergeCredentialCards(
    credentials: List<TechCredentialDto>,
    eligibility: List<TechCategoryEligibilityDto>
): List<CredentialCardUiModel> {
    val credByType = credentials.associateBy { it.credentialTypeId }
    val cardsByType = linkedMapOf<String, CredentialCardUiModel>()

    for (category in eligibility) {
        for (req in category.requirements) {
            if (!req.targetScope.equals("TECHNICIAN", ignoreCase = true)) continue
            val existingCred = credByType[req.credentialTypeId]
            val current = cardsByType[req.credentialTypeId]
            if (current != null) {
                val mergedCats = (current.categoryCodes + category.categoryCode).distinct()
                cardsByType[req.credentialTypeId] = current.copy(
                    required = current.required || req.required,
                    requiresExpiry = current.requiresExpiry || req.requiresExpiry,
                    categoryCodes = mergedCats
                )
            } else {
                cardsByType[req.credentialTypeId] = CredentialCardUiModel(
                    credentialTypeId = req.credentialTypeId,
                    credentialTypeCode = req.credentialTypeCode.ifBlank { existingCred?.credentialTypeCode.orEmpty() },
                    credentialTypeName = req.credentialTypeName.ifBlank { existingCred?.credentialTypeName.orEmpty() },
                    requiresExpiry = req.requiresExpiry,
                    required = req.required,
                    effectiveStatus = existingCred?.effectiveStatus ?: req.effectiveStatus,
                    categoryCodes = listOf(category.categoryCode),
                    statusReason = req.statusReason,
                    rejectionReason = existingCred?.rejectionReason ?: req.rejectionReason,
                    expiresAt = existingCred?.expiresAt ?: req.expiresAt,
                    certificateNumber = existingCred?.certificateNumber,
                    issuedBy = existingCred?.issuedBy,
                    credentialId = existingCred?.id ?: req.credentialId,
                    deletable = existingCred?.deletable == true,
                    documents = existingCred?.documents ?: req.documents
                )
            }
        }
    }

    for (cred in credentials) {
        if (!cardsByType.containsKey(cred.credentialTypeId)) {
            cardsByType[cred.credentialTypeId] = CredentialCardUiModel(
                credentialTypeId = cred.credentialTypeId,
                credentialTypeCode = cred.credentialTypeCode,
                credentialTypeName = cred.credentialTypeName,
                requiresExpiry = cred.expiresAt != null,
                required = cred.requiredByCategoryCodes.isNotEmpty(),
                effectiveStatus = cred.effectiveStatus,
                categoryCodes = cred.requiredByCategoryCodes,
                statusReason = null,
                rejectionReason = cred.rejectionReason,
                expiresAt = cred.expiresAt,
                certificateNumber = cred.certificateNumber,
                issuedBy = cred.issuedBy,
                credentialId = cred.id,
                deletable = cred.deletable,
                documents = cred.documents
            )
        }
    }

    return cardsByType.values.toList()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TechCredentialsSection(
    repository: TechnicianRepository?,
    modifier: Modifier = Modifier,
    mediaUploadRepository: MediaUploadRepository = TechnicianDependencies.mediaUploadRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(repository != null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var cards by remember { mutableStateOf<List<CredentialCardUiModel>>(emptyList()) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var deletingId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteCard by remember { mutableStateOf<CredentialCardUiModel?>(null) }
    var openingDocKey by remember { mutableStateOf<String?>(null) }
    var activeEditorCard by remember { mutableStateOf<CredentialCardUiModel?>(null) }

    LaunchedEffect(repository, reloadNonce) {
        if (repository == null) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        loadError = null
        coroutineScope {
            val credDeferred = async { repository.getMyCredentials() }
            val eligDeferred = async { repository.getMyEligibility() }
            val credResult = credDeferred.await()
            val eligResult = eligDeferred.await()
            if (credResult.isFailure && eligResult.isFailure) {
                loadError = credResult.exceptionOrNull()?.message
                    ?: eligResult.exceptionOrNull()?.message
                    ?: "Không thể tải hồ sơ chứng chỉ chuyên môn."
            } else {
                cards = mergeCredentialCards(
                    credentials = credResult.getOrNull().orEmpty(),
                    eligibility = eligResult.getOrNull().orEmpty()
                )
            }
        }
        isLoading = false
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(HcSpacing.md)) {
            Text(
                text = "Chứng chỉ chuyên môn",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(HcSpacing.xs))
            Text(
                text = "Hồ sơ chứng chỉ bắt buộc để đủ điều kiện nhận việc theo danh mục chuyên môn.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(HcSpacing.md))

            when {
                isLoading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
                        modifier = Modifier.padding(vertical = HcSpacing.sm)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Đang tải chứng chỉ chuyên môn...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                loadError != null -> {
                    Text(
                        text = loadError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Spacer(modifier = Modifier.height(HcSpacing.sm))
                    HcOutlinedButton(
                        text = "Thử lại",
                        onClick = { reloadNonce++ }
                    )
                }

                cards.isEmpty() -> {
                    Text(
                        text = "Chuyên môn hiện tại chưa yêu cầu chứng chỉ kỹ thuật viên bắt buộc.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.md)) {
                        cards.forEachIndexed { idx, card ->
                            val visual = resolveCredentialStatusVisual(card.effectiveStatus)
                            val formattedExpiry = formatCredentialDateVi(card.expiresAt)

                            Surface(
                                shape = RoundedCornerShape(HcRadius.md),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            ) {
                                Column(modifier = Modifier.padding(HcSpacing.md)) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                                    ) {
                                        Column {
                                            Text(
                                                text = card.credentialTypeName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (card.required) {
                                                Text(
                                                    text = "Bắt buộc để nhận việc",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.hcSemanticColors.warning
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = visual.containerColor,
                                                    shape = RoundedCornerShape(HcRadius.sm)
                                                )
                                                .padding(horizontal = HcSpacing.sm, vertical = HcSpacing.xs)
                                                .semantics {
                                                    contentDescription = "Trạng thái chứng chỉ: ${visual.label}"
                                                }
                                        ) {
                                            Text(
                                                text = visual.label,
                                                color = visual.contentColor,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    if (card.categoryCodes.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            card.categoryCodes.forEach { code ->
                                                Box(
                                                    modifier = Modifier
                                                        .background(
                                                            color = MaterialTheme.colorScheme.surface,
                                                            shape = RoundedCornerShape(HcRadius.sm)
                                                        )
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = formatSpecialtyLabel(code),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (formattedExpiry != null || card.requiresExpiry) {
                                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                                        Text(
                                            text = if (formattedExpiry != null) {
                                                "Hiệu lực đến: $formattedExpiry"
                                            } else {
                                                "Yêu cầu khai báo ngày hết hạn"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (card.effectiveStatus == "EXPIRED") {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }

                                    val reasonText = card.rejectionReason?.takeIf { it.isNotBlank() }
                                        ?: card.statusReason?.takeIf {
                                            it.isNotBlank() && card.effectiveStatus != "VERIFIED"
                                        }
                                    if (reasonText != null) {
                                        Spacer(modifier = Modifier.height(HcSpacing.xs))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = reasonText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }

                                    if (card.documents.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(HcSpacing.sm))
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Spacer(modifier = Modifier.height(HcSpacing.xs))
                                        card.documents.forEachIndexed { docIdx, doc ->
                                            val docLookupKey = doc.mediaId ?: doc.objectKey ?: "${card.credentialTypeId}-$docIdx"
                                            val isOpening = openingDocKey == docLookupKey
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = HcTouchTarget.minSize),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Description,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(HcSpacing.xs))
                                                    Text(
                                                        text = doc.fileName?.takeIf { it.isNotBlank() }
                                                            ?: "Tài liệu #${docIdx + 1}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                TextButton(
                                                    onClick = {
                                                        val repo = repository ?: return@TextButton
                                                        if (doc.mediaId == null && doc.objectKey == null) return@TextButton
                                                        scope.launch {
                                                            openingDocKey = docLookupKey
                                                            repo.getMyCredentialEvidenceReadUrl(
                                                                mediaId = doc.mediaId,
                                                                objectKey = doc.objectKey
                                                            ).onSuccess { signedUrl ->
                                                                runCatching {
                                                                    context.startActivity(
                                                                        Intent(Intent.ACTION_VIEW, Uri.parse(signedUrl))
                                                                    )
                                                                }.onFailure {
                                                                    Toast.makeText(
                                                                        context,
                                                                        "Không tìm thấy ứng dụng phù hợp để mở tệp.",
                                                                        Toast.LENGTH_SHORT
                                                                    ).show()
                                                                }
                                                            }.onFailure { err ->
                                                                Toast.makeText(
                                                                    context,
                                                                    err.message ?: "Không thể mở tài liệu.",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                            openingDocKey = null
                                                        }
                                                    },
                                                    enabled = !isOpening,
                                                    modifier = Modifier
                                                        .heightIn(min = HcTouchTarget.minSize)
                                                        .semantics {
                                                            contentDescription = "Xem tài liệu ${doc.fileName ?: "đính kèm"}"
                                                        }
                                                ) {
                                                    Text(
                                                        text = if (isOpening) "Đang mở..." else "Xem tài liệu",
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(HcSpacing.sm))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                                    ) {
                                        Button(
                                            onClick = { activeEditorCard = card },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = HcTouchTarget.minSize),
                                            shape = RoundedCornerShape(HcRadius.md),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.UploadFile,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            HcSingleLineText(
                                                text = if (card.credentialId == null) {
                                                    "Nộp chứng chỉ"
                                                } else {
                                                    "Cập nhật"
                                                }
                                            )
                                        }

                                        if (card.deletable && card.credentialId != null && repository != null) {
                                            val targetCredId = card.credentialId
                                            OutlinedButton(
                                                onClick = { confirmDeleteCard = card },
                                                enabled = deletingId != targetCredId,
                                                modifier = Modifier
                                                    .sizeIn(
                                                        minWidth = HcTouchTarget.minSize,
                                                        minHeight = HcTouchTarget.minSize
                                                    )
                                                    .semantics {
                                                        contentDescription = "Xóa bản nháp ${card.credentialTypeName}"
                                                    },
                                                shape = RoundedCornerShape(HcRadius.md),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                                ),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.6f))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx == cards.lastIndex) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDeleteCard?.let { deleteCard ->
        val deleteCredId = deleteCard.credentialId
        val deleteRepo = repository
        if (deleteCredId != null && deleteRepo != null) {
            AlertDialog(
                onDismissRequest = { if (deletingId == null) confirmDeleteCard = null },
                title = { Text("Xóa bản nháp chứng chỉ?") },
                text = {
                    Text("Bạn có chắc muốn xóa bản nháp \"${deleteCard.credentialTypeName}\"? Thao tác này không thể hoàn tác.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                deletingId = deleteCredId
                                deleteRepo.deleteMyCredential(deleteCredId)
                                    .onSuccess {
                                        Toast.makeText(
                                            context,
                                            "Đã xóa bản nháp chứng chỉ.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        confirmDeleteCard = null
                                        reloadNonce++
                                    }
                                    .onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.message ?: "Không thể xóa chứng chỉ.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                deletingId = null
                            }
                        },
                        enabled = deletingId == null,
                        modifier = Modifier.heightIn(min = HcTouchTarget.minSize)
                    ) {
                        Text(
                            text = if (deletingId != null) "Đang xóa..." else "Xóa",
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { confirmDeleteCard = null },
                        enabled = deletingId == null,
                        modifier = Modifier.heightIn(min = HcTouchTarget.minSize)
                    ) {
                        Text("Hủy")
                    }
                }
            )
        }
    }

    activeEditorCard?.let { editingCard ->
        repository?.let { activeRepo ->
            TechCredentialUploadSheet(
                card = editingCard,
                repository = activeRepo,
                mediaUploadRepository = mediaUploadRepository,
                onDismiss = { activeEditorCard = null },
                onSaved = {
                    activeEditorCard = null
                    reloadNonce++
                }
            )
        }
    }
}

@Composable
private fun TechCredentialUploadSheet(
    card: CredentialCardUiModel,
    repository: TechnicianRepository,
    mediaUploadRepository: MediaUploadRepository,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var certificateNumber by remember(card.credentialTypeId) {
        mutableStateOf(card.certificateNumber.orEmpty())
    }
    var issuedBy by remember(card.credentialTypeId) {
        mutableStateOf(card.issuedBy.orEmpty())
    }
    var expiryDateInput by remember(card.credentialTypeId) {
        mutableStateOf(toDateInputValue(card.expiresAt))
    }
    var uploadedDocs by remember(card.credentialTypeId) {
        mutableStateOf(
            card.documents.mapNotNull { doc ->
                val mediaId = doc.mediaId?.takeIf { it.isNotBlank() }
                val objectKey = doc.objectKey?.takeIf { it.isNotBlank() }
                if (mediaId == null && objectKey == null) return@mapNotNull null
                TechCredentialDocumentInput(
                    mediaId = mediaId,
                    objectKey = objectKey,
                    bucket = doc.bucket,
                    fileName = doc.fileName,
                    contentType = doc.contentType,
                    fileSize = doc.fileSize
                )
            }
        )
    }
    var uploadProgress by remember { mutableStateOf<Int?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges =
        certificateNumber != card.certificateNumber.orEmpty() ||
            issuedBy != card.issuedBy.orEmpty() ||
            expiryDateInput != toDateInputValue(card.expiresAt) ||
            uploadedDocs.mapNotNull { it.mediaId ?: it.objectKey } !=
            card.documents.mapNotNull { it.mediaId?.takeIf { m -> m.isNotBlank() } ?: it.objectKey?.takeIf { k -> k.isNotBlank() } }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            validationError = null
            uploadProgress = 0
            val source = ContentUriMediaSource(
                contentResolver = context.contentResolver,
                uri = uri,
                fallbackNamePrefix = "credential"
            )
            mediaUploadRepository.uploadMedia(
                purpose = MediaPurpose.PRIVATE_DOCUMENT,
                source = source,
                maxSizeBytes = 10L * 1024L * 1024L,
                allowedMimeTypes = ALLOWED_CREDENTIAL_MIME_TYPES,
                onProgress = { pct -> uploadProgress = pct }
            ).onSuccess { result ->
                uploadedDocs = uploadedDocs + TechCredentialDocumentInput(
                    mediaId = result.mediaId,
                    fileName = result.fileName,
                    contentType = result.contentType,
                    fileSize = source.sizeBytes
                )
            }.onFailure { err ->
                validationError = err.message ?: "Tải tài liệu lên thất bại."
            }
            uploadProgress = null
        }
    }

    HcFormBottomSheet(
        title = card.credentialTypeName,
        subtitle = "Tải lên ảnh/PDF chứng chỉ rõ nét. Admin sẽ xét duyệt trước khi mở khóa nhận việc.",
        isSubmitting = isSubmitting || uploadProgress != null,
        hasUnsavedChanges = hasUnsavedChanges,
        confirmLabel = if (card.credentialId == null) "Gửi duyệt" else "Cập nhật & gửi lại",
        submittingLabel = "Đang gửi...",
        confirmEnabled = uploadProgress == null && uploadedDocs.isNotEmpty(),
        onDismiss = onDismiss,
        onConfirm = {
            if (uploadedDocs.isEmpty()) {
                validationError = "Vui lòng tải lên ít nhất 1 tệp chứng chỉ."
                return@HcFormBottomSheet
            }
            val parsedExpiry = validateAndToExpiryIso(expiryDateInput, card.requiresExpiry)
            if (parsedExpiry.isFailure) {
                validationError = parsedExpiry.exceptionOrNull()?.message
                return@HcFormBottomSheet
            }
            scope.launch {
                isSubmitting = true
                validationError = null
                repository.submitMyCredential(
                    credentialTypeId = card.credentialTypeId,
                    request = UpsertTechCredentialRequest(
                        expiresAt = parsedExpiry.getOrNull(),
                        certificateNumber = certificateNumber.trim().takeIf { it.isNotEmpty() },
                        issuedBy = issuedBy.trim().takeIf { it.isNotEmpty() },
                        documents = uploadedDocs
                    )
                ).onSuccess {
                    Toast.makeText(
                        context,
                        "Đã gửi chứng chỉ ${card.credentialTypeName} chờ Admin duyệt.",
                        Toast.LENGTH_SHORT
                    ).show()
                    onSaved()
                }.onFailure { err ->
                    validationError = err.message ?: "Không thể gửi chứng chỉ."
                }
                isSubmitting = false
            }
        }
    ) {
        if (validationError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(HcRadius.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .padding(HcSpacing.sm)
                        .semantics { liveRegion = LiveRegionMode.Assertive }
                )
            }
            Spacer(modifier = Modifier.height(HcSpacing.sm))
        }

        OutlinedTextField(
            value = certificateNumber,
            onValueChange = { certificateNumber = it },
            label = { HcSingleLineText("Số hiệu chứng chỉ (tùy chọn)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(HcSpacing.sm))

        OutlinedTextField(
            value = issuedBy,
            onValueChange = { issuedBy = it },
            label = { HcSingleLineText("Đơn vị cấp (tùy chọn)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(HcSpacing.sm))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = expiryDateInput,
                onValueChange = { expiryDateInput = it },
                label = {
                    HcSingleLineText(
                        if (card.requiresExpiry) "Ngày hết hạn *"
                        else "Ngày hết hạn (tùy chọn)"
                    )
                },
                placeholder = { HcSingleLineText("YYYY-MM-DD") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh")).apply {
                        if (EXPIRY_INPUT_REGEX.matches(expiryDateInput.trim())) {
                            runCatching {
                                SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
                                    .parse(expiryDateInput.trim())
                            }.getOrNull()?.let { time = it }
                        }
                    }
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            expiryDateInput = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                shape = RoundedCornerShape(HcRadius.md),
                modifier = Modifier
                    .sizeIn(minWidth = HcTouchTarget.minSize, minHeight = HcTouchTarget.minSize)
                    .semantics { contentDescription = "Chọn ngày hết hạn" }
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Chọn", maxLines = 1, softWrap = false)
            }
        }
        Spacer(modifier = Modifier.height(HcSpacing.md))

        Text(
            text = "Tệp chứng chỉ đính kèm (PDF/JPG/PNG/WebP tối đa 10MB)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(HcSpacing.xs))

        if (uploadProgress != null) {
            LinearProgressIndicator(
                progress = { (uploadProgress ?: 0).coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(HcSpacing.xs))
            Text(
                text = "Đang tải tệp lên (${uploadProgress ?: 0}%)...",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(HcSpacing.sm))
        }

        if (uploadedDocs.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)) {
                uploadedDocs.forEachIndexed { idx, doc ->
                    Surface(
                        shape = RoundedCornerShape(HcRadius.sm),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HcSpacing.sm, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.hcSemanticColors.success,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = doc.fileName?.takeIf { it.isNotBlank() } ?: "Tệp #${idx + 1}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    uploadedDocs = uploadedDocs.filterIndexed { i, _ -> i != idx }
                                },
                                modifier = Modifier.size(HcTouchTarget.iconButton)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Gỡ tệp ${doc.fileName ?: "đã chọn"}"
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(HcSpacing.sm))
        }

        OutlinedButton(
            onClick = {
                filePicker.launch(
                    arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp")
                )
            },
            enabled = uploadProgress == null && !isSubmitting,
            shape = RoundedCornerShape(HcRadius.md),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = HcTouchTarget.minSize)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (uploadedDocs.isEmpty()) "Chọn tệp chứng chỉ" else "Thêm tệp khác")
        }
    }
}
