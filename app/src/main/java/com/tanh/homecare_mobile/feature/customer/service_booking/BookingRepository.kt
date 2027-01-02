package com.tanh.homecare_mobile.feature.customer.service_booking

import com.tanh.homecare_mobile.core.format.updateDynamicServiceCategories
import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.EtagStore
import com.tanh.homecare_mobile.core.network.PageResponse
import com.tanh.homecare_mobile.feature.technician.TechnicianProfileDto
import retrofit2.Response

interface BookingRepository {
    suspend fun listServiceCategories(): Result<List<ServiceCategoryDto>> = Result.success(emptyList())
    suspend fun listCategoryFields(categoryCode: String): Result<List<ServiceCategoryFieldDto>> = Result.success(emptyList())
    suspend fun listServices(category: String? = null): Result<List<ServiceOfferingDto>>
    suspend fun searchServices(filter: CatalogSearchFilter): Result<CatalogPageResult> =
        listServices(filter.category).map { list ->
            CatalogPageResult(items = list, totalElements = list.size.toLong(), hasMore = false)
        }
    suspend fun listServicesForProvider(providerId: String): Result<List<ServiceOfferingDto>> =
        listServices(null).map { list -> list.filter { it.providerId == providerId } }
    suspend fun getService(serviceId: String): Result<ServiceOfferingDto> =
        Result.failure(NotImplementedError())
    suspend fun listProviders(page: Int = 1, size: Int = 20): Result<List<ProviderDto>> =
        Result.success(emptyList())
    suspend fun getProvider(providerId: String): Result<ProviderDto>
    suspend fun listTechnicians(providerId: String? = null): Result<List<TechnicianProfileDto>> =
        Result.success(emptyList())
    suspend fun previewAvailability(request: AvailabilityPreviewRequest): Result<AvailabilityPreviewDto> =
        Result.failure(NotImplementedError())
    suspend fun createBooking(request: CreateBookingRequest): Result<BookingDto>
    suspend fun createBooking(request: CreateBookingRequest, idempotencyKey: String?): Result<BookingDto> =
        createBooking(request)
    suspend fun listBookings(status: String? = null): Result<List<BookingDto>>
    suspend fun getBooking(bookingId: String): Result<BookingDto>
    suspend fun cancelBooking(
        bookingId: String,
        reason: String? = "Khách hàng chủ động hủy lịch"
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun approveExtraCost(
        bookingId: String,
        updateId: String,
        approved: Boolean,
        note: String? = null
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun createServiceRequest(
        request: CreateServiceRequestInput,
        idempotencyKey: String
    ): Result<ServiceRequestDto> = Result.failure(NotImplementedError())
    suspend fun listActivityServiceRequests(): Result<List<ServiceRequestDto>> = listServiceRequests()

    suspend fun listServiceRequests(page: Int = 1, size: Int = 20): Result<List<ServiceRequestDto>> =
        Result.success(emptyList())
    suspend fun getServiceRequest(requestId: String): Result<ServiceRequestDto> =
        Result.failure(NotImplementedError())
    suspend fun listQuotations(requestId: String): Result<List<QuotationDto>> =
        Result.success(emptyList())
    suspend fun acceptQuotation(
        requestId: String,
        quoteId: String,
        request: AcceptQuotationRequest,
        idempotencyKey: String
    ): Result<QuotationDto> = Result.failure(NotImplementedError())
    suspend fun rejectQuotation(
        requestId: String,
        quoteId: String,
        reason: String
    ): Result<QuotationDto> = Result.failure(NotImplementedError())
    suspend fun selectFallbackProvider(
        requestId: String,
        request: SelectFallbackProviderRequest
    ): Result<ServiceRequestDto> = Result.failure(NotImplementedError())
    suspend fun cancelServiceRequest(
        requestId: String,
        reason: String? = null
    ): Result<ServiceRequestDto> = Result.failure(NotImplementedError())
    suspend fun requestReschedule(
        bookingId: String,
        request: RescheduleBookingRequest
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun freeReschedule(
        bookingId: String,
        request: FreeRescheduleRequest
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun confirmReschedule(
        bookingId: String,
        approved: Boolean,
        reason: String? = null
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun reportTechnicianNoShow(
        bookingId: String,
        resolutionAction: String = "REOPEN_FALLBACK",
        reason: String? = null
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun listRevisedQuotations(bookingId: String): Result<List<QuotationDto>> =
        Result.success(emptyList())
    suspend fun acceptRevisedQuotation(
        bookingId: String,
        quoteId: String,
        version: Int
    ): Result<QuotationDto> = Result.failure(NotImplementedError())
    suspend fun rejectRevisedQuotation(
        bookingId: String,
        quoteId: String,
        reason: String
    ): Result<QuotationDto> = Result.failure(NotImplementedError())
    suspend fun linkDeviceToBooking(
        bookingId: String,
        deviceId: String
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun acceptBooking(
        bookingId: String,
        note: String? = null
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun requestRevision(
        bookingId: String,
        reason: String
    ): Result<BookingDto> = Result.failure(NotImplementedError())
    suspend fun openDispute(
        bookingId: String,
        category: String,
        description: String
    ): Result<DisputeDto> = Result.failure(NotImplementedError())
    suspend fun getBookingPayments(bookingId: String): Result<BookingPaymentSummaryDto> =
        Result.failure(UnsupportedOperationException())

    suspend fun getBookingWarrantySnapshots(
        bookingId: String
    ): Result<BookingWarrantySnapshotsDto> = Result.success(BookingWarrantySnapshotsDto())
    suspend fun listPartsUsage(bookingId: String): Result<List<BookingPartsUsageDto>> =
        Result.failure(NotImplementedError())
    suspend fun listWarrantyClaims(bookingId: String): Result<List<WarrantyClaimDto>> =
        Result.failure(NotImplementedError())
    suspend fun submitWarrantyClaim(
        request: SubmitWarrantyClaimRequest
    ): Result<WarrantyClaimDto> = Result.failure(NotImplementedError())
    suspend fun getServiceAvailability(
        serviceId: String,
        date: String? = null,
        startsAt: String? = null,
        endsAt: String? = null,
        provinceCode: String? = null,
        wardCode: String? = null
    ): Result<ServiceAvailabilityDto> = Result.failure(UnsupportedOperationException())
}

class DefaultBookingRepository(
    private val apiService: BookingApiService
) : BookingRepository {

    override suspend fun listServiceCategories(): Result<List<ServiceCategoryDto>> {
        return try {
            val res = apiService.listServiceCategories()
            val body = res.body()?.data
            if (res.isSuccessful && body != null) {
                updateDynamicServiceCategories(body)
                Result.success(body)
            } else {
                Result.failure(Exception("Không thể tải danh mục dịch vụ"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listCategoryFields(categoryCode: String): Result<List<ServiceCategoryFieldDto>> {
        return try {
            val res = apiService.listCategoryFields(categoryCode)
            val body = res.body()?.data
            if (res.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(Exception("Không thể tải thuộc tính danh mục"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun searchServices(filter: CatalogSearchFilter): Result<CatalogPageResult> {
        return try {
            val queryAttrs = filter.attributeFilters
                .filterValues { it.isNotBlank() }
                .mapKeys { (code, _) -> "attr.$code" }
            val res = apiService.listServices(
                category = filter.category,
                q = filter.q?.trim()?.takeIf { it.isNotEmpty() },
                priceType = filter.priceType,
                minPrice = filter.minPrice,
                maxPrice = filter.maxPrice,
                provinceCode = filter.provinceCode,
                wardCode = filter.wardCode,
                minRating = filter.minRating,
                sort = filter.sort,
                attrFilters = queryAttrs,
                page = filter.page,
                size = filter.size
            )
            val pageData = res.body()?.data
            if (res.isSuccessful && pageData != null) {
                val paged = pageData.toPagedResult()
                Result.success(
                    CatalogPageResult(
                        items = paged.items,
                        totalElements = paged.totalItems,
                        hasMore = paged.hasNextPage
                    )
                )
            } else {
                Result.failure(Exception("Không thể tìm kiếm dịch vụ"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listServices(category: String?): Result<List<ServiceOfferingDto>> {
        return try {
            val res = apiService.listServices(category = category)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!.items)
            } else {
                Result.failure(Exception("Failed to list services"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listServicesForProvider(providerId: String): Result<List<ServiceOfferingDto>> {
        return try {
            val res = apiService.listServices(providerId = providerId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!.items)
            } else {
                Result.failure(Exception("Failed to list provider services"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getService(serviceId: String): Result<ServiceOfferingDto> {
        return try {
            val res = apiService.getService(serviceId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception("Service not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listProviders(page: Int, size: Int): Result<List<ProviderDto>> {
        return try {
            val res = apiService.listProviders(page = page, size = size)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!.items)
            } else {
                Result.failure(Exception("Failed to list providers"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProvider(providerId: String): Result<ProviderDto> {
        return try {
            val res = apiService.getProvider(providerId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception("Provider not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listTechnicians(providerId: String?): Result<List<TechnicianProfileDto>> {
        return try {
            val res = apiService.listTechnicians(providerId = providerId)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!.items)
            } else {
                Result.failure(Exception("Failed to list technicians"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun previewAvailability(request: AvailabilityPreviewRequest): Result<AvailabilityPreviewDto> =
        runCatching {
            val res = apiService.previewAvailability(request)
            if (res.isSuccessful && res.body()?.data != null) {
                res.body()!!.data!!
            } else if (res.code() == 503) {
                throw Exception("Dịch vụ kiểm tra lịch trống tạm thời gián đoạn. Vui lòng thử lại.")
            } else {
                throw Exception(res.errorBody()?.string() ?: "Không thể kiểm tra lịch trống (${res.code()})")
            }
        }

    override suspend fun getServiceAvailability(
        serviceId: String,
        date: String?,
        startsAt: String?,
        endsAt: String?,
        provinceCode: String?,
        wardCode: String?
    ): Result<ServiceAvailabilityDto> = runCatching {
        val res = apiService.getServiceAvailability(
            serviceId = serviceId,
            date = date,
            startsAt = startsAt,
            endsAt = endsAt,
            provinceCode = provinceCode,
            wardCode = wardCode
        )
        val data = res.body()?.data
        if (res.isSuccessful && data != null) {
            data
        } else {
            throw Exception(res.errorBody()?.string() ?: "Không thể kiểm tra lịch trống (${res.code()})")
        }
    }

    override suspend fun createBooking(request: CreateBookingRequest): Result<BookingDto> =
        createBooking(request, null)

    override suspend fun createBooking(request: CreateBookingRequest, idempotencyKey: String?): Result<BookingDto> {
        return try {
            val res = apiService.createBooking(request, idempotencyKey)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception(res.errorBody()?.string() ?: "Failed to create booking"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listBookings(status: String?): Result<List<BookingDto>> = runCatching {
        loadActivityPages("Không thể tải lịch dịch vụ") { page ->
            apiService.listBookings(status = status, page = page)
        }.also { bookings ->
            bookings.forEach { dto ->
                val path = "/api/v1/bookings/${dto.id}"
                dto.version?.takeIf { EtagStore.get(path).isNullOrBlank() }?.let {
                    EtagStore.save(path, EtagStore.formatEtag(it))
                }
            }
        }
    }

    override suspend fun listActivityServiceRequests(): Result<List<ServiceRequestDto>> = runCatching {
        loadActivityPages("Không thể tải yêu cầu dịch vụ") { page -> apiService.listServiceRequests(page) }
    }

    private suspend fun <T> loadActivityPages(
        errorMessage: String,
        fetchPage: suspend (Int) -> Response<ApiEnvelope<PageResponse<T>>>
    ): List<T> {
        val items = mutableListOf<T>()
        var page = 1
        do {
            val response = fetchPage(page)
            val data = response.body()?.data?.toPagedResult()
            if (!response.isSuccessful || data == null) throw IllegalStateException(errorMessage)
            items += data.items
            page++
        } while (data.hasNextPage && page <= data.totalPages)
        return items
    }

    override suspend fun getBooking(bookingId: String): Result<BookingDto> {
        return try {
            val res = apiService.getBooking(bookingId)
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                if (res.headers()["ETag"].isNullOrBlank() && dto.version != null) {
                    EtagStore.save("/api/v1/bookings/$bookingId", EtagStore.formatEtag(dto.version))
                }
                Result.success(dto)
            } else {
                Result.failure(Exception("Booking not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun cancelBooking(bookingId: String, reason: String?): Result<BookingDto> {
        return try {
            val res = apiService.cancelBooking(
                bookingId = bookingId,
                ifMatch = EtagStore.get("/api/v1/bookings/$bookingId"),
                request = CancelBookingRequest(reason = reason)
            )
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                EtagStore.save("/api/v1/bookings/$bookingId", res.headers()["ETag"] ?: EtagStore.formatEtag(dto.version ?: 0L))
                Result.success(dto)
            } else {
                Result.failure(Exception("Hủy lịch đặt thất bại (${res.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun approveExtraCost(
        bookingId: String,
        updateId: String,
        approved: Boolean,
        note: String?
    ): Result<BookingDto> {
        return try {
            val res = apiService.approveExtraCost(
                bookingId = bookingId,
                updateId = updateId,
                ifMatch = EtagStore.get("/api/v1/bookings/$bookingId"),
                request = ApproveExtraCostRequest(approved = approved, note = note)
            )
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                EtagStore.save(
                    "/api/v1/bookings/$bookingId",
                    res.headers()["ETag"] ?: EtagStore.formatEtag(dto.version ?: 0L)
                )
                Result.success(dto)
            } else {
                Result.failure(Exception("Phê duyệt chi phí phát sinh thất bại (${res.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun linkDeviceToBooking(bookingId: String, deviceId: String): Result<BookingDto> {
        return try {
            val res = apiService.linkDevice(bookingId, LinkDeviceRequest(deviceId))
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception(res.errorBody()?.string() ?: "Không thể gắn thiết bị vào lịch đặt (${res.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createServiceRequest(
        request: CreateServiceRequestInput,
        idempotencyKey: String
    ): Result<ServiceRequestDto> = runCatching {
        val res = apiService.createServiceRequest(idempotencyKey, request)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Tạo yêu cầu dịch vụ thất bại (${res.code()})")
    }

    override suspend fun listServiceRequests(page: Int, size: Int): Result<List<ServiceRequestDto>> = runCatching {
        val res = apiService.listServiceRequests(page, size)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!.items
        else throw Exception("Không thể tải danh sách yêu cầu dịch vụ (${res.code()})")
    }

    override suspend fun getServiceRequest(requestId: String): Result<ServiceRequestDto> = runCatching {
        val res = apiService.getServiceRequest(requestId)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception("Không tìm thấy yêu cầu dịch vụ (${res.code()})")
    }

    override suspend fun listQuotations(requestId: String): Result<List<QuotationDto>> = runCatching {
        val res = apiService.listQuotations(requestId)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception("Không thể tải danh sách báo giá (${res.code()})")
    }

    override suspend fun acceptQuotation(
        requestId: String,
        quoteId: String,
        request: AcceptQuotationRequest,
        idempotencyKey: String
    ): Result<QuotationDto> = runCatching {
        val res = apiService.acceptQuotation(requestId, quoteId, idempotencyKey, request)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Chấp nhận báo giá thất bại (${res.code()})")
    }

    override suspend fun rejectQuotation(
        requestId: String,
        quoteId: String,
        reason: String
    ): Result<QuotationDto> = runCatching {
        val cleanReason = reason.trim().ifBlank { throw IllegalArgumentException("Lý do từ chối là bắt buộc") }
        val res = apiService.rejectQuotation(requestId, quoteId, RejectQuotationRequest(cleanReason))
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Từ chối báo giá thất bại (${res.code()})")
    }

    override suspend fun selectFallbackProvider(
        requestId: String,
        request: SelectFallbackProviderRequest
    ): Result<ServiceRequestDto> = runCatching {
        val res = apiService.selectFallbackProvider(requestId, request)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Chọn nhà cung cấp thay thế thất bại (${res.code()})")
    }

    override suspend fun cancelServiceRequest(
        requestId: String,
        reason: String?
    ): Result<ServiceRequestDto> = runCatching {
        val res = apiService.cancelServiceRequest(requestId, CancelServiceRequestRequest(reason))
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Hủy yêu cầu dịch vụ thất bại (${res.code()})")
    }

    override suspend fun requestReschedule(
        bookingId: String,
        request: RescheduleBookingRequest
    ): Result<BookingDto> = runCatching {
        val res = apiService.requestReschedule(bookingId, EtagStore.get("/api/v1/bookings/$bookingId"), request)
        val dto = res.body()?.data
        if (res.isSuccessful && dto != null) {
            EtagStore.save("/api/v1/bookings/$bookingId", res.headers()["ETag"] ?: EtagStore.formatEtag(dto.version ?: 0L))
            dto
        } else throw Exception(res.errorBody()?.string() ?: "Đề xuất đổi lịch thất bại (${res.code()})")
    }

    override suspend fun freeReschedule(
        bookingId: String,
        request: FreeRescheduleRequest
    ): Result<BookingDto> = runCatching {
        val res = apiService.freeReschedule(bookingId, EtagStore.get("/api/v1/bookings/$bookingId"), request)
        val dto = res.body()?.data
        if (res.isSuccessful && dto != null) {
            EtagStore.save("/api/v1/bookings/$bookingId", res.headers()["ETag"] ?: EtagStore.formatEtag(dto.version ?: 0L))
            dto
        } else throw Exception(res.errorBody()?.string() ?: "Đổi lịch miễn phí thất bại (${res.code()})")
    }

    override suspend fun confirmReschedule(
        bookingId: String,
        approved: Boolean,
        reason: String?
    ): Result<BookingDto> = runCatching {
        val res = apiService.confirmReschedule(
            bookingId,
            EtagStore.get("/api/v1/bookings/$bookingId"),
            ConfirmRescheduleRequest(approved = approved, reason = reason)
        )
        val dto = res.body()?.data
        if (res.isSuccessful && dto != null) {
            EtagStore.save("/api/v1/bookings/$bookingId", res.headers()["ETag"] ?: EtagStore.formatEtag(dto.version ?: 0L))
            dto
        } else throw Exception(res.errorBody()?.string() ?: "Xác nhận đổi lịch thất bại (${res.code()})")
    }

    override suspend fun reportTechnicianNoShow(
        bookingId: String,
        resolutionAction: String,
        reason: String?
    ): Result<BookingDto> = runCatching {
        val res = apiService.reportTechnicianNoShow(
            bookingId = bookingId,
            ifMatch = EtagStore.get("/api/v1/bookings/$bookingId"),
            request = ReportNoShowRequest(resolutionAction = resolutionAction, reason = reason)
        )
        val dto = res.body()?.data
        if (res.isSuccessful && dto != null) {
            EtagStore.save("/api/v1/bookings/$bookingId", res.headers()["ETag"] ?: EtagStore.formatEtag(dto.version ?: 0L))
            dto
        } else throw Exception(res.errorBody()?.string() ?: "Báo cáo thợ không đến thất bại (${res.code()})")
    }

    override suspend fun listRevisedQuotations(bookingId: String): Result<List<QuotationDto>> = runCatching {
        val res = apiService.listRevisedQuotations(bookingId)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception("Không thể tải báo giá điều chỉnh (${res.code()})")
    }

    override suspend fun acceptRevisedQuotation(
        bookingId: String,
        quoteId: String,
        version: Int
    ): Result<QuotationDto> = runCatching {
        val res = apiService.acceptRevisedQuotation(bookingId, quoteId, AcceptQuotationRequest(version))
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Chấp nhận báo giá điều chỉnh thất bại (${res.code()})")
    }

    override suspend fun rejectRevisedQuotation(
        bookingId: String,
        quoteId: String,
        reason: String
    ): Result<QuotationDto> = runCatching {
        val cleanReason = reason.trim().ifBlank { throw IllegalArgumentException("Lý do từ chối là bắt buộc") }
        val res = apiService.rejectRevisedQuotation(bookingId, quoteId, RejectQuotationRequest(cleanReason))
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Từ chối báo giá điều chỉnh thất bại (${res.code()})")
    }

    override suspend fun acceptBooking(bookingId: String, note: String?): Result<BookingDto> = runCatching {
        val res = apiService.acceptBooking(
            bookingId = bookingId,
            ifMatch = EtagStore.get("/api/v1/bookings/$bookingId"),
            idempotencyKey = "accept-$bookingId",
            request = AcceptBookingRequest(note)
        )
        val dto = res.body()?.data
        if (res.isSuccessful && dto != null) {
            EtagStore.save("/api/v1/bookings/$bookingId", res.headers()["ETag"] ?: EtagStore.formatEtag(dto.version ?: 0L))
            dto
        } else throw Exception(res.errorBody()?.string() ?: "Nghiệm thu thất bại (${res.code()})")
    }

    override suspend fun requestRevision(bookingId: String, reason: String): Result<BookingDto> = runCatching {
        val clean = reason.trim().ifBlank { throw IllegalArgumentException("Vui lòng nhập lý do yêu cầu sửa lại") }
        val res = apiService.requestRevision(
            bookingId = bookingId,
            ifMatch = EtagStore.get("/api/v1/bookings/$bookingId"),
            idempotencyKey = "revision-$bookingId-${System.currentTimeMillis()}",
            request = RequestRevisionRequest(clean)
        )
        val dto = res.body()?.data
        if (res.isSuccessful && dto != null) {
            EtagStore.save("/api/v1/bookings/$bookingId", res.headers()["ETag"] ?: EtagStore.formatEtag(dto.version ?: 0L))
            dto
        } else throw Exception(res.errorBody()?.string() ?: "Gửi yêu cầu sửa lại thất bại (${res.code()})")
    }

    override suspend fun openDispute(
        bookingId: String,
        category: String,
        description: String
    ): Result<DisputeDto> = runCatching {
        val clean = description.trim().ifBlank { throw IllegalArgumentException("Vui lòng mô tả nội dung tranh chấp") }
        val res = apiService.openDispute(
            bookingId = bookingId,
            idempotencyKey = "dispute-$bookingId-${System.currentTimeMillis()}",
            request = OpenDisputeRequest(category = category, description = clean)
        )
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Mở tranh chấp thất bại (${res.code()})")
    }

    override suspend fun getBookingPayments(bookingId: String): Result<BookingPaymentSummaryDto> = runCatching {
        val response = apiService.getBookingPayments(bookingId)
        check(response.isSuccessful) { "Không thể tải thanh toán" }
        requireNotNull(response.body()?.data)
    }

    override suspend fun getBookingWarrantySnapshots(
        bookingId: String
    ): Result<BookingWarrantySnapshotsDto> = runCatching {
        val res = apiService.getBookingWarrantySnapshots(bookingId)
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else BookingWarrantySnapshotsDto()
    }

    override suspend fun listPartsUsage(bookingId: String): Result<List<BookingPartsUsageDto>> = runCatching {
        val response = apiService.listPartsUsage(bookingId)
        check(response.isSuccessful) { "Không thể tải linh kiện đã sử dụng" }
        requireNotNull(response.body()?.data)
    }

    override suspend fun listWarrantyClaims(bookingId: String): Result<List<WarrantyClaimDto>> = runCatching {
        val response = apiService.listWarrantyClaims(bookingId = bookingId)
        check(response.isSuccessful) { "Không thể tải trạng thái yêu cầu bảo hành" }
        requireNotNull(response.body()?.data?.items)
    }

    override suspend fun submitWarrantyClaim(
        request: SubmitWarrantyClaimRequest
    ): Result<WarrantyClaimDto> = runCatching {
        val cleanDesc = request.issueDescription.trim()
            .ifBlank { throw IllegalArgumentException("Vui lòng mô tả sự cố cần bảo hành") }
        val res = apiService.submitWarrantyClaim(
            idempotencyKey = "wclaim-${request.bookingId ?: "h"}-${System.currentTimeMillis()}",
            request = request.copy(issueDescription = cleanDesc)
        )
        if (res.isSuccessful && res.body()?.data != null) res.body()!!.data!!
        else throw Exception(res.errorBody()?.string() ?: "Gửi yêu cầu bảo hành thất bại (${res.code()})")
    }
}
