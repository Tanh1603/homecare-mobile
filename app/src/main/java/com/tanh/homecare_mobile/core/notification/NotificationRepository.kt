package com.tanh.homecare_mobile.core.notification

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NotificationRepository(
    private val apiService: NotificationApiService
) {
    private val _notifications = MutableStateFlow<List<NotificationItemDto>>(emptyList())
    val notifications: StateFlow<List<NotificationItemDto>> = _notifications.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    suspend fun fetchNotifications(): Result<List<NotificationItemDto>> {
        return try {
            val response = apiService.listNotifications(page = 1, size = 50)
            if (response.isSuccessful) {
                val items = response.body()?.data?.items.orEmpty()
                _notifications.value = items
                _unreadCount.value = items.count { !it.read }
                Result.success(items)
            } else {
                Result.failure(Exception("Lỗi tải thông báo (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAsRead(notificationId: String): Result<NotificationItemDto> {
        return try {
            val response = apiService.markAsRead(notificationId)
            if (response.isSuccessful && response.body()?.data != null) {
                val updated = response.body()!!.data!!
                val current = _notifications.value.map { item ->
                    if (item.id == notificationId) item.copy(read = true) else item
                }
                _notifications.value = current
                _unreadCount.value = current.count { !it.read }
                Result.success(updated)
            } else {
                Result.failure(Exception("Không thể đánh dấu đã đọc"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
