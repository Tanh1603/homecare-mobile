package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface BookingCreateUiState {
    data object Idle : BookingCreateUiState
    data object Submitting : BookingCreateUiState
    data class Success(val booking: BookingDto) : BookingCreateUiState
    data class Error(val message: String) : BookingCreateUiState
}

data class ServiceCatalogUiState(
    val isLoading: Boolean = false,
    val services: List<ServiceOfferingDto> = emptyList(),
    val selectedCategory: String? = null,
    val errorMessage: String? = null
)

class BookingViewModel(
    private val repository: BookingRepository
) : ViewModel() {

    private val _catalogState = MutableStateFlow(ServiceCatalogUiState(isLoading = true))
    val catalogState: StateFlow<ServiceCatalogUiState> = _catalogState.asStateFlow()

    private val _createState = MutableStateFlow<BookingCreateUiState>(BookingCreateUiState.Idle)
    val createState: StateFlow<BookingCreateUiState> = _createState.asStateFlow()

    init {
        loadServices()
    }

    fun loadServices(category: String? = null) {
        _catalogState.update { it.copy(isLoading = true, selectedCategory = category, errorMessage = null) }
        viewModelScope.launch {
            val res = repository.listServices(category)
            res.fold(
                onSuccess = { list ->
                    _catalogState.update { it.copy(isLoading = false, services = list) }
                },
                onFailure = { err ->
                    _catalogState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    // Luồng 1: Yêu cầu bảo hành 0 ₫ (WARRANTY_CLAIM)
    fun createWarrantyClaimBooking(
        serviceId: String,
        deviceId: String,
        warrantyId: String,
        address: String,
        notes: String? = null,
        scheduledAt: String? = null,
        serviceAddressId: String? = null
    ) {
        submitBooking(
            CreateBookingRequest(
                serviceId = serviceId,
                deviceId = deviceId,
                warrantyId = warrantyId,
                bookingType = "WARRANTY_CLAIM",
                address = address.ifBlank { null },
                notes = notes,
                preferredStart = scheduledAt,
                serviceAddressId = serviceAddressId
            )
        )
    }

    // Luồng 2: Đặt thợ của Cửa hàng quen (Affinity +25 điểm)
    fun createPreferredProviderBooking(
        serviceId: String,
        providerId: String,
        deviceId: String? = null,
        address: String,
        notes: String? = null,
        scheduledAt: String? = null,
        serviceAddressId: String? = null
    ) {
        submitBooking(
            CreateBookingRequest(
                serviceId = serviceId,
                deviceId = deviceId,
                preferredProviderId = providerId,
                bookingType = "STANDARD",
                address = address.ifBlank { null },
                notes = notes,
                preferredStart = scheduledAt,
                serviceAddressId = serviceAddressId
            )
        )
    }

    // Luồng 3: Đặt dịch vụ tự do trên Marketplace (STANDARD)
    fun createStandardMarketplaceBooking(
        serviceId: String,
        deviceId: String? = null,
        address: String,
        notes: String? = null,
        scheduledAt: String? = null,
        serviceAddressId: String? = null
    ) {
        submitBooking(
            CreateBookingRequest(
                serviceId = serviceId,
                deviceId = deviceId,
                bookingType = "STANDARD",
                address = address.ifBlank { null },
                notes = notes,
                preferredStart = scheduledAt,
                serviceAddressId = serviceAddressId
            )
        )
    }

    private fun submitBooking(request: CreateBookingRequest) {
        val sanitized = request.copy(
            serviceId = request.serviceId.trim(),
            deviceId = request.deviceId?.trim()?.takeIf { it.isNotEmpty() },
            warrantyId = request.warrantyId?.trim()?.takeIf { it.isNotEmpty() },
            preferredProviderId = request.preferredProviderId?.trim()?.takeIf { it.isNotEmpty() },
            serviceAddressId = request.serviceAddressId?.trim()?.takeIf { it.isNotEmpty() },
            address = request.address?.trim()?.takeIf { it.isNotEmpty() },
            notes = request.notes?.trim()?.takeIf { it.isNotEmpty() }
        )

        if (sanitized.serviceId.isBlank()) {
            _createState.value = BookingCreateUiState.Error("Vui lòng chọn dịch vụ hợp lệ trước khi đặt lịch")
            return
        }
        if (sanitized.serviceAddressId == null && sanitized.address == null) {
            _createState.value = BookingCreateUiState.Error("Vui lòng chọn hoặc cung cấp địa chỉ thực hiện dịch vụ")
            return
        }

        _createState.value = BookingCreateUiState.Submitting
        viewModelScope.launch {
            val res = repository.createBooking(sanitized)
            res.fold(
                onSuccess = { booking ->
                    _createState.value = BookingCreateUiState.Success(booking)
                },
                onFailure = { err ->
                    _createState.value = BookingCreateUiState.Error(err.message ?: "Đặt lịch thất bại")
                }
            )
        }
    }

    companion object {
        fun isValidUuid(value: String?): Boolean {
            if (value.isNullOrBlank()) return false
            return runCatching { java.util.UUID.fromString(value.trim()) }.isSuccess
        }
    }

    fun resetCreateState() {
        _createState.value = BookingCreateUiState.Idle
    }

    private val _quoteAcceptState = MutableStateFlow<Result<QuotationDto>?>(null)
    val quoteAcceptState: StateFlow<Result<QuotationDto>?> = _quoteAcceptState.asStateFlow()

    private val _quotationSubmitting = MutableStateFlow(false)
    val quotationSubmitting: StateFlow<Boolean> = _quotationSubmitting.asStateFlow()

    fun resetQuoteAcceptState() {
        _quoteAcceptState.value = null
    }

    fun acceptQuotation(
        requestId: String,
        quoteId: String,
        version: Int,
        idempotencyKey: String = "quote-accept-$quoteId-v$version"
    ) {
        if (_quotationSubmitting.value) return
        _quotationSubmitting.value = true
        _quotationActionError.value = null
        viewModelScope.launch {
            val result = repository.acceptQuotation(
                requestId = requestId,
                quoteId = quoteId,
                version = version,
                idempotencyKey = idempotencyKey
            )
            _quotationSubmitting.value = false
            result.onFailure { err ->
                _quotationActionError.value = err.message ?: "Chấp nhận báo giá thất bại"
            }
            _quoteAcceptState.value = result
        }
    }

    private val _fallbackSelectionState = MutableStateFlow<Result<ServiceRequestDto>?>(null)
    val fallbackSelectionState: StateFlow<Result<ServiceRequestDto>?> = _fallbackSelectionState.asStateFlow()

    private val _quotations = MutableStateFlow<List<QuotationDto>>(emptyList())
    val quotations: StateFlow<List<QuotationDto>> = _quotations.asStateFlow()

    private val _quotationsLoading = MutableStateFlow(false)
    val quotationsLoading: StateFlow<Boolean> = _quotationsLoading.asStateFlow()

    private val _quotationActionError = MutableStateFlow<String?>(null)
    val quotationActionError: StateFlow<String?> = _quotationActionError.asStateFlow()

    fun loadQuotations(requestId: String) {
        _quotationsLoading.value = true
        _quotationActionError.value = null
        viewModelScope.launch {
            repository.listQuotations(requestId).fold(
                onSuccess = { list ->
                    _quotations.value = list
                    _quotationsLoading.value = false
                },
                onFailure = { err ->
                    _quotationActionError.value = err.message ?: "Không thể tải báo giá"
                    _quotationsLoading.value = false
                }
            )
        }
    }

    fun rejectQuotation(requestId: String, quoteId: String, reason: String) {
        if (_quotationSubmitting.value) return
        val clean = reason.trim()
        if (clean.isEmpty()) {
            _quotationActionError.value = "Vui lòng nhập lý do từ chối báo giá"
            return
        }
        _quotationSubmitting.value = true
        _quotationActionError.value = null
        viewModelScope.launch {
            repository.rejectQuotation(requestId, quoteId, clean).fold(
                onSuccess = {
                    _quotationSubmitting.value = false
                    loadQuotations(requestId)
                },
                onFailure = { err ->
                    _quotationSubmitting.value = false
                    _quotationActionError.value = err.message ?: "Từ chối báo giá thất bại"
                }
            )
        }
    }

    fun cancelServiceRequest(requestId: String, reason: String? = null) {
        viewModelScope.launch {
            repository.cancelServiceRequest(requestId, reason).onFailure { err ->
                _quotationActionError.value = err.message ?: "Hủy yêu cầu thất bại"
            }
        }
    }

    fun selectFallbackProvider(
        requestId: String,
        providerId: String,
        serviceOfferingId: String? = null,
        priceType: String? = null,
        requiresOnsiteSurvey: Boolean? = null,
        inspectionFee: Long? = null
    ) {
        viewModelScope.launch {
            _fallbackSelectionState.value = repository.selectFallbackProvider(
                requestId = requestId,
                request = SelectFallbackProviderRequest(
                    providerId = providerId,
                    serviceOfferingId = serviceOfferingId,
                    priceType = priceType,
                    requiresOnsiteSurvey = requiresOnsiteSurvey,
                    inspectionFee = inspectionFee
                )
            )
        }
    }
}
