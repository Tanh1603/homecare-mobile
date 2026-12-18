package com.tanh.homecare_mobile.feature.technician.profile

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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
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
import com.tanh.homecare_mobile.ui.theme.hcPrimaryTopAppBarColors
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
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class TechNotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val bookingId: String? = null,
    val isRead: Boolean = false,
    val createdAt: String = "Vừa xong"
)

private fun extractBookingId(dto: NotificationItemDto): String? {
    val link = dto.deeplink?.trim().orEmpty()
    if (link.isNotBlank()) {
        val uri = runCatching { java.net.URI(link) }.getOrNull()
        val segments = (uri?.path ?: "").split('/').filter(String::isNotBlank)
        val customScheme = uri?.scheme.equals("homecare", ignoreCase = true) && !uri?.host.isNullOrBlank()
        val target = if (customScheme) uri?.host else segments.firstOrNull()
        val id = if (customScheme) segments.firstOrNull() else segments.getOrNull(1)
        if (!id.isNullOrBlank() && (target.equals("bookings", ignoreCase = true) || target.equals("requests", ignoreCase = true))) {
            return id
        }
    }
    if (dto.body.contains("#")) {
        val code = dto.body.substringAfter("#").trim().takeWhile { it.isLetterOrDigit() || it == '-' }
        if (code.isNotBlank()) return code
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechNotificationInboxScreen(
    repository: NotificationRepository? = null,
    notifications: List<TechNotificationItem> = emptyList(),
    onNavigateBack: () -> Unit,
    onNavigateToJobDetail: (bookingId: String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val repoNotifications by repository?.notifications?.collectAsState()
        ?: remember { mutableStateOf(emptyList()) }
    val isLoading by repository?.isLoading?.collectAsState()
        ?: remember { mutableStateOf(false) }
    val errorMessage by repository?.errorMessage?.collectAsState()
        ?: remember { val mutableStateOf = mutableStateOf<String?>(null)
            mutableStateOf
        }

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
            TechNotificationItem(
                id = dto.id,
                title = dto.title,
                body = dto.body,
                bookingId = extractBookingId(dto),
                isRead = dto.read,
                createdAt = formatLocalBookingTime(dto.createdAt)
                    ?: dto.createdAt.take(16).replace("T", " ")
            )
        }
    } else {
        notifications
    }
    val hasUnread = displayList.any { !it.isRead }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notif_tech_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
        }
    ) { paddingValues ->
        when {
            isLoading && displayList.isEmpty() -> {
                HcListSkeleton(
                    itemCount = 5,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                )
            }
            errorMessage != null && displayList.isEmpty() -> {
                HcErrorView(
                    message = errorMessage.orEmpty(),
                    onRetry = { coroutineScope.launch { repository?.fetchNotifications() } },
                    modifier = Modifier.padding(paddingValues)
                )
            }
            displayList.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    HcEmptyState(
                        title = stringResource(R.string.notif_tech_empty_title),
                        description = stringResource(R.string.notif_tech_empty_desc),
                        icon = Icons.Default.Notifications
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(HcSpacing.base),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayList, key = { it.id }) { notif ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!notif.isRead && repository != null) {
                                        coroutineScope.launch {
                                            repository.markAsRead(notif.id)
                                        }
                                    }
                                    if (notif.bookingId != null) {
                                        onNavigateToJobDetail(notif.bookingId)
                                    }
                                },
                            shape = RoundedCornerShape(HcRadius.md),
                            colors = CardDefaults.cardColors(
                                containerColor = if (!notif.isRead) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                                        .background(
                                            if (!notif.isRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Assignment,
                                        contentDescription = null,
                                        tint = if (!notif.isRead) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(HcSpacing.md))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = notif.title,
                                        fontWeight = if (!notif.isRead) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(HcSpacing.xs))
                                    Text(
                                        text = notif.body,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(HcSpacing.sm))
                                    Text(
                                        text = notif.createdAt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (repository != null) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch { repository.deleteNotification(notif.id) }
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
