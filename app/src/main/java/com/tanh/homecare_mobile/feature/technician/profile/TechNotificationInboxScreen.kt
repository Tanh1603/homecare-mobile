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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.tanh.homecare_mobile.ui.theme.HcBrandSecondary
import kotlinx.coroutines.launch

data class TechNotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val bookingId: String? = null,
    val isRead: Boolean = false,
    val createdAt: String = "Vừa xong"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechNotificationInboxScreen(
    repository: NotificationRepository? = null,
    notifications: List<TechNotificationItem> = emptyList(),
    onNavigateBack: () -> Unit,
    onNavigateToJobDetail: (bookingId: String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val repoNotifications by repository?.notifications?.collectAsState() ?: remember { androidx.compose.runtime.mutableStateOf(emptyList<NotificationItemDto>()) }

    LaunchedEffect(repository) {
        repository?.fetchNotifications()
    }

    val displayList = if (repository != null) {
        repoNotifications.map { dto ->
            TechNotificationItem(
                id = dto.id,
                title = dto.title,
                body = dto.body,
                bookingId = if (dto.eventType == "BOOKING" || dto.body.contains("#")) {
                    dto.body.substringAfter("#", "").take(8).ifEmpty { null }
                } else null,
                isRead = dto.read,
                createdAt = dto.createdAt.take(16).replace("T", " ")
            )
        }
    } else {
        notifications
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thông báo điều phối", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        if (displayList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                HcEmptyState(
                    title = "Không có thông báo mới",
                    description = "Bạn chưa có thông báo điều phối ca trực hoặc lệnh phân công mới.",
                    icon = Icons.Default.Notifications
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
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
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (!notif.isRead) {
                                HcBrandSecondary.copy(alpha = 0.08f)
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
                                    .background(if (!notif.isRead) HcBrandSecondary else Color(0xFFE2E8F0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = null,
                                    tint = if (!notif.isRead) Color.White else Color(0xFF64748B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notif.title,
                                    fontWeight = if (!notif.isRead) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = notif.body,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = notif.createdAt,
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
