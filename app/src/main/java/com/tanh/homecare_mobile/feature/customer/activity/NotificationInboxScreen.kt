package com.tanh.homecare_mobile.feature.customer.activity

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import com.tanh.homecare_mobile.core.notification.NotificationItemDto
import com.tanh.homecare_mobile.core.notification.NotificationRefreshBus
import com.tanh.homecare_mobile.core.notification.NotificationRepository
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import com.tanh.homecare_mobile.ui.components.HcErrorView
import com.tanh.homecare_mobile.ui.components.HcListSkeleton
import com.tanh.homecare_mobile.ui.theme.HcRadius
import com.tanh.homecare_mobile.ui.theme.HcSpacing
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
import com.tanh.homecare_mobile.ui.theme.hcSemanticColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class CustomerNotificationItem(
    val id: String,
    val type: String, // BOOKING, ORDER, WARRANTY, PROMO
    val title: String,
    val body: String,
    val timeAgo: String,
    val isRead: Boolean,
    val deeplink: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationInboxScreen(
    repository: NotificationRepository? = null,
    notifications: List<CustomerNotificationItem> = emptyList(),
    onBackClick: () -> Unit,
    onNotificationClick: (CustomerNotificationItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val repoNotifications by repository?.notifications?.collectAsState()
        ?: remember { mutableStateOf(emptyList<NotificationItemDto>()) }
    val isLoading by repository?.isLoading?.collectAsState()
        ?: remember { mutableStateOf(false) }
    val errorMessage by repository?.errorMessage?.collectAsState()
        ?: remember { mutableStateOf<String?>(null) }

    LaunchedEffect(repository) {
        val repo = repository ?: return@LaunchedEffect
        repo.fetchNotifications()
        NotificationRefreshBus.events.collectLatest {
            repo.fetchNotifications()
        }
    }

    LifecycleResumeEffect(repository) {
        if (repository != null) {
            coroutineScope.launch { repository.fetchNotifications() }
        }
        onPauseOrDispose {}
    }

    val displayList = if (repository != null) {
        repoNotifications.map { dto ->
            CustomerNotificationItem(
                id = dto.id,
                type = dto.eventType ?: "SYSTEM",
                title = dto.title,
                body = dto.body,
                timeAgo = formatLocalBookingTime(dto.createdAt)
                    ?: dto.createdAt.take(16).replace("T", " "),
                isRead = dto.read,
                deeplink = dto.deeplink
            )
        }
    } else {
        notifications
    }
    val hasUnread = displayList.any { !it.isRead }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notif_customer_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.notif_back_desc)
                        )
                    }
                },
                actions = {
                    if (repository != null && hasUnread) {
                        TextButton(
                            onClick = { coroutineScope.launch { repository.markAllAsRead() } },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.notif_mark_all_read),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (repository != null) {
                        IconButton(
                            onClick = { coroutineScope.launch { repository.fetchNotifications() } }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.notif_refresh_desc)
                            )
                        }
                    }
                },
                colors = hcPrimaryTopAppBarColors()
            )
        },
        modifier = modifier
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isLoading && displayList.isNotEmpty(),
            onRefresh = { coroutineScope.launch { repository?.fetchNotifications() } },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
        when {
            isLoading && displayList.isEmpty() -> {
                HcListSkeleton(
                    itemCount = 5,
                    modifier = Modifier.fillMaxSize()
                )
            }
            errorMessage != null && displayList.isEmpty() -> {
                HcErrorView(
                    message = errorMessage.orEmpty(),
                    onRetry = { coroutineScope.launch { repository?.fetchNotifications() } }
                )
            }
            displayList.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    HcEmptyState(
                        title = stringResource(R.string.notif_customer_empty_title),
                        description = stringResource(R.string.notif_customer_empty_desc),
                        icon = Icons.Default.Notifications
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(HcSpacing.md)
                ) {
                    items(displayList, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(HcRadius.lg),
                            colors = CardDefaults.cardColors(
                                containerColor = if (!item.isRead) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (!item.isRead) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!item.isRead && repository != null) {
                                        coroutineScope.launch {
                                            repository.markAsRead(item.id)
                                        }
                                    }
                                    onNotificationClick(item)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(getNotifBadgeBg(item.type)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getNotifIcon(item.type),
                                        contentDescription = null,
                                        tint = getNotifIconTint(item.type),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(HcSpacing.md))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontWeight = if (!item.isRead) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(HcSpacing.xs))
                                    Text(
                                        text = item.body,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.timeAgo,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (repository != null) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch { repository.deleteNotification(item.id) }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Xóa thông báo",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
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

private enum class NotificationVisualCategory {
    WARRANTY,
    BOOKING,
    ORDER,
    PROMO,
    SYSTEM
}

private fun classifyNotificationCategory(type: String): NotificationVisualCategory {
    val upper = type.uppercase()
    return when {
        upper.contains("PROMO") || upper.contains("VOUCHER") -> NotificationVisualCategory.PROMO
        upper.contains("WARRANTY") -> NotificationVisualCategory.WARRANTY
        upper.contains("ORDER") || upper.contains("PAYMENT") || upper.contains("REFUND") || upper.contains("RETURN") ->
            NotificationVisualCategory.ORDER
        upper.contains("BOOKING") || upper.contains("QUOTATION") || upper.contains("SERVICE_REQUEST") ||
            upper.contains("INSTALLATION") || upper.contains("DISPUTE") || upper.contains("CARE") ||
            upper.contains("SCHEDULE") -> NotificationVisualCategory.BOOKING
        else -> NotificationVisualCategory.SYSTEM
    }
}

private fun getNotifIcon(type: String) = when (classifyNotificationCategory(type)) {
    NotificationVisualCategory.WARRANTY -> Icons.Default.Security
    NotificationVisualCategory.BOOKING -> Icons.Default.Build
    NotificationVisualCategory.ORDER -> Icons.Default.ShoppingBag
    NotificationVisualCategory.PROMO -> Icons.Default.CardGiftcard
    NotificationVisualCategory.SYSTEM -> Icons.Default.CheckCircle
}

@Composable
private fun getNotifBadgeBg(type: String) = when (classifyNotificationCategory(type)) {
    NotificationVisualCategory.WARRANTY -> MaterialTheme.hcSemanticColors.successContainer
    NotificationVisualCategory.BOOKING -> MaterialTheme.hcSemanticColors.infoContainer
    NotificationVisualCategory.ORDER -> MaterialTheme.hcSemanticColors.warningContainer
    NotificationVisualCategory.PROMO -> MaterialTheme.colorScheme.primaryContainer
    NotificationVisualCategory.SYSTEM -> MaterialTheme.colorScheme.surfaceVariant
}

@Composable
private fun getNotifIconTint(type: String) = when (classifyNotificationCategory(type)) {
    NotificationVisualCategory.WARRANTY -> MaterialTheme.hcSemanticColors.success
    NotificationVisualCategory.BOOKING -> MaterialTheme.hcSemanticColors.info
    NotificationVisualCategory.ORDER -> MaterialTheme.hcSemanticColors.warning
    NotificationVisualCategory.PROMO -> MaterialTheme.colorScheme.onPrimaryContainer
    NotificationVisualCategory.SYSTEM -> MaterialTheme.colorScheme.onSurfaceVariant
}
