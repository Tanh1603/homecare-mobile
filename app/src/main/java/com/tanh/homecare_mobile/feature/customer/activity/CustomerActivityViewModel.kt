package com.tanh.homecare_mobile.feature.customer.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActivityUiState(
    val isLoading: Boolean = false,
    val orders: List<OrderResponse> = emptyList(),
    val bookings: List<BookingDto> = emptyList(),
    val selectedBooking: BookingDto? = null,
    val errorMessage: String? = null
)

class CustomerActivityViewModel(
    private val commerceRepository: CommerceRepository,
    private val bookingRepository: BookingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivityUiState(isLoading = true))
    val uiState: StateFlow<ActivityUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val ordersRes = commerceRepository.listOrders()
            val bookingsRes = bookingRepository.listBookings()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    orders = ordersRes.getOrDefault(emptyList()),
                    bookings = bookingsRes.getOrDefault(emptyList()),
                    errorMessage = if (ordersRes.isFailure && bookingsRes.isFailure) "Không thể tải dữ liệu hoạt động" else null
                )
            }
        }
    }

    fun loadBookingDetail(bookingId: String) {
        viewModelScope.launch {
            val res = bookingRepository.getBooking(bookingId)
            res.fold(
                onSuccess = { b ->
                    _uiState.update { it.copy(selectedBooking = b) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun cancelBooking(bookingId: String, reason: String? = "Khách hàng chủ động hủy lịch") {
        viewModelScope.launch {
            val res = bookingRepository.cancelBooking(bookingId, reason)
            res.fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedBooking = updated) }
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun approveExtraCost(bookingId: String, updateId: String, approved: Boolean, note: String? = null) {
        viewModelScope.launch {
            val res = bookingRepository.approveExtraCost(bookingId, updateId, approved, note)
            res.fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedBooking = updated) }
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun linkDeviceToBooking(
        bookingId: String,
        deviceId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            bookingRepository.linkDeviceToBooking(bookingId, deviceId).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedBooking = updated, errorMessage = null) }
                    loadAll()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val res = commerceRepository.cancelOrder(orderId)
            res.fold(
                onSuccess = { loadAll() },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }
}
