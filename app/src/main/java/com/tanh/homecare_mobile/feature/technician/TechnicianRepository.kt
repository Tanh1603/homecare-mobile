package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.format.updateDynamicServiceCategories
import com.tanh.homecare_mobile.core.network.EtagStore
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingHistoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.WorkEvidenceDto
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class TechnicianRepository(
    private val apiService: TechnicianApiService
) {

    suspend fun getAssignedJobs(): Result<List<BookingDto>> = listJobs().map { jobs ->
        jobs.filter { it.status in setOf("ASSIGNED", "IN_PROGRESS", "WAITING_FOR_PARTS", "REVISION_REQUESTED") }
    }

    internal suspend fun listJobs(): Result<List<BookingDto>> = runCatching {
        val response = apiService.listAssignedBookings(status = null, page = 1, size = 50)
        check(response.isSuccessful) { "Lỗi tải danh sách công việc: ${response.code()}" }
        response.body()?.data?.items.orEmpty()
    }

    suspend fun getJobDetail(bookingId: String): Result<BookingDto> {
        return try {
            val response = apiService.getBooking(bookingId)
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                val etag = response.headers()["ETag"]?.takeIf { it.isNotBlank() }
                    ?: remote.version?.let(EtagStore::formatEtag)
                etag?.let { EtagStore.save("/api/v1/bookings/$bookingId", it) }
                Result.success(remote)
            } else {
                Result.failure(Exception("Không tìm thấy thông tin đơn hàng #${bookingId.take(8)}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getBookingIssueMediaUrl(bookingId: String, mediaId: String): Result<String> = runCatching {
        val response = apiService.getBookingIssueMediaUrl(bookingId, mediaId)
        val url = response.body()?.data?.url
        check(response.isSuccessful && !url.isNullOrBlank()) {
            "Không thể mở ảnh sự cố (${response.code()})."
        }
        url!!
    }

    suspend fun updateWorkProgress(
        bookingId: String,
        kind: String,
        note: String?,
        extraCost: Long = 0L,
        evidenceIds: List<String> = emptyList(),
        partSource: String? = null,
        partOrderLineId: String? = null
    ): Result<BookingDto> {
        val idempotencyKey = "tech-work-${bookingId}-${kind.lowercase()}-${System.currentTimeMillis()}"
        val bookingKey = "/api/v1/bookings/$bookingId"
        return try {
            val ifMatch = EtagStore.get(bookingKey) ?: run {
                getJobDetail(bookingId).getOrThrow()
                EtagStore.get(bookingKey)
                    ?: return Result.failure(Exception("Không lấy được phiên bản lịch hẹn. Vui lòng tải lại đơn."))
            }
            val response = apiService.createWorkUpdate(
                bookingId = bookingId,
                idempotencyKey = idempotencyKey,
                request = TechWorkUpdateRequest(
                    kind = kind,
                    note = note,
                    extraCost = extraCost.takeIf { it > 0L },
                    evidenceIds = evidenceIds,
                    partSource = partSource,
                    partOrderLineId = partOrderLineId
                ),
                ifMatch = ifMatch
            )
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                val updatedEtag = response.headers()["ETag"]?.takeIf { it.isNotBlank() }
                    ?: remote.version?.let(EtagStore::formatEtag)
                if (updatedEtag != null) EtagStore.save(bookingKey, updatedEtag)
                else EtagStore.clear(bookingKey)
                Result.success(remote)
            } else {
                Result.failure(Exception("Cập nhật tiến độ thất bại (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun acceptJobOffer(bookingId: String, generation: Long? = null): Result<BookingDto> {
        val bookingKey = "/api/v1/bookings/$bookingId"
        return runCatching {
            val ifMatch = EtagStore.get(bookingKey) ?: run {
                getJobDetail(bookingId).getOrThrow()
                EtagStore.get(bookingKey) ?: error("Không lấy được phiên bản công việc.")
            }
            val response = apiService.acceptJobOffer(
                bookingId = bookingId,
                ifMatch = ifMatch,
                request = TechOfferDecisionRequest(generation = generation)
            )
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                val updatedEtag = response.headers()["ETag"]?.takeIf { it.isNotBlank() }
                    ?: remote.version?.let(EtagStore::formatEtag)
                if (updatedEtag != null) EtagStore.save(bookingKey, updatedEtag)
                remote
            } else {
                error("Không thể nhận việc (${response.code()}). Lệnh điều phối có thể đã thay đổi.")
            }
        }.onFailure { EtagStore.clear(bookingKey) }
    }

    suspend fun declineJobOffer(
        bookingId: String,
        generation: Long? = null,
        reason: String? = null
    ): Result<BookingDto> {
        val bookingKey = "/api/v1/bookings/$bookingId"
        return runCatching {
            val ifMatch = EtagStore.get(bookingKey) ?: run {
                getJobDetail(bookingId).getOrThrow()
                EtagStore.get(bookingKey) ?: error("Không lấy được phiên bản công việc.")
            }
            val response = apiService.declineJobOffer(
                bookingId = bookingId,
                ifMatch = ifMatch,
                request = TechOfferDecisionRequest(generation = generation, reason = reason)
            )
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                val updatedEtag = response.headers()["ETag"]?.takeIf { it.isNotBlank() }
                    ?: remote.version?.let(EtagStore::formatEtag)
                if (updatedEtag != null) EtagStore.save(bookingKey, updatedEtag)
                remote
            } else {
                error("Không thể từ chối việc (${response.code()}). Lệnh điều phối có thể đã thay đổi.")
            }
        }.onFailure { EtagStore.clear(bookingKey) }
    }

    suspend fun submitCompletionForAcceptance(
        bookingId: String,
        workSummary: String,
        evidenceIds: List<String>
    ): Result<BookingDto> {
        return try {
            val response = apiService.submitCompletion(
                bookingId = bookingId,
                ifMatch = EtagStore.get("/api/v1/bookings/$bookingId"),
                request = TechSubmitCompletionRequest(
                    workSummary = workSummary.trim(),
                    evidenceIds = evidenceIds
                )
            )
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                EtagStore.save(
                    "/api/v1/bookings/$bookingId",
                    response.headers()["ETag"] ?: EtagStore.formatEtag(remote.version ?: 0L)
                )
                Result.success(remote)
            } else {
                Result.failure(Exception("Gửi nghiệm thu thất bại (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markWaitingForParts(
        bookingId: String,
        reason: String
    ): Result<BookingDto> {
        val bookingKey = "/api/v1/bookings/$bookingId"
        return try {
            val ifMatch = EtagStore.get(bookingKey) ?: run {
                getJobDetail(bookingId).getOrThrow()
                EtagStore.get(bookingKey)
                    ?: return Result.failure(Exception("Không lấy được phiên bản lịch hẹn. Vui lòng tải lại đơn."))
            }
            val response = apiService.markWaitingForParts(
                bookingId = bookingId,
                ifMatch = ifMatch,
                request = TechWaitingForPartsRequest(reason = reason.trim())
            )
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                EtagStore.save(
                    bookingKey,
                    response.headers()["ETag"] ?: EtagStore.formatEtag(remote.version ?: 0L)
                )
                Result.success(remote)
            } else {
                Result.failure(Exception("Chuyển chờ linh kiện thất bại (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resumeFromWaitingForParts(
        bookingId: String,
        note: String? = null
    ): Result<BookingDto> {
        val bookingKey = "/api/v1/bookings/$bookingId"
        return try {
            val ifMatch = EtagStore.get(bookingKey) ?: run {
                getJobDetail(bookingId).getOrThrow()
                EtagStore.get(bookingKey)
                    ?: return Result.failure(Exception("Không lấy được phiên bản lịch hẹn. Vui lòng tải lại đơn."))
            }
            val response = apiService.resumeFromWaitingForParts(
                bookingId = bookingId,
                ifMatch = ifMatch,
                request = TechResumeFromPartsRequest(note = note?.trim()?.takeIf { it.isNotBlank() })
            )
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                EtagStore.save(
                    bookingKey,
                    response.headers()["ETag"] ?: EtagStore.formatEtag(remote.version ?: 0L)
                )
                Result.success(remote)
            } else {
                Result.failure(Exception("Tiếp tục sửa chữa thất bại (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reportCustomerNoShow(
        bookingId: String,
        evidenceId: String,
        callLogNote: String
    ): Result<BookingDto> {
        return try {
            val response = apiService.reportCustomerNoShow(
                bookingId = bookingId,
                ifMatch = EtagStore.get("/api/v1/bookings/$bookingId"),
                request = TechCustomerNoShowRequest(
                    evidenceId = evidenceId,
                    callLogNote = callLogNote.trim()
                )
            )
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                EtagStore.save(
                    "/api/v1/bookings/$bookingId",
                    response.headers()["ETag"] ?: EtagStore.formatEtag(remote.version ?: 0L)
                )
                Result.success(remote)
            } else {
                Result.failure(Exception("Báo khách vắng mặt thất bại (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadWorkEvidence(
        bookingId: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray
    ): Result<WorkEvidenceDto> {
        return try {
            val mediaType = contentType.toMediaTypeOrNull() ?: "image/jpeg".toMediaTypeOrNull()
            val body = bytes.toRequestBody(mediaType)
            val part = MultipartBody.Part.createFormData("file", fileName, body)
            val response = apiService.uploadWorkEvidence(bookingId, part)
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                Result.success(remote)
            } else {
                Result.failure(Exception("Tải ảnh minh chứng thất bại (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMyProfile(): Result<TechnicianProfileDto> {
        return try {
            val response = apiService.getMyProfile()
            val remote = response.body()?.data
            if (response.isSuccessful && remote != null) {
                Result.success(remote)
            } else {
                Result.failure(Exception("Không thể tải hồ sơ kỹ thuật viên (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getJobTimeline(bookingId: String): Result<List<BookingHistoryDto>> {
        return getJobDetail(bookingId).map { it.history }
    }

    suspend fun getMyCalendar(from: String, to: String): Result<TechnicianCalendarDto> {
        return try {
            val response = apiService.getMyCalendar(from = from, to = to)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception("Lỗi tải lịch làm việc (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMyScheduleRequests(status: String? = null): Result<List<ScheduleChangeRequestDto>> {
        return try {
            val response = apiService.listMyScheduleRequests(status)
            if (response.isSuccessful) {
                Result.success(response.body()?.data ?: emptyList())
            } else {
                Result.failure(Exception("Không thể tải danh sách yêu cầu (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitScheduleRequest(request: CreateScheduleChangeRequestDto): Result<ScheduleChangeRequestDto> {
        return try {
            val response = apiService.submitMyScheduleRequest(request)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                Result.success(data)
            } else {
                val msg = when (response.code()) {
                    409 -> "Bạn đã có yêu cầu đang chờ duyệt trùng khoảng ngày này."
                    400 -> "Thông tin yêu cầu chưa hợp lệ (kiểm tra ngày và khung giờ)."
                    else -> "Không thể gửi yêu cầu (${response.code()})"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelScheduleRequest(requestId: String): Result<ScheduleChangeRequestDto> {
        return try {
            val response = apiService.cancelMyScheduleRequest(requestId)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception("Không thể hủy yêu cầu (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMyOnlineStatus(online: Boolean): Result<TechnicianProfileDto> {
        return try {
            val response = apiService.updateMyOnlineStatus(UpdateOnlineStatusRequest(online = online))
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception("Không thể cập nhật trạng thái trực tuyến (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listServiceCategories(): Result<List<ServiceCategoryDto>> {
        return try {
            val response = apiService.listServiceCategories()
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                updateDynamicServiceCategories(data)
                Result.success(data)
            } else {
                Result.failure(Exception("Không tải được danh mục dịch vụ"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTechnicianProfile(technicianId: String = "me"): Result<TechnicianProfileDto> {
        return try {
            if (technicianId == "me" || technicianId == "tech-me") {
                val meResponse = apiService.getMyProfile()
                val meData = meResponse.body()?.data
                if (meResponse.isSuccessful && meData != null) {
                    return Result.success(meData)
                }
                val listResponse = apiService.listTechnicians(size = 100)
                if (listResponse.isSuccessful) {
                    val items = listResponse.body()?.data?.items.orEmpty()
                    val currentUserId = runCatching { HomeCareSupabaseClient.auth.currentUserOrNull()?.id }.getOrNull()
                    val matched = items.firstOrNull { !currentUserId.isNullOrBlank() && it.profileId == currentUserId }
                    if (matched != null) {
                        return Result.success(matched)
                    }
                }
                Result.success(createEmptyTechProfile(technicianId))
            } else {
                val response = apiService.getTechnicianProfile(technicianId)
                if (response.isSuccessful && response.body()?.data != null) {
                    Result.success(response.body()!!.data!!)
                } else {
                    Result.success(createEmptyTechProfile(technicianId))
                }
            }
        } catch (_: Exception) {
            Result.success(createEmptyTechProfile(technicianId))
        }
    }

    private fun createEmptyTechProfile(technicianId: String): TechnicianProfileDto {
        val user = runCatching { HomeCareSupabaseClient.auth.currentUserOrNull() }.getOrNull()
        val fullName = user?.userMetadata?.get("full_name")?.toString()?.removeSurrounding("\"")
            ?.takeIf { it.isNotBlank() && it != "null" }
            ?: user?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Kỹ thuật viên HomeCare"
        val resolvedId = user?.id ?: technicianId
        return TechnicianProfileDto(
            id = resolvedId,
            profileId = resolvedId,
            providerId = "",
            providerName = "Đối tác kỹ thuật HomeCare",
            fullName = fullName,
            phone = user?.phone ?: "",
            specialties = emptyList(),
            experienceYears = 0,
            ratingAvg = 5.0,
            activeAllocations = 0,
            status = "ACTIVE"
        )
    }

    suspend fun getMyCredentials(): Result<List<TechCredentialDto>> = runCatching {
        val res = apiService.getMyCredentials()
        val data = res.body()?.data
        if (res.isSuccessful && data != null) {
            data
        } else {
            throw Exception("Không thể tải danh sách chứng chỉ (${res.code()})")
        }
    }

    suspend fun getMyEligibility(): Result<List<TechCategoryEligibilityDto>> = runCatching {
        val res = apiService.getMyEligibility()
        val data = res.body()?.data
        if (res.isSuccessful && data != null) {
            data
        } else {
            throw Exception("Không thể tải trạng thái chứng chỉ chuyên môn (${res.code()})")
        }
    }

    suspend fun submitMyCredential(
        credentialTypeId: String,
        request: UpsertTechCredentialRequest
    ): Result<TechCredentialDto> = runCatching {
        val res = apiService.submitMyCredential(credentialTypeId, request)
        val data = res.body()?.data
        if (res.isSuccessful && data != null) {
            data
        } else {
            val detail = res.errorBody()?.string()?.takeIf { it.isNotBlank() }
            throw Exception(detail ?: "Không thể gửi chứng chỉ (${res.code()})")
        }
    }

    suspend fun deleteMyCredential(credentialId: String): Result<Unit> = runCatching {
        val res = apiService.deleteMyCredential(credentialId)
        if (!res.isSuccessful) {
            throw Exception("Không thể xóa bản nháp chứng chỉ (${res.code()})")
        }
    }

    suspend fun getMyCredentialEvidenceReadUrl(
        mediaId: String? = null,
        objectKey: String? = null
    ): Result<String> = runCatching {
        val res = apiService.getMyCredentialEvidenceReadUrl(mediaId = mediaId, objectKey = objectKey)
        val signedUrl = res.body()?.data?.signedUrl?.trim().orEmpty()
        if (res.isSuccessful && signedUrl.isNotBlank()) {
            signedUrl
        } else {
            throw Exception("Không thể lấy liên kết tài liệu (${res.code()})")
        }
    }

    suspend fun createPartsRequest(
        bookingId: String,
        request: CreatePartsRequestInput
    ): Result<PartsRequestDto> = runCatching {
        val res = apiService.createPartsRequest(
            bookingId = bookingId,
            idempotencyKey = "parts-req-$bookingId-${System.currentTimeMillis()}",
            request = request
        )
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Tạo yêu cầu linh kiện thất bại (${res.code()})")
    }

    suspend fun listPartsRequests(bookingId: String): Result<List<PartsRequestDto>> = runCatching {
        val res = apiService.listPartsRequests(bookingId)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else emptyList()
    }

    suspend fun refuseCustomerPart(
        bookingId: String,
        requestId: String,
        version: Long,
        reason: String,
        evidenceRef: String? = null
    ): Result<PartsRequestDto> = runCatching {
        val res = apiService.refuseCustomerPart(
            bookingId = bookingId,
            requestId = requestId,
            ifMatch = EtagStore.formatEtag(version),
            request = RefuseCustomerPartRequest(
                refusalReason = reason.trim(),
                evidenceRef = evidenceRef?.trim()?.takeIf { it.isNotBlank() }
            )
        )
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Ghi nhận từ chối linh kiện thất bại (${res.code()})")
    }

    suspend fun recordPartsUsage(
        bookingId: String,
        request: RecordPartsUsageRequest
    ): Result<PartsUsageDto> = runCatching {
        val res = apiService.recordPartsUsage(
            bookingId = bookingId,
            idempotencyKey = "parts-use-$bookingId-${System.currentTimeMillis()}",
            request = request
        )
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Ghi nhận sử dụng linh kiện thất bại (${res.code()})")
    }

    suspend fun listPartsUsage(bookingId: String): Result<List<PartsUsageDto>> = runCatching {
        val res = apiService.listPartsUsage(bookingId)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else emptyList()
    }
}
