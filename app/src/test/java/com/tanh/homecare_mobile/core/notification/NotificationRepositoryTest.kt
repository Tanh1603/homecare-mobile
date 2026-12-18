package com.tanh.homecare_mobile.core.notification

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class NotificationRepositoryTest {

    private class FakeNotificationApiService(
        var shouldSucceed: Boolean = true,
        var notifications: List<NotificationItemDto> = emptyList()
    ) : NotificationApiService {
        override suspend fun registerDevice(request: RegisterDeviceRequest): Response<ApiEnvelope<DeviceRegistrationResponse>> {
            return Response.success(ApiEnvelope(success = true, code = 200, message = "OK", data = null))
        }

        override suspend fun unregisterDevice(deviceId: String): Response<ApiEnvelope<Unit>> {
            return Response.success(ApiEnvelope(success = true, code = 200, message = "Deleted", data = Unit))
        }

        override suspend fun listNotifications(page: Int, size: Int): Response<ApiEnvelope<PageResponse<NotificationItemDto>>> {
            return if (shouldSucceed) {
                Response.success(
                    ApiEnvelope(
                        success = true,
                        code = 200,
                        message = "OK",
                        data = PageResponse(
                            items = notifications,
                            page = 1,
                            size = 50,
                            total = notifications.size.toLong(),
                            totalPages = 1
                        )
                    )
                )
            } else {
                Response.error(500, "Server error".toResponseBody("text/plain".toMediaType()))
            }
        }

        override suspend fun getUnreadCount(): Response<ApiEnvelope<Map<String, Long>>> {
            val count = notifications.count { !it.read }.toLong()
            return Response.success(ApiEnvelope(success = true, code = 200, message = "OK", data = mapOf("count" to count)))
        }

        override suspend fun markAllAsRead(): Response<ApiEnvelope<Map<String, Int>>> {
            val updated = notifications.count { !it.read }
            notifications = notifications.map { it.copy(read = true) }
            return Response.success(ApiEnvelope(success = true, code = 200, message = "Updated", data = mapOf("updated" to updated)))
        }

        override suspend fun markAsRead(notificationId: String): Response<ApiEnvelope<NotificationItemDto>> {
            val item = notifications.firstOrNull { it.id == notificationId }
            return if (item != null) {
                Response.success(ApiEnvelope(success = true, code = 200, message = "OK", data = item.copy(read = true)))
            } else {
                Response.error(404, "Not found".toResponseBody("text/plain".toMediaType()))
            }
        }

        override suspend fun deleteNotification(notificationId: String): Response<Unit> {
            val existed = notifications.any { it.id == notificationId }
            return if (existed) {
                notifications = notifications.filterNot { it.id == notificationId }
                Response.success(204, Unit)
            } else {
                Response.error(404, "Not found".toResponseBody("text/plain".toMediaType()))
            }
        }
    }

    @Test
    fun testFetchNotificationsSuccessAndCountsUnread() = runBlocking {
        val fakeApi = FakeNotificationApiService(
            shouldSucceed = true,
            notifications = listOf(
                NotificationItemDto("1", "u1", "BOOKING", "Đơn mới", "Thợ đã nhận", false, null, "2026-11-13T10:00:00Z"),
                NotificationItemDto("2", "u1", "ORDER", "Đơn hàng", "Đã giao", true, "2026-11-13T09:00:00Z", "2026-11-13T08:00:00Z")
            )
        )
        val repository = NotificationRepository(fakeApi)
        val result = repository.fetchNotifications()

        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull()?.size)
        assertEquals(1, repository.unreadCount.value)
    }

    @Test
    fun testMarkAsReadUpdatesState() = runBlocking {
        val fakeApi = FakeNotificationApiService(
            shouldSucceed = true,
            notifications = listOf(
                NotificationItemDto("1", "u1", "BOOKING", "Đơn mới", "Thợ đã nhận", false, null, "2026-11-13T10:00:00Z")
            )
        )
        val repository = NotificationRepository(fakeApi)
        repository.fetchNotifications()
        assertEquals(1, repository.unreadCount.value)

        val markRes = repository.markAsRead("1")
        assertTrue(markRes.isSuccess)
        assertEquals(0, repository.unreadCount.value)
        assertTrue(repository.notifications.value.first().read)
    }

    @Test
    fun testFetchUnreadCountAndMarkAllAsRead() = runBlocking {
        val fakeApi = FakeNotificationApiService(
            shouldSucceed = true,
            notifications = listOf(
                NotificationItemDto("1", "u1", "BOOKING", "Đơn mới", "Thợ đã nhận", false, null, "2026-11-13T10:00:00Z"),
                NotificationItemDto("2", "u1", "ORDER", "Đơn hàng", "Chờ xử lý", false, null, "2026-11-13T09:00:00Z")
            )
        )
        val repository = NotificationRepository(fakeApi)
        val countRes = repository.fetchUnreadCount()
        assertEquals(2, countRes.getOrNull())
        assertEquals(2, repository.unreadCount.value)

        val readAllRes = repository.markAllAsRead()
        assertEquals(2, readAllRes.getOrNull())
        assertEquals(0, repository.unreadCount.value)
    }

    @Test
    fun testFetchNotificationsFailurePopulatesErrorAndClearsOnRetry() = runBlocking {
        val fakeApi = FakeNotificationApiService(
            shouldSucceed = false,
            notifications = listOf(
                NotificationItemDto(
                    id = "1",
                    recipientId = "u1",
                    eventType = "booking.assigned.v1",
                    title = "Đã phân công kỹ thuật viên",
                    body = "KTV đang đến",
                    read = false,
                    readAt = null,
                    createdAt = "2026-12-01T10:00:00Z",
                    deeplink = "homecare://requests/bk-1"
                )
            )
        )
        val repository = NotificationRepository(fakeApi)

        val failRes = repository.fetchNotifications()
        assertTrue(failRes.isFailure)
        assertEquals("Lỗi tải thông báo (500)", repository.errorMessage.value)
        assertEquals(false, repository.isLoading.value)

        fakeApi.shouldSucceed = true
        val okRes = repository.fetchNotifications()
        assertTrue(okRes.isSuccess)
        assertEquals(null, repository.errorMessage.value)
        assertEquals("homecare://requests/bk-1", repository.notifications.value.first().deeplink)
    }

    @Test
    fun testDeleteNotificationRemovesItemAndUpdatesUnreadCount() = runBlocking {
        val fakeApi = FakeNotificationApiService(
            shouldSucceed = true,
            notifications = listOf(
                NotificationItemDto("1", "u1", "BOOKING", "Đơn mới", "Thợ đã nhận", false, null, "2026-11-13T10:00:00Z"),
                NotificationItemDto("2", "u1", "ORDER", "Đơn hàng", "Đã giao", true, "2026-11-13T09:00:00Z", "2026-11-13T08:00:00Z")
            )
        )
        val repository = NotificationRepository(fakeApi)
        repository.fetchNotifications()
        assertEquals(2, repository.notifications.value.size)
        assertEquals(1, repository.unreadCount.value)

        val delRes = repository.deleteNotification("1")
        assertTrue(delRes.isSuccess)
        assertEquals(1, repository.notifications.value.size)
        assertEquals("2", repository.notifications.value.first().id)
        assertEquals(0, repository.unreadCount.value)
    }
}
