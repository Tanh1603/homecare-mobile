package com.tanh.homecare_mobile.feature.customer.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingWarrantySnapshotsDto
import com.tanh.homecare_mobile.feature.customer.service_booking.RescheduleBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestDto
import com.tanh.homecare_mobile.feature.customer.service_booking.SubmitWarrantyClaimRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActivityUiState(
    val isLoading: Boolean = false,
    val orders: List<OrderResponse> = emptyList(),
    val bookings: List<BookingDto> = emptyList(),
    val serviceRequests: List<ServiceRequestDto> = emptyList(),
    val selectedBooking: BookingDto? = null,
    val warrantySnapshots: BookingWarrantySnapshotsDto? = null,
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
            val requestsRes = bookingRepository.listServiceRequests()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    orders = ordersRes.getOrDefault(emptyList()),
                    bookings = bookingsRes.getOrDefault(emptyList()),
                    serviceRequests = requestsRes.getOrDefault(emptyList()),
                    errorMessage = if (ordersRes.isFailure && bookingsRes.isFailure && requestsRes.isFailure) {
                        "Không thể tải dữ liệu hoạt động"
                    } else null
                )
            }
        }
    }

    fun loadBookingDetail(bookingId: String) {
        viewModelScope.launch {
            val res = bookingRepository.getBooking(bookingId)
            val snapshots = bookingRepository.getBookingWarrantySnapshots(bookingId).getOrNull()
            res.fold(
                onSuccess = { b ->
                    _uiState.update { it.copy(selectedBooking = b, warrantySnapshots = snapshots) }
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

    fun cancelServiceRequest(requestId: String, reason: String? = "Khách hàng hủy yêu cầu") {
        viewModelScope.launch {
            bookingRepository.cancelServiceRequest(requestId, reason).fold(
                onSuccess = { loadAll() },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun requestReschedule(
        bookingId: String,
        preferredStart: String,
        preferredEnd: String,
        reason: String? = null
    ) {
        viewModelScope.launch {
            bookingRepository.requestReschedule(
                bookingId,
                RescheduleBookingRequest(preferredStart, preferredEnd, reason)
            ).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedBooking = updated, errorMessage = null) }
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun confirmReschedule(bookingId: String, approved: Boolean, reason: String? = null) {
        viewModelScope.launch {
            bookingRepository.confirmReschedule(bookingId, approved, reason).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedBooking = updated, errorMessage = null) }
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun reportTechnicianNoShow(
        bookingId: String,
        resolutionAction: String = "REOPEN_FALLBACK",
        reason: String? = null
    ) {
        viewModelScope.launch {
            bookingRepository.reportTechnicianNoShow(bookingId, resolutionAction, reason).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedBooking = updated, errorMessage = null) }
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun acceptBooking(bookingId: String, note: String? = null) {
        viewModelScope.launch {
            bookingRepository.acceptBooking(bookingId, note).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedBooking = updated, errorMessage = null) }
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun requestRevision(bookingId: String, reason: String) {
        viewModelScope.launch {
            bookingRepository.requestRevision(bookingId, reason).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(selectedBooking = updated, errorMessage = null) }
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun openDispute(bookingId: String, category: String, description: String) {
        viewModelScope.launch {
            bookingRepository.openDispute(bookingId, category, description).fold(
                onSuccess = {
                    loadBookingDetail(bookingId)
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun submitWarrantyClaim(
        bookingId: String,
        warrantyCategory: String,
        issueDescription: String,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            bookingRepository.submitWarrantyClaim(
                SubmitWarrantyClaimRequest(
                    bookingId = bookingId,
                    warrantyCategory = warrantyCategory,
                    warrantyIssuer = "PROVIDER",
                    issueDescription = issueDescription
                )
            ).fold(
                onSuccess = {
                    loadBookingDetail(bookingId)
                    onSubmitted()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }
}
