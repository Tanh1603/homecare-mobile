package com.tanh.homecare_mobile.feature.customer.activity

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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanh.homecare_mobile.core.notification.NotificationItemDto
import com.tanh.homecare_mobile.core.notification.NotificationRepository
import com.tanh.homecare_mobile.ui.components.HcEmptyState
import kotlinx.coroutines.launch

data class CustomerNotificationItem(
    val id: String,
    val type: String, // BOOKING, ORDER, WARRANTY, PROMO
    val title: String,
    val body: String,
    val timeAgo: String,
    val isRead: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationInboxScreen(
    repository: NotificationRepository? = null,
    notifications: List<CustomerNotificationItem> = emptyList(),
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val repoNotifications by repository?.notifications?.collectAsState() ?: remember { androidx.compose.runtime.mutableStateOf(emptyList<NotificationItemDto>()) }

    LaunchedEffect(repository) {
        repository?.fetchNotifications()
    }

    val displayList = if (repository != null) {
        repoNotifications.map { dto ->
            CustomerNotificationItem(
                id = dto.id,
                type = dto.eventType ?: "SYSTEM",
                title = dto.title,
                body = dto.body,
                timeAgo = dto.createdAt.take(16).replace("T", " "),
                isRead = dto.read
            )
        }
    } else {
        notifications
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thông báo") },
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
        if (displayList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                HcEmptyState(
                    title = "Hộp thư rỗng",
                    description = "Bạn chưa có thông báo mới nào từ hệ thống HomeCare.",
                    icon = Icons.Default.Notifications
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayList, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (!item.isRead) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!item.isRead && repository != null) {
                                    coroutineScope.launch {
                                        repository.markAsRead(item.id)
                                    }
                                }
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

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontWeight = if (!item.isRead) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.body,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.timeAgo,
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getNotifIcon(type: String) = when (type.uppercase()) {
    "WARRANTY" -> Icons.Default.Security
    "BOOKING" -> Icons.Default.Build
    "ORDER" -> Icons.Default.ShoppingBag
    "PROMO" -> Icons.Default.CardGiftcard
    else -> Icons.Default.CheckCircle
}

private fun getNotifBadgeBg(type: String) = when (type.uppercase()) {
    "WARRANTY" -> Color(0xFFDCFCE7)
    "BOOKING" -> Color(0xFFE0F2FE)
    "ORDER" -> Color(0xFFFEF3C7)
    "PROMO" -> Color(0xFFFCE7F3)
    else -> Color(0xFFF1F5F9)
}

private fun getNotifIconTint(type: String) = when (type.uppercase()) {
    "WARRANTY" -> Color(0xFF16A34A)
    "BOOKING" -> Color(0xFF0284C7)
    "ORDER" -> Color(0xFFD97706)
    "PROMO" -> Color(0xFFDB2777)
    else -> Color(0xFF64748B)
}
