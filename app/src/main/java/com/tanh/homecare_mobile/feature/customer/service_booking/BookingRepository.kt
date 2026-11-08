package com.tanh.homecare_mobile.feature.customer.service_booking

interface BookingRepository {
    suspend fun listServices(category: String? = null): Result<List<ServiceOfferingDto>>
    suspend fun getProvider(providerId: String): Result<ProviderDto>
    suspend fun createBooking(request: CreateBookingRequest): Result<BookingDto>
    suspend fun listBookings(status: String? = null): Result<List<BookingDto>>
    suspend fun getBooking(bookingId: String): Result<BookingDto>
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
                Result.success(res.body()!!.data!!.items)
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
            if (res.isSuccessful && res.body()?.data != null) {
                Result.success(res.body()!!.data!!)
            } else {
                Result.failure(Exception("Booking not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
