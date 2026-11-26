package com.tanh.homecare_mobile.feature.customer.service_booking

import com.tanh.homecare_mobile.core.network.EtagStore
import com.tanh.homecare_mobile.feature.technician.TechnicianProfileDto

interface BookingRepository {
    suspend fun listServices(category: String? = null): Result<List<ServiceOfferingDto>>
    suspend fun getService(serviceId: String): Result<ServiceOfferingDto> =
        Result.failure(NotImplementedError())
    suspend fun listProviders(page: Int = 1, size: Int = 20): Result<List<ProviderDto>> =
        Result.success(emptyList())
    suspend fun getProvider(providerId: String): Result<ProviderDto>
    suspend fun listTechnicians(providerId: String? = null): Result<List<TechnicianProfileDto>> =
        Result.success(emptyList())
    suspend fun createBooking(request: CreateBookingRequest): Result<BookingDto>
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
    suspend fun acceptQuotation(
        requestId: String,
        quoteId: String,
        version: Int,
        idempotencyKey: String
    ): Result<QuotationDto> = Result.failure(NotImplementedError())
    suspend fun selectFallbackProvider(
        requestId: String,
        request: SelectFallbackProviderRequest
    ): Result<ServiceRequestDto> = Result.failure(NotImplementedError())
    suspend fun linkDeviceToBooking(
        bookingId: String,
        deviceId: String
    ): Result<BookingDto> = Result.failure(NotImplementedError())
}

class DefaultBookingRepository(
    private val apiService: BookingApiService
) : BookingRepository {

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

    override suspend fun createBooking(request: CreateBookingRequest): Result<BookingDto> {
        return try {
            val res = apiService.createBooking(request)
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception(res.errorBody()?.string() ?: "Failed to create booking"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listBookings(status: String?): Result<List<BookingDto>> {
        return try {
            val res = apiService.listBookings(status = status)
            if (res.isSuccessful && res.body()?.data != null) {
                val items = res.body()!!.data!!.items
                items.forEach { dto ->
                    if (dto.version != null && EtagStore.get("/api/v1/bookings/${dto.id}").isNullOrBlank()) {
                        EtagStore.save("/api/v1/bookings/${dto.id}", EtagStore.formatEtag(dto.version))
                    }
                }
                Result.success(items)
            } else {
                Result.failure(Exception("Failed to list bookings"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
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
            val res = apiService.cancelBooking(bookingId, CancelBookingRequest(reason = reason))
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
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
}
