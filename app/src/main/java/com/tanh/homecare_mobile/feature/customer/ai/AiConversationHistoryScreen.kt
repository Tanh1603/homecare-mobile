package com.tanh.homecare_mobile.feature.customer.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanh.homecare_mobile.ui.components.HcShimmerBox
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiConversationHistoryScreen(
    viewModel: AiChatViewModel,
    onNavigateBack: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onNewConversation: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scheme = MaterialTheme.colorScheme
    var renameTarget by remember { mutableStateOf<AiConversationDto?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<AiConversationDto?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadConversations()
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Lịch sử trò chuyện",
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
                    IconButton(onClick = onNewConversation) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Cuộc trò chuyện mới"
                        )
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = uiState.conversationSearchQuery,
                onValueChange = viewModel::onConversationSearchChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HcSpacing.base, vertical = HcSpacing.sm),
                placeholder = { Text("Tìm cuộc trò chuyện...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (uiState.conversationSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onConversationSearchChanged("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Xóa tìm kiếm"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(HcRadius.lg)
            )

            if (uiState.isLoadingConversations && uiState.conversations.isNotEmpty()) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }

            uiState.conversationActionError?.let { actionError ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HcSpacing.base, vertical = HcSpacing.xs),
                    shape = RoundedCornerShape(HcRadius.md),
                    color = scheme.errorContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = HcSpacing.md, top = HcSpacing.xs, bottom = HcSpacing.xs, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HcSpacing.xs)
                    ) {
                        Text(
                            text = actionError,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.clearConversationActionError() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng thông báo lỗi",
                                tint = scheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.isLoadingConversations && uiState.conversations.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(HcSpacing.base),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            repeat(5) { idx ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(HcRadius.md),
                                    color = scheme.surface,
                                    border = BorderStroke(1.dp, scheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(HcSpacing.base),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HcShimmerBox(
                                            height = 15.dp,
                                            modifier = Modifier.fillMaxWidth(if (idx % 2 == 0) 0.72f else 0.58f)
                                        )
                                        HcShimmerBox(
                                            height = 12.dp,
                                            modifier = Modifier.fillMaxWidth(0.38f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    uiState.conversationsError != null && uiState.conversations.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(HcSpacing.lg),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = uiState.conversationsError ?: "Không tải được danh sách cuộc trò chuyện.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.error
                            )
                            Spacer(Modifier.height(HcSpacing.md))
                            OutlinedButton(onClick = { viewModel.loadConversations() }) {
                                Text("Thử lại")
                            }
                        }
                    }
                    uiState.conversations.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(HcSpacing.lg),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (uiState.conversationSearchQuery.isNotBlank()) {
                                    "Không tìm thấy cuộc trò chuyện phù hợp."
                                } else {
                                    "Chưa có cuộc trò chuyện nào."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface
                            )
                            Spacer(Modifier.height(HcSpacing.sm))
                            OutlinedButton(onClick = onNewConversation) {
                                Text("Bắt đầu hỏi HomeCare AI")
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(HcSpacing.base),
                            verticalArrangement = Arrangement.spacedBy(HcSpacing.sm)
                        ) {
                            items(items = uiState.conversations, key = { it.id }) { conv ->
                                var menuExpanded by remember(conv.id) { mutableStateOf(false) }
                                val isRowPending = conv.id in uiState.pendingConversationIds
                                val displayTitle = conv.title?.takeIf { it.isNotBlank() }
                                    ?: conv.preview?.takeIf { it.isNotBlank() }
                                    ?: "Cuộc trò chuyện HomeCare AI"
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isRowPending) { onSelectConversation(conv.id) },
                                    shape = RoundedCornerShape(HcRadius.md),
                                    color = scheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (conv.pinned) scheme.primary.copy(alpha = 0.45f) else scheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = HcSpacing.base, top = HcSpacing.md, bottom = HcSpacing.md, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (conv.pinned) {
                                                    Icon(
                                                        imageVector = Icons.Default.PushPin,
                                                        contentDescription = "Đã ghim",
                                                        tint = scheme.primary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                                Text(
                                                    text = displayTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = scheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            val meta = buildString {
                                                if (conv.busy || !conv.activeRunId.isNullOrBlank()) {
                                                    append("Đang xử lý")
                                                } else {
                                                    append("${conv.version} lượt trao đổi")
                                                }
                                                conv.updatedAt?.take(10)?.let {
                                                    append(" · ")
                                                    append(it)
                                                }
                                            }
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }

                                        Box {
                                            IconButton(
                                                enabled = !isRowPending,
                                                onClick = { menuExpanded = true }
                                            ) {
                                                if (isRowPending) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.MoreVert,
                                                        contentDescription = "Tùy chọn cuộc trò chuyện",
                                                        tint = scheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = menuExpanded,
                                                onDismissRequest = { menuExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(if (conv.pinned) "Bỏ ghim" else "Ghim lên đầu") },
                                                    leadingIcon = {
                                                        Icon(Icons.Default.PushPin, contentDescription = null)
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        viewModel.togglePinConversation(conv.id, !conv.pinned)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Đổi tên") },
                                                    leadingIcon = {
                                                        Icon(Icons.Default.Edit, contentDescription = null)
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        renameDraft = displayTitle
                                                        renameTarget = conv
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Xóa", color = scheme.error) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = null,
                                                            tint = scheme.error
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        deleteTarget = conv
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Đổi tên cuộc trò chuyện") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { if (it.length <= 120) renameDraft = it },
                    singleLine = true,
                    placeholder = { Text("Nhập tên mới...") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameDraft.trim().isNotEmpty(),
                    onClick = {
                        viewModel.renameConversation(target.id, renameDraft)
                        renameTarget = null
                    }
                ) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Hủy")
                }
            }
        )
    }

    deleteTarget?.let { target ->
        val isBusyConv = target.busy || !target.activeRunId.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xóa cuộc trò chuyện?") },
            text = {
                Text(
                    if (isBusyConv) {
                        "Cuộc trò chuyện này đang có phản hồi AI chạy dở. Xác nhận xóa sẽ dừng lượt xử lý hiện tại và xóa vĩnh viễn toàn bộ tin nhắn."
                    } else {
                        "Cuộc trò chuyện và toàn bộ tin nhắn bên trong sẽ bị xóa vĩnh viễn."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteConversation(target.id)
                        deleteTarget = null
                    }
                ) {
                    Text("Xóa", color = scheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Hủy")
                }
            }
        )
    }
}
