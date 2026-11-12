package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingHistoryDto

class TechnicianRepository(
    private val apiService: TechnicianApiService
) {

    suspend fun getAssignedJobs(): Result<List<BookingDto>> {
        return try {
            val response = apiService.listAssignedBookings(status = null, page = 1, size = 50)
            if (response.isSuccessful) {
                val remoteItems = response.body()?.data?.items.orEmpty()
                    .filter { it.status == "ASSIGNED" || it.status == "IN_PROGRESS" }
                Result.success(remoteItems)
            } else {
                Result.failure(Exception("Lỗi tải danh sách công việc: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCompletedJobs(): Result<List<BookingDto>> {
        return try {
            val response = apiService.listAssignedBookings(status = "COMPLETED", page = 1, size = 50)
            if (response.isSuccessful) {
                val remoteItems = response.body()?.data?.items.orEmpty()
                    .filter { it.status == "COMPLETED" }
                Result.success(remoteItems)
            } else {
                Result.failure(Exception("Lỗi tải lịch sử công việc: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getJobDetail(bookingId: String): Result<BookingDto> {
        return try {
            val response = apiService.getBooking(bookingId)
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                Result.success(remote)
            } else {
                Result.failure(Exception("Không tìm thấy thông tin đơn hàng #${bookingId.take(8)}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun acceptDispatchedJob(job: BookingDto): BookingDto {
        return job.copy(status = "ASSIGNED")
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
                Result.success(remote)
            } else {
                Result.failure(Exception("Cập nhật tiến độ thất bại (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getJobTimeline(bookingId: String): Result<List<BookingHistoryDto>> {
        return try {
            val response = apiService.getBookingHistory(bookingId)
            val remote = response.body()?.data
            if (response.isSuccessful && !remote.isNullOrEmpty()) {
                Result.success(remote)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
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
                Result.success(createEmptyTechProfile(technicianId))
            }
        } catch (_: Exception) {
            Result.success(createEmptyTechProfile(technicianId))
        }
    }

    private fun createEmptyTechProfile(technicianId: String) = TechnicianProfileDto(
        id = technicianId,
        profileId = technicianId,
        providerId = "",
        providerName = "Đối tác kỹ thuật HomeCare",
        fullName = "Kỹ thuật viên HomeCare",
        phone = "",
        specialties = emptyList(),
        experienceYears = 0,
        ratingAvg = 5.0,
        activeAllocations = 0,
        status = "ACTIVE"
    )
}
