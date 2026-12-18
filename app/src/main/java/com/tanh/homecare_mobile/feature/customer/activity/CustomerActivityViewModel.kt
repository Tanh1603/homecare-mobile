package com.tanh.homecare_mobile.feature.customer.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingPartsUsageDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingPaymentSummaryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingWarrantySnapshotsDto
import com.tanh.homecare_mobile.feature.customer.service_booking.FreeRescheduleRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.QuotationDto
import com.tanh.homecare_mobile.feature.customer.service_booking.RescheduleBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestDto
import com.tanh.homecare_mobile.feature.customer.service_booking.SubmitWarrantyClaimRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.WarrantyClaimDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal val PARTS_VISIBLE_BOOKING_STATUSES = setOf(
    "COMPLETED_PENDING_ACCEPTANCE",
    "REVISION_REQUESTED",
    "DISPUTED",
    "ACCEPTED",
    "COMPLETED"
)

data class ActivityUiState(
    val isLoading: Boolean = false,
    val orders: List<OrderResponse> = emptyList(),
    val selectedOrder: OrderResponse? = null,
    val isLoadingOrderDetail: Boolean = false,
    val bookings: List<BookingDto> = emptyList(),
    val serviceRequests: List<ServiceRequestDto> = emptyList(),
    val selectedBooking: BookingDto? = null,
    val warrantySnapshots: BookingWarrantySnapshotsDto? = null,
    val payment: BookingPaymentSummaryDto? = null,
    val partsUsage: List<BookingPartsUsageDto> = emptyList(),
    val isLoadingPartsUsage: Boolean = false,
    val partsUsageError: String? = null,
    val warrantyClaims: List<WarrantyClaimDto> = emptyList(),
    val isLoadingWarrantyClaims: Boolean = false,
    val warrantyClaimsError: String? = null,
    val isSubmittingWarrantyClaim: Boolean = false,
    val revisedQuotations: List<QuotationDto> = emptyList(),
    val isSubmittingRevisedQuote: Boolean = false,
    val errorMessage: String? = null
)

class CustomerActivityViewModel(
    private val commerceRepository: CommerceRepository,
    private val bookingRepository: BookingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivityUiState(isLoading = true))
    val uiState: StateFlow<ActivityUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var fetchedAt = System.nanoTime()

    init {
        loadAll()
    }

    fun refreshIfStale(minAgeMillis: Long = 2_000L) {
        if (refreshJob?.isActive != true && System.nanoTime() - fetchedAt >= minAgeMillis * 1_000_000L) {
            loadAll()
        }
    }

    fun loadOrderDetail(orderId: String) {
        val cached = _uiState.value.orders.firstOrNull { it.id == orderId }
        _uiState.update {
            it.copy(
                selectedOrder = cached ?: it.selectedOrder?.takeIf { o -> o.id == orderId },
                isLoadingOrderDetail = true
            )
        }
        viewModelScope.launch {
            val res = commerceRepository.getOrder(orderId)
            res.fold(
                onSuccess = { fresh ->
                    _uiState.update { state ->
                        val updatedOrders = if (state.orders.any { it.id == fresh.id }) {
                            state.orders.map { if (it.id == fresh.id) fresh else it }
                        } else {
                            listOf(fresh) + state.orders
                        }
                        state.copy(
                            orders = updatedOrders,
                            selectedOrder = if (state.selectedOrder?.id == orderId || state.selectedOrder == null) fresh else state.selectedOrder,
                            isLoadingOrderDetail = false
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingOrderDetail = false) }
                }
            )
        }
    }

    fun clearSelectedOrder() {
        _uiState.update { it.copy(selectedOrder = null, isLoadingOrderDetail = false) }
    }

    fun loadAll() {
        refreshJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        refreshJob = viewModelScope.launch {
            val orders = async { commerceRepository.listOrders() }
            val bookings = async { bookingRepository.listBookings() }
            val requests = async { bookingRepository.listActivityServiceRequests() }
            val ordersRes = orders.await()
            val bookingsRes = bookings.await()
            val requestsRes = requests.await()
            fetchedAt = System.nanoTime()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    orders = ordersRes.getOrNull() ?: it.orders,
                    bookings = bookingsRes.getOrNull() ?: it.bookings,
                    serviceRequests = requestsRes.getOrNull() ?: it.serviceRequests,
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

            res.fold(
                onSuccess = { b ->
                    _uiState.update {
                        it.copy(
                            selectedBooking = b,
                            warrantySnapshots = null,
                            payment = null,
                            partsUsage = emptyList(),
                            isLoadingPartsUsage = b.status in PARTS_VISIBLE_BOOKING_STATUSES,
                            partsUsageError = null,
                            warrantyClaims = emptyList(),
                            isLoadingWarrantyClaims = b.status in listOf("ACCEPTED", "COMPLETED"),
                            warrantyClaimsError = null,
                            revisedQuotations = emptyList()
                        )
                    }
                    val snapshots = async { bookingRepository.getBookingWarrantySnapshots(bookingId).getOrNull() }
                    val payment = async { bookingRepository.getBookingPayments(bookingId).getOrNull() }
                    val revised = async { bookingRepository.listRevisedQuotations(bookingId).getOrDefault(emptyList()) }
                    val parts = async {
                        if (b.status in PARTS_VISIBLE_BOOKING_STATUSES) bookingRepository.listPartsUsage(bookingId)
                        else Result.success(emptyList<BookingPartsUsageDto>())
                    }
                    val claims = async {
                        if (b.status in listOf("ACCEPTED", "COMPLETED")) bookingRepository.listWarrantyClaims(bookingId)
                        else Result.success(emptyList<WarrantyClaimDto>())
                    }
                    val fetchedSnapshots = snapshots.await()
                    val fetchedPayment = payment.await()
                    val fetchedRevised = revised.await()
                    val fetchedParts = parts.await()
                    val fetchedClaims = claims.await()
                    _uiState.update {
                        if (it.selectedBooking?.id == bookingId) it.copy(
                            warrantySnapshots = fetchedSnapshots,
                            payment = fetchedPayment,
                            partsUsage = fetchedParts.getOrDefault(emptyList()),
                            isLoadingPartsUsage = false,
                            partsUsageError = fetchedParts.exceptionOrNull()?.message,
                            warrantyClaims = fetchedClaims.getOrDefault(emptyList()),
                            isLoadingWarrantyClaims = false,
                            warrantyClaimsError = fetchedClaims.exceptionOrNull()?.message,
                            revisedQuotations = fetchedRevised
                        ) else it
                    }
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
                onSuccess = { cancelled ->
                    _uiState.update { state ->
                        state.copy(
                            selectedOrder = if (state.selectedOrder?.id == orderId) cancelled else state.selectedOrder
                        )
                    }
                    loadAll()
                },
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

    fun freeReschedule(
        bookingId: String,
        preferredStart: String,
        preferredEnd: String,
        reason: String? = null
    ) {
        viewModelScope.launch {
            bookingRepository.freeReschedule(
                bookingId,
                FreeRescheduleRequest(
                    preferredStart,
                    preferredEnd,
                    reason
                )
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

    fun acceptRevisedQuotation(bookingId: String, quoteId: String, version: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingRevisedQuote = true, errorMessage = null) }
            bookingRepository.acceptRevisedQuotation(bookingId, quoteId, version).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSubmittingRevisedQuote = false) }
                    loadBookingDetail(bookingId)
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmittingRevisedQuote = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun rejectRevisedQuotation(bookingId: String, quoteId: String, reason: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingRevisedQuote = true, errorMessage = null) }
            bookingRepository.rejectRevisedQuotation(bookingId, quoteId, reason).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSubmittingRevisedQuote = false) }
                    loadBookingDetail(bookingId)
                    loadAll()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmittingRevisedQuote = false, errorMessage = err.message) }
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
        if (_uiState.value.isSubmittingWarrantyClaim) return
        _uiState.update { it.copy(isSubmittingWarrantyClaim = true, errorMessage = null) }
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
                    _uiState.update { it.copy(isSubmittingWarrantyClaim = false) }
                    loadBookingDetail(bookingId)
                    onSubmitted()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmittingWarrantyClaim = false, errorMessage = err.message) }
                }
            )
        }
    }
}
