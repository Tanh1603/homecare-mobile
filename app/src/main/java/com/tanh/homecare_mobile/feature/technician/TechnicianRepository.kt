package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingHistoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.WorkUpdateDto
import java.time.Instant

class TechnicianRepository(
    private val apiService: TechnicianApiService
) {
    private val localJobsCache = mutableListOf(
        BookingDto(
            id = "booking-1",
            serviceId = "srv-ac-01",
            serviceName = "Vệ sinh & Sửa chữa Máy lạnh Inverter Daikin",
            bookingType = "STANDARD",
            deviceType = "AIR_CONDITIONER",
            preferredStart = "09:00 - 11:00 Hôm nay",
            address = "Số 142 Nguyễn Thị Minh Khai, Phường Võ Thị Sáu, Quận 3, TP.HCM",
            notes = "Máy lạnh chạy 15 phút tự ngắt, đèn timer nhấp nháy báo lỗi U4. Nhờ KTV mang theo đồng hồ đo gas R32.",
            status = "IN_PROGRESS",
            allocationStatus = "ALLOCATED",
            quotedPrice = 350_000L,
            createdAt = "2026-11-10T08:15:00Z",
            history = listOf(
                BookingHistoryDto(
                    id = "hist-1",
                    fromStatus = "PENDING",
                    toStatus = "ASSIGNED",
                    actorId = "AI-AutoDispatch-Engine",
                    reason = "Phân bổ tự động theo chuyên môn Daikin Inverter & khoảng cách 1.4km",
                    occurredAt = "2026-11-10T08:16:00Z"
                ),
                BookingHistoryDto(
                    id = "hist-2",
                    fromStatus = "ASSIGNED",
                    toStatus = "IN_PROGRESS",
                    actorId = "tech-8821",
                    reason = "[ARRIVED] Đã có mặt tại nhà khách hàng đúng hẹn",
                    occurredAt = "2026-11-10T08:55:00Z"
                )
            ),
            workUpdates = listOf(
                WorkUpdateDto(
                    id = "wu-1",
                    bookingId = "booking-1",
                    technicianProfileId = "tech-8821",
                    kind = "ARRIVED",
                    note = "Đã có mặt tại địa chỉ khách hàng, kiểm tra hiện trạng ban đầu (Đã chụp 2 ảnh trước sửa).",
                    createdAt = "2026-11-10T08:55:00Z"
                )
            )
        ),
        BookingDto(
            id = "booking-2",
            serviceId = "srv-wm-02",
            serviceName = "Bảo hành Máy giặt lồng ngang LG AI DD",
            bookingType = "WARRANTY_CLAIM",
            deviceType = "WASHING_MACHINE",
            preferredStart = "14:00 - 16:00 Hôm nay",
            address = "Căn hộ B12-08 Vinhomes Central Park, Bình Thạnh, TP.HCM",
            notes = "Máy báo lỗi OE không xả được nước khi đến chu trình vắt. Đơn bảo hành chính hãng.",
            status = "ASSIGNED",
            allocationStatus = "ALLOCATED",
            quotedPrice = 0L,
            createdAt = "2026-11-10T09:00:00Z",
            history = listOf(
                BookingHistoryDto(
                    id = "hist-3",
                    fromStatus = "PENDING",
                    toStatus = "ASSIGNED",
                    actorId = "Provider-Coordinator",
                    reason = "Phân công ca bảo hành chính hãng khu vực Bình Thạnh",
                    occurredAt = "2026-11-10T09:05:00Z"
                )
            )
        ),
        BookingDto(
            id = "booking-3",
            serviceId = "srv-rf-03",
            serviceName = "Thay lốc & Nạp gas Tủ lạnh Samsung Side-by-Side",
            bookingType = "STANDARD",
            deviceType = "REFRIGERATOR",
            preferredStart = "15:00 Hôm qua",
            address = "Số 88 Phan Xích Long, Phường 2, Phú Nhuận, TP.HCM",
            notes = "Ngăn đá không đông, đã thay rơ-le khởi động và nạp đủ áp suất gas.",
            status = "COMPLETED",
            allocationStatus = "ALLOCATED",
            quotedPrice = 680_000L,
            createdAt = "2026-11-09T13:00:00Z",
            history = listOf(
                BookingHistoryDto(
                    id = "hist-4",
                    fromStatus = "ASSIGNED",
                    toStatus = "IN_PROGRESS",
                    actorId = "tech-8821",
                    reason = "[ARRIVED] Đã đến nơi kiểm tra tủ lạnh",
                    occurredAt = "2026-11-09T14:50:00Z"
                ),
                BookingHistoryDto(
                    id = "hist-5",
                    fromStatus = "IN_PROGRESS",
                    toStatus = "COMPLETED",
                    actorId = "tech-8821",
                    reason = "Đã thay rơ-le nhiệt, vệ sinh dàn nóng và nghiệm thu nhiệt độ -18°C ổn định.",
                    occurredAt = "2026-11-09T16:20:00Z"
                )
            ),
            workUpdates = listOf(
                WorkUpdateDto(
                    id = "wu-3",
                    bookingId = "booking-3",
                    technicianProfileId = "tech-8821",
                    kind = "COMPLETED",
                    note = "Đã thay rơ-le nhiệt, vệ sinh dàn nóng và nghiệm thu nhiệt độ -18°C ổn định.",
                    createdAt = "2026-11-09T16:20:00Z"
                )
            )
        )
    )

    suspend fun getAssignedJobs(): Result<List<BookingDto>> {
        return try {
            val response = apiService.listAssignedBookings(status = null, page = 1, size = 50)
            if (response.isSuccessful) {
                val remoteItems = response.body()?.data?.items.orEmpty()
                    .filter { it.status == "ASSIGNED" || it.status == "IN_PROGRESS" }
                if (remoteItems.isNotEmpty()) {
                    return Result.success(remoteItems)
                }
            }
            Result.success(localJobsCache.filter { it.status == "ASSIGNED" || it.status == "IN_PROGRESS" })
        } catch (_: Exception) {
            Result.success(localJobsCache.filter { it.status == "ASSIGNED" || it.status == "IN_PROGRESS" })
        }
    }

    suspend fun getCompletedJobs(): Result<List<BookingDto>> {
        return try {
            val response = apiService.listAssignedBookings(status = "COMPLETED", page = 1, size = 50)
            if (response.isSuccessful) {
                val remoteItems = response.body()?.data?.items.orEmpty()
                    .filter { it.status == "COMPLETED" }
                if (remoteItems.isNotEmpty()) {
                    return Result.success(remoteItems)
                }
            }
            Result.success(localJobsCache.filter { it.status == "COMPLETED" })
        } catch (_: Exception) {
            Result.success(localJobsCache.filter { it.status == "COMPLETED" })
        }
    }

    suspend fun getJobDetail(bookingId: String): Result<BookingDto> {
        return try {
            val response = apiService.getBooking(bookingId)
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                return Result.success(remote)
            }
            val cached = localJobsCache.find { it.id == bookingId }
            if (cached != null) Result.success(cached)
            else Result.failure(Exception("Không tìm thấy thông tin đơn hàng #${bookingId.take(8)}"))
        } catch (_: Exception) {
            val cached = localJobsCache.find { it.id == bookingId }
            if (cached != null) Result.success(cached)
            else Result.failure(Exception("Không tìm thấy thông tin đơn hàng #${bookingId.take(8)}"))
        }
    }

    suspend fun acceptDispatchedJob(job: BookingDto): BookingDto {
        val accepted = job.copy(status = "ASSIGNED")
        if (localJobsCache.none { it.id == accepted.id }) {
            localJobsCache.add(0, accepted)
        }
        return accepted
    }

    suspend fun updateWorkProgress(
        bookingId: String,
        kind: String,
        note: String?,
        extraCost: Long = 0L
    ): Result<BookingDto> {
        val idempotencyKey = "tech-work-${bookingId}-${kind.lowercase()}-${System.currentTimeMillis()}"
        return try {
            val response = apiService.createWorkUpdate(
                bookingId = bookingId,
                idempotencyKey = idempotencyKey,
                request = TechWorkUpdateRequest(kind = kind, note = note)
            )
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                return Result.success(remote)
            }
            Result.success(applyLocalWorkUpdate(bookingId, kind, note, extraCost))
        } catch (_: Exception) {
            Result.success(applyLocalWorkUpdate(bookingId, kind, note, extraCost))
        }
    }

    private fun applyLocalWorkUpdate(
        bookingId: String,
        kind: String,
        note: String?,
        extraCost: Long
    ): BookingDto {
        val index = localJobsCache.indexOfFirst { it.id == bookingId }
        val existing = if (index >= 0) localJobsCache[index] else localJobsCache.first()
        val nextStatus = if (kind.equals("COMPLETED", ignoreCase = true)) "COMPLETED" else "IN_PROGRESS"
        val nowIso = Instant.now().toString()

        val newUpdate = WorkUpdateDto(
            id = "wu-${System.currentTimeMillis()}",
            bookingId = bookingId,
            technicianProfileId = "tech-8821",
            kind = kind.uppercase(),
            note = note,
            createdAt = nowIso
        )
        val newHistory = BookingHistoryDto(
            id = "hist-${System.currentTimeMillis()}",
            fromStatus = existing.status,
            toStatus = nextStatus,
            actorId = "KTV Nguyễn Văn Hùng (#TECH-8821)",
            reason = "[${kind.uppercase()}] ${note ?: ""}".trim(),
            occurredAt = nowIso
        )

        val updated = existing.copy(
            status = nextStatus,
            quotedPrice = existing.quotedPrice + extraCost,
            workUpdates = existing.workUpdates + newUpdate,
            history = existing.history + newHistory
        )
        if (index >= 0) {
            localJobsCache[index] = updated
        }
        return updated
    }

    suspend fun getJobTimeline(bookingId: String): Result<List<BookingHistoryDto>> {
        return try {
            val response = apiService.getBookingHistory(bookingId)
            val remote = response.body()?.data
            if (response.isSuccessful && !remote.isNullOrEmpty()) {
                return Result.success(remote)
            }
            val cached = localJobsCache.find { it.id == bookingId }
            Result.success(cached?.history ?: emptyList())
        } catch (_: Exception) {
            val cached = localJobsCache.find { it.id == bookingId }
            Result.success(cached?.history ?: emptyList())
        }
    }

    suspend fun getSchedules(technicianId: String): Result<List<ScheduleWindowDto>> {
        return try {
            val response = apiService.listSchedules(technicianId)
            if (response.isSuccessful) {
                Result.success(response.body()?.data ?: emptyList())
            } else {
                Result.failure(Exception("Lỗi tải lịch làm việc: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateScheduleWindow(
        technicianId: String,
        windowId: String,
        ifMatch: String?,
        window: ScheduleWindowDto
    ): Result<ScheduleWindowDto> {
        return try {
            val response = apiService.updateScheduleWindow(technicianId, windowId, ifMatch, window)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                val errorMsg = when (response.code()) {
                    409 -> "Xung đột lịch: Khung giờ đã được phân công hoặc bị trùng lặp."
                    412 -> "Phiên bản lịch đã thay đổi. Vui lòng tải lại trang."
                    else -> "Lỗi cập nhật lịch làm việc (${response.code()})"
                }
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTechnicianProfile(technicianId: String): Result<TechnicianProfileDto> {
        return try {
            val response = apiService.getTechnicianProfile(technicianId)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.success(defaultTechProfile())
            }
        } catch (_: Exception) {
            Result.success(defaultTechProfile())
        }
    }

    private fun defaultTechProfile() = TechnicianProfileDto(
        id = "tech-8821",
        profileId = "user-tech-8821",
        providerId = "prov-saigon-01",
        providerName = "Trung tâm Điện lạnh & Gia dụng Sài Gòn",
        fullName = "Nguyễn Văn Hùng",
        phone = "0908 821 904",
        specialties = listOf("Máy lạnh Inverter", "Tủ lạnh Side-by-Side", "Máy giặt cửa trước", "Máy lọc nước RO", "Điện gia dụng"),
        experienceYears = 5,
        ratingAvg = 4.9,
        activeAllocations = 2,
        status = "ACTIVE"
    )
}
