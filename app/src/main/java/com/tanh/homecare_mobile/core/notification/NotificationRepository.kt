package com.tanh.homecare_mobile.core.notification

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object NotificationRefreshBus {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val events: SharedFlow<Unit> = _events.asSharedFlow()

    fun notifyPushReceived() {
        _events.tryEmit(Unit)
    }
}

class NotificationRepository(
    private val apiService: NotificationApiService,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private val _notifications = MutableStateFlow<List<NotificationItemDto>>(emptyList())
    val notifications: StateFlow<List<NotificationItemDto>> = _notifications.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val fetchLock = Mutex()
    private var inFlightFetch: CompletableDeferred<Result<List<NotificationItemDto>>>? = null
    private var lastFetchedAtMs: Long = 0L
    private var generation: Long = 0L

    suspend fun fetchNotifications(force: Boolean = false): Result<List<NotificationItemDto>> {
        var existing: CompletableDeferred<Result<List<NotificationItemDto>>>? = null
        var created: CompletableDeferred<Result<List<NotificationItemDto>>>? = null
        var requestGeneration = 0L

        fetchLock.withLock {
            inFlightFetch?.let {
                existing = it
                return@withLock
            }
            val elapsed = nowMs() - lastFetchedAtMs
            if (!force && lastFetchedAtMs > 0L && elapsed in 0 until FRESH_WINDOW_MS) {
                return Result.success(_notifications.value)
            }
            val deferred = CompletableDeferred<Result<List<NotificationItemDto>>>()
            inFlightFetch = deferred
            created = deferred
            requestGeneration = generation
        }

        existing?.let { return it.await() }

        val deferred = created!!
        _isLoading.value = true
        _errorMessage.value = null
        val result = try {
            val response = apiService.listNotifications(page = 1, size = 50)
            if (response.isSuccessful) {
                val items = response.body()?.data?.items.orEmpty()
                if (requestGeneration == generation) {
                    _notifications.value = items
                    lastFetchedAtMs = nowMs()
                    val serverUnread = runCatching { apiService.getUnreadCount() }
                        .getOrNull()
                        ?.takeIf { it.isSuccessful }
                        ?.body()?.data?.get("count")
                        ?.toInt()
                    _unreadCount.value = serverUnread ?: items.count { !it.read }
                }
                Result.success(items)
            } else {
                val msg = "Lỗi tải thông báo (${response.code()})"
                if (requestGeneration == generation) {
                    _errorMessage.value = msg
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            if (requestGeneration == generation) {
                _errorMessage.value = e.message ?: "Không thể kết nối máy chủ thông báo"
            }
            Result.failure(e)
        } finally {
            _isLoading.value = false
            fetchLock.withLock {
                if (inFlightFetch === deferred) {
                    inFlightFetch = null
                }
            }
        }

        deferred.complete(result)
        return result
    }

    suspend fun fetchUnreadCount(): Result<Int> {
        val requestGeneration = generation
        return try {
            val response = apiService.getUnreadCount()
            if (response.isSuccessful) {
                val count = (response.body()?.data?.get("count") ?: 0L).toInt().coerceAtLeast(0)
                if (requestGeneration == generation) {
                    _unreadCount.value = count
                }
                Result.success(count)
            } else {
                Result.failure(Exception("Lỗi tải số thông báo chưa đọc (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAllAsRead(): Result<Int> {
        val requestGeneration = generation
        val previousItems = _notifications.value
        val previousUnread = _unreadCount.value

        _notifications.value = previousItems.map { it.copy(read = true) }
        _unreadCount.value = 0

        return try {
            val response = apiService.markAllAsRead()
            if (response.isSuccessful) {
                val updated = response.body()?.data?.get("updated") ?: 0
                Result.success(updated)
            } else {
                if (requestGeneration == generation) {
                    _notifications.value = previousItems
                    _unreadCount.value = previousUnread
                }
                Result.failure(Exception("Không thể đánh dấu tất cả đã đọc (${response.code()})"))
            }
        } catch (e: Exception) {
            if (requestGeneration == generation) {
                _notifications.value = previousItems
                _unreadCount.value = previousUnread
            }
            Result.failure(e)
        }
    }

    suspend fun markAsRead(notificationId: String): Result<NotificationItemDto> {
        val requestGeneration = generation
        val target = _notifications.value.firstOrNull { it.id == notificationId }
        val wasUnread = target != null && !target.read

        if (wasUnread) {
            _notifications.value = _notifications.value.map { item ->
                if (item.id == notificationId) item.copy(read = true) else item
            }
            _unreadCount.value = (_unreadCount.value - 1).coerceAtLeast(0)
        }

        return try {
            val response = apiService.markAsRead(notificationId)
            if (response.isSuccessful && response.body()?.data != null) {
                val updated = response.body()!!.data!!
                if (requestGeneration == generation) {
                    _notifications.value = _notifications.value.map { item ->
                        if (item.id == notificationId) updated.copy(read = true) else item
                    }
                }
                Result.success(updated)
            } else {
                rollbackSingleRead(requestGeneration, notificationId, wasUnread)
                Result.failure(Exception("Không thể đánh dấu đã đọc"))
            }
        } catch (e: Exception) {
            rollbackSingleRead(requestGeneration, notificationId, wasUnread)
            Result.failure(e)
        }
    }

    private fun rollbackSingleRead(
        requestGeneration: Long,
        notificationId: String,
        wasUnread: Boolean
    ) {
        if (requestGeneration != generation || !wasUnread) return
        _notifications.value = _notifications.value.map { item ->
            if (item.id == notificationId) item.copy(read = false) else item
        }
        _unreadCount.value = _unreadCount.value + 1
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val requestGeneration = generation
        val previousItems = _notifications.value
        val previousUnread = _unreadCount.value
        val removedWasUnread = previousItems.any { it.id == notificationId && !it.read }

        _notifications.value = previousItems.filterNot { it.id == notificationId }
        if (removedWasUnread) {
            _unreadCount.value = (previousUnread - 1).coerceAtLeast(0)
        }

        return try {
            val response = apiService.deleteNotification(notificationId)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                if (requestGeneration == generation) {
                    _notifications.value = previousItems
                    _unreadCount.value = previousUnread
                }
                Result.failure(Exception("Không thể xóa thông báo (${response.code()})"))
            }
        } catch (e: Exception) {
            if (requestGeneration == generation) {
                _notifications.value = previousItems
                _unreadCount.value = previousUnread
            }
            Result.failure(e)
        }
    }

    /** Clears local notification state and invalidates in-flight responses on logout/account switch. */
    fun clearLocalState() {
        generation += 1
        lastFetchedAtMs = 0L
        _notifications.value = emptyList()
        _unreadCount.value = 0
        _errorMessage.value = null
        _isLoading.value = false
    }

    companion object {
        private const val FRESH_WINDOW_MS = 15_000L
    }
}
