package com.tanh.homecare_mobile.feature.customer.ai

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.core.network.ErrorCodeMapper
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.HcTouchTarget
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class AiSuggestionPrompt(
    val icon: ImageVector,
    val label: String,
    val prompt: String
)

private val DEFAULT_SUGGESTIONS = listOf(
    AiSuggestionPrompt(
        icon = Icons.Default.Build,
        label = "Tìm dịch vụ phù hợp",
        prompt = "Tìm dịch vụ vệ sinh máy lạnh phù hợp gần nhà tôi"
    ),
    AiSuggestionPrompt(
        icon = Icons.Default.VerifiedUser,
        label = "Kiểm tra bảo hành",
        prompt = "Kiểm tra bảo hành các thiết bị gia đình của tôi"
    ),
    AiSuggestionPrompt(
        icon = Icons.Default.EventRepeat,
        label = "Xem lịch bảo dưỡng",
        prompt = "Xem lịch bảo dưỡng định kỳ các thiết bị của tôi"
    ),
    AiSuggestionPrompt(
        icon = Icons.Default.Inventory2,
        label = "Tìm linh kiện thay thế",
        prompt = "Tìm linh kiện thay thế đang có sẵn cho thiết bị của tôi"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    viewModel: AiChatViewModel,
    onNavigateBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onExecuteMaintenanceAction: (actionKey: String, block: AiUiBlockDto, draft: MaintenanceActionDraft?) -> Unit = { _, _, _ -> },
    onNavigateNative: (AiNativeDestination) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                        val maxRead = AiChatViewModel.MAX_IMAGE_BYTES + 1
                        val buf = ByteArrayOutputStream()
                        val chunk = ByteArray(8192)
                        var total = 0
                        while (total < maxRead) {
                            val read = stream.read(chunk, 0, minOf(chunk.size, maxRead - total))
                            if (read <= 0) break
                            buf.write(chunk, 0, read)
                            total += read
                        }
                        buf.toByteArray()
                    } ?: return@runCatching Result.failure<AiPendingImageAttachment>(
                        IllegalArgumentException("Không thể đọc tệp ảnh đã chọn.")
                    )
                    if (bytes.isEmpty() || bytes.size > AiChatViewModel.MAX_IMAGE_BYTES) {
                        return@runCatching Result.failure<AiPendingImageAttachment>(
                            IllegalArgumentException("Ảnh vượt quá giới hạn 5 MB hoặc trống.")
                        )
                    }
                    val mime = detectSupportedImageMime(bytes)
                        ?: return@runCatching Result.failure<AiPendingImageAttachment>(
                            IllegalArgumentException("Chỉ hỗ trợ ảnh định dạng JPEG, PNG hoặc WEBP.")
                        )
                    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val displayName = resolveDisplayName(context.contentResolver, uri)
                        ?: "Ảnh đính kèm"
                    Result.success(AiPendingImageAttachment(encoded, mime, displayName, bytes.size))
                }.getOrElse { Result.failure(it) }
            }
            loaded.onSuccess { att ->
                viewModel.attachImage(att.base64, att.mimeType, att.displayName, att.sizeBytes)
            }.onFailure { err ->
                viewModel.onImageAttachError(
                    ErrorCodeMapper.toUserMessage(
                        err,
                        "Không thể đính kèm ảnh. Vui lòng thử lại."
                    )
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onNativeHandoffReturned()
    }

    val isNearBottom by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            layout.totalItemsCount == 0 || lastVisible >= layout.totalItemsCount - 2
        }
    }

    // Auto-scroll only when user is already near the latest message
    val lastReplyLength = uiState.messages.lastOrNull()?.reply?.length ?: 0
    LaunchedEffect(uiState.messages.size, lastReplyLength) {
        if (uiState.messages.isNotEmpty() && isNearBottom) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = scheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "HomeCare AI",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại"
                        )
                    }
                },
                actions = {
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(onClick = { viewModel.startNewConversation() }) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = "Cuộc trò chuyện mới"
                            )
                        }
                    }
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Lịch sử trò chuyện"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.surface,
                    titleContentColor = scheme.onSurface,
                    navigationIconContentColor = scheme.onSurface,
                    actionIconContentColor = scheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.isLoadingHistory -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    uiState.historyError != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(HcSpacing.lg),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = uiState.historyError ?: "Không tải được lịch sử trò chuyện.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.error,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(HcSpacing.md))
                            OutlinedButton(onClick = {
                                uiState.conversationId?.let { viewModel.openConversation(it) }
                            }) {
                                Text("Thử lại")
                            }
                        }
                    }
                    uiState.messages.isEmpty() -> {
                        AiWelcomeContent(
                            onSelectSuggestion = { prompt -> viewModel.sendTextMessage(overrideText = prompt) }
                        )
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                horizontal = HcSpacing.base,
                                vertical = HcSpacing.md
                            ),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.lg)
                        ) {
                            if (uiState.hasMoreHistory) {
                                item(key = "load_older_history") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.isLoadingOlderHistory) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                        } else {
                                            OutlinedButton(onClick = { viewModel.loadOlderHistory() }) {
                                                Text("Tải tin nhắn cũ hơn")
                                            }
                                        }
                                    }
                                }
                            }
                            items(
                                items = uiState.messages,
                                key = { it.id },
                                contentType = { "ai-turn" }
                            ) { turn ->
                                val isActive = turn.runId != null && turn.runId == uiState.activeRunId ||
                                    (uiState.activeRunId == null && uiState.runPhase == AiRunPhase.SUBMITTING &&
                                        turn.id == uiState.messages.lastOrNull()?.id)
                                AiTurnItem(
                                    item = turn,
                                    isActiveTurn = isActive,
                                    runPhase = uiState.runPhase,
                                    runStatusLabel = if (isActive) uiState.runStatusLabel else null,
                                    confirmedDeviceId = uiState.confirmedDeviceId,
                                    actionStates = uiState.actionStates,
                                    onSelectChoice = { kind, ref, label, resourceId ->
                                        viewModel.sendSelection(kind, ref, label, resourceId = resourceId)
                                    },
                                    onSelectAddress = { addressId, label ->
                                        viewModel.sendSelection(
                                            selectionKind = "saved_address",
                                            selectedRef = null,
                                            label = label,
                                            addressId = addressId
                                        )
                                    },
                                    onEditAction = viewModel::setMaintenanceActionEditing,
                                    onCancelAction = viewModel::cancelMaintenanceAction,
                                    onConfirmAction = onExecuteMaintenanceAction,
                                    onNavigateNative = { destination ->
                                        viewModel.onNativeHandoffOpened(destination)
                                        onNavigateNative(destination)
                                    },
                                    onOpenAddressBook = {
                                        viewModel.onNativeHandoffOpened(AiNativeDestination.AddressBook)
                                        onNavigateNative(AiNativeDestination.AddressBook)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Contextual recovery & error banners (idempotent retry / manual reconnect / 409)
            if (uiState.pendingRetrySubmission != null || uiState.canReconnect || uiState.errorMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base, vertical = HcSpacing.xs),
                    shape = RoundedCornerShape(HcRadius.md),
                    color = scheme.errorContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HcSpacing.md, vertical = HcSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "Mất kết nối. Bạn có thể thử lại.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        if (uiState.pendingRetrySubmission != null || uiState.canReconnect) {
                            OutlinedButton(
                                onClick = {
                                    if (uiState.pendingRetrySubmission != null) {
                                        viewModel.retryPendingSubmission()
                                    } else {
                                        viewModel.reconnectActiveRun()
                                    }
                                }
                            ) {
                                Text(if (uiState.pendingRetrySubmission != null) "Gửi lại" else "Kết nối lại")
                            }
                        }
                    }
                }
            }

            AiMessageComposer(
                draft = uiState.draftText,
                pendingImage = uiState.pendingImage,
                isBusy = uiState.isBusy,
                canStop = uiState.canStop,
                onDraftChanged = viewModel::onDraftChanged,
                onPickImage = {
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearImage = viewModel::clearPendingImage,
                onSend = { viewModel.sendTextMessage() },
                onStop = { viewModel.stopActiveRun() }
            )
        }
    }
}

@Composable
private fun AiWelcomeContent(
    onSelectSuggestion: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = HcSpacing.base, vertical = HcSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "welcome_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = HcSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Bạn cần hỗ trợ gì?",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Trợ lý chăm sóc ngôi nhà của bạn.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        items(items = DEFAULT_SUGGESTIONS, key = { it.label }) { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSuggestion(item.prompt) },
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base, vertical = HcSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.md)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun AiMessageComposer(
    draft: String,
    pendingImage: AiPendingImageAttachment?,
    isBusy: Boolean,
    canStop: Boolean,
    onDraftChanged: (String) -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HcSpacing.base, vertical = HcSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(HcSpacing.xs)
    ) {
        if (pendingImage != null) {
            val sizeKb = ((pendingImage.sizeBytes + 1023) / 1024).coerceAtLeast(1)
            Surface(
                shape = RoundedCornerShape(HcRadius.md),
                color = scheme.secondaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(start = HcSpacing.md, end = HcSpacing.xs, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = scheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${pendingImage.displayName} · $sizeKb KB",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(
                        onClick = onClearImage,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Gỡ ảnh đính kèm",
                            tint = scheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(HcSpacing.sm)
        ) {
            IconButton(
                onClick = onPickImage,
                enabled = !isBusy,
                modifier = Modifier.size(HcTouchTarget.minSize)
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = "Đính kèm ảnh chẩn đoán",
                    tint = if (isBusy) scheme.onSurfaceVariant.copy(alpha = 0.5f) else scheme.primary
                )
            }

            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChanged,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Nhập câu hỏi...") },
                maxLines = 4,
                shape = RoundedCornerShape(HcRadius.xl),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surface,
                    unfocusedContainerColor = scheme.surface,
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outlineVariant
                )
            )

            val showStop = canStop
            val sendEnabled = !isBusy && (draft.trim().isNotEmpty() || pendingImage != null)
            Surface(
                modifier = Modifier
                    .size(HcTouchTarget.minSize)
                    .semantics {
                        contentDescription = if (showStop) "Dừng phản hồi" else "Gửi câu hỏi"
                    },
                shape = CircleShape,
                color = when {
                    showStop -> scheme.errorContainer
                    sendEnabled -> scheme.primary
                    else -> scheme.surfaceVariant
                }
            ) {
                IconButton(
                    onClick = { if (showStop) onStop() else if (sendEnabled) onSend() },
                    enabled = showStop || sendEnabled
                ) {
                    Icon(
                        imageVector = if (showStop) Icons.Default.Stop else Icons.Default.ArrowUpward,
                        contentDescription = if (showStop) "Dừng phản hồi" else "Gửi câu hỏi",
                        tint = when {
                            showStop -> scheme.onErrorContainer
                            sendEnabled -> scheme.onPrimary
                            else -> scheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        Text(
            text = "AI có thể mắc lỗi.",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun resolveDisplayName(
    resolver: ContentResolver,
    uri: Uri
): String? {
    val queried = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    val raw = queried ?: uri.lastPathSegment?.substringAfterLast('/')?.trim()
    return raw?.takeIf { it.isNotEmpty() && !it.all(Char::isDigit) }?.take(40)
}

internal fun detectSupportedImageMime(bytes: ByteArray): String? {
    if (bytes.size >= 3 &&
        bytes[0] == 0xFF.toByte() &&
        bytes[1] == 0xD8.toByte() &&
        bytes[2] == 0xFF.toByte()
    ) return "image/jpeg"
    if (bytes.size >= 8 &&
        bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte()
    ) return "image/png"
    if (bytes.size >= 12 &&
        bytes[0] == 'R'.code.toByte() &&
        bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() &&
        bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() &&
        bytes[9] == 'E'.code.toByte() &&
        bytes[10] == 'B'.code.toByte() &&
        bytes[11] == 'P'.code.toByte()
    ) return "image/webp"
    return null
}
