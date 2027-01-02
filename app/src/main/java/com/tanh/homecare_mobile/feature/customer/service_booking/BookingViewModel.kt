package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.core.format.updateDynamicServiceCategories
import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.feature.customer.household.HouseholdRepository
import com.tanh.homecare_mobile.feature.customer.household.LocationDto
import com.tanh.homecare_mobile.feature.customer.household.UserAddressDto
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

sealed interface AvailabilityPreviewUiState {
    data object Idle : AvailabilityPreviewUiState
    data object Loading : AvailabilityPreviewUiState
    data class Loaded(val preview: AvailabilityPreviewDto) : AvailabilityPreviewUiState
    data class Error(val message: String) : AvailabilityPreviewUiState
}

sealed interface ServiceAvailabilityUiState {
    data object Idle : ServiceAvailabilityUiState
    data class Loading(val dateIso: String) : ServiceAvailabilityUiState
    data class Loaded(
        val availability: ServiceAvailabilityDto,
        val provinceCode: String? = null,
        val wardCode: String? = null
    ) : ServiceAvailabilityUiState
    data class Error(
        val message: String,
        val serviceId: String = "",
        val dateIso: String = "",
        val provinceCode: String? = null,
        val wardCode: String? = null
    ) : ServiceAvailabilityUiState
}

sealed interface BookingCreateUiState {
    data object Idle : BookingCreateUiState
    data object Submitting : BookingCreateUiState
    data class Success(val booking: BookingDto) : BookingCreateUiState
    data class QuoteRequestSent(val requestId: String) : BookingCreateUiState
    data class Error(val message: String) : BookingCreateUiState
}

data class ServiceCatalogUiState(
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val categoriesLoading: Boolean = false,
    val categories: List<ServiceCategoryDto> = emptyList(),
    val categoriesError: String? = null,
    val services: List<ServiceOfferingDto> = emptyList(),
    val selectedCategory: String? = null,
    val searchQuery: String = "",
    val priceType: String? = null,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val provinceCode: String? = null,
    val provinceName: String? = null,
    val wardCode: String? = null,
    val wardName: String? = null,
    val provinces: List<LocationDto> = emptyList(),
    val wards: List<LocationDto> = emptyList(),
    val savedAddresses: List<UserAddressDto> = emptyList(),
    val provincesLoading: Boolean = false,
    val wardsLoading: Boolean = false,
    val minRating: Double? = null,
    val sort: String = "rating",
    val categoryFields: List<ServiceCategoryFieldDto> = emptyList(),
    val attributeFilters: Map<String, String> = emptyMap(),
    val page: Int = 1,
    val totalElements: Long = 0L,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val loadMoreError: String? = null
)

class BookingViewModel(
    private val repository: BookingRepository,
    private val loadInitialServices: Boolean = true,
    private val householdRepository: HouseholdRepository? = null
) : ViewModel() {

    private val _catalogState = MutableStateFlow(ServiceCatalogUiState(isLoading = loadInitialServices))
    val catalogState: StateFlow<ServiceCatalogUiState> = _catalogState.asStateFlow()

    private val _createState = MutableStateFlow<BookingCreateUiState>(BookingCreateUiState.Idle)
    val createState: StateFlow<BookingCreateUiState> = _createState.asStateFlow()
    private val _availabilityPreviewState =
        MutableStateFlow<AvailabilityPreviewUiState>(AvailabilityPreviewUiState.Idle)
    val availabilityPreviewState: StateFlow<AvailabilityPreviewUiState> =
        _availabilityPreviewState.asStateFlow()
    private val _serviceAvailabilityState =
        MutableStateFlow<ServiceAvailabilityUiState>(ServiceAvailabilityUiState.Idle)
    val serviceAvailabilityState: StateFlow<ServiceAvailabilityUiState> =
        _serviceAvailabilityState.asStateFlow()
    private var pendingQuote: Pair<CreateServiceRequestInput, String>? = null
    private var pendingBooking: Pair<CreateBookingRequest, String>? = null
    private var availabilityPreviewJob: Job? = null
    private var serviceAvailabilityJob: Job? = null
    private var catalogSearchJob: Job? = null
    private var categoryFieldsJob: Job? = null
    private var wardsJob: Job? = null

    init {
        loadCategories()
        if (loadInitialServices) {
            loadServices()
        }
    }

    fun loadCategories() {
        _catalogState.update { it.copy(categoriesLoading = true, categoriesError = null) }
        viewModelScope.launch {
            repository.listServiceCategories().fold(
                onSuccess = { list ->
                    updateDynamicServiceCategories(list)
                    _catalogState.update {
                        it.copy(
                            categoriesLoading = false,
                            categories = list,
                            categoriesError = null
                        )
                    }
                },
                onFailure = { err ->
                    _catalogState.update {
                        it.copy(
                            categoriesLoading = false,
                            categoriesError = err.message ?: "Không thể tải danh mục dịch vụ"
                        )
                    }
                }
            )
        }
    }

    fun loadServices(category: String? = null) {
        val cur = _catalogState.value
        val hasActiveFilters = cur.priceType != null ||
            cur.minPrice != null ||
            cur.maxPrice != null ||
            cur.minRating != null ||
            cur.sort != "rating"
        if (!loadInitialServices && category == null && cur.searchQuery.isBlank() && !hasActiveFilters) {
            clearSearchToSuggestions()
            return
        }
        val categoryChanged = cur.selectedCategory != category
        _catalogState.update {
            it.copy(
                selectedCategory = category,
                attributeFilters = if (categoryChanged) emptyMap() else it.attributeFilters,
                categoryFields = if (category == null) emptyList() else it.categoryFields,
                page = 1,
                errorMessage = null
            )
        }
        if (categoryChanged) {
            loadCategoryFields(category)
        }
        executeCatalogSearch(page = 1, append = false, debounced = false)
    }

    fun selectCategoryByHint(hint: String?) {
        if (hint.isNullOrBlank()) {
            loadServices(null)
            return
        }
        val categories = _catalogState.value.categories.filter { it.active }
        val matched = when (hint.uppercase()) {
            "AC" -> categories.firstOrNull {
                it.code.contains("AC", ignoreCase = true) ||
                    it.code.contains("AIR_CONDITIONER", ignoreCase = true) ||
                    it.name.contains("máy lạnh", ignoreCase = true) ||
                    it.name.contains("điều hòa", ignoreCase = true)
            }?.code
            "WASHER" -> categories.firstOrNull {
                it.code.contains("WASH", ignoreCase = true) ||
                    it.name.contains("máy giặt", ignoreCase = true)
            }?.code
            "WATER_PURIFIER" -> categories.firstOrNull {
                it.code.contains("WATER_PURIFIER", ignoreCase = true) ||
                    it.name.contains("lọc nước", ignoreCase = true)
            }?.code
            else -> categories.firstOrNull { it.code.equals(hint, ignoreCase = true) }?.code
        }
        loadServices(matched?.takeIf { it.isNotBlank() })
    }

    fun updateSearchQuery(query: String, debounced: Boolean = true) {
        val cur = _catalogState.value
        val hasActiveCategoryOrFilter = cur.selectedCategory != null ||
            cur.priceType != null ||
            cur.minPrice != null ||
            cur.maxPrice != null ||
            cur.minRating != null ||
            cur.attributeFilters.isNotEmpty() ||
            cur.sort != "rating"
        if (!loadInitialServices && query.isBlank() && !hasActiveCategoryOrFilter) {
            clearSearchToSuggestions()
            return
        }
        _catalogState.update { it.copy(searchQuery = query, page = 1, errorMessage = null) }
        executeCatalogSearch(page = 1, append = false, debounced = debounced)
    }

    fun clearSearchToSuggestions() {
        catalogSearchJob?.cancel()
        categoryFieldsJob?.cancel()
        _catalogState.update {
            it.copy(
                isLoading = false,
                isLoadingMore = false,
                services = emptyList(),
                selectedCategory = null,
                searchQuery = "",
                priceType = null,
                minPrice = null,
                maxPrice = null,
                provinceCode = null,
                provinceName = null,
                wardCode = null,
                wardName = null,
                minRating = null,
                sort = "rating",
                categoryFields = emptyList(),
                attributeFilters = emptyMap(),
                page = 1,
                totalElements = 0L,
                hasMore = false,
                errorMessage = null,
                loadMoreError = null
            )
        }
    }

    fun loadLocationOptions() {
        val repo = householdRepository ?: return
        val cur = _catalogState.value
        if (cur.provinces.isEmpty() && !cur.provincesLoading) {
            _catalogState.update { it.copy(provincesLoading = true) }
            viewModelScope.launch {
                val provinces = repo.listProvinces().getOrDefault(emptyList())
                val addresses = repo.listAddresses().getOrDefault(emptyList())
                _catalogState.update {
                    it.copy(
                        provinces = provinces,
                        savedAddresses = addresses,
                        provincesLoading = false
                    )
                }
            }
        }
        cur.provinceCode?.let { loadWardsForProvince(it) }
    }

    fun loadWardsForProvince(provinceCode: String?) {
        wardsJob?.cancel()
        val repo = householdRepository ?: return
        if (provinceCode.isNullOrBlank()) {
            _catalogState.update { it.copy(wards = emptyList(), wardsLoading = false) }
            return
        }
        _catalogState.update { it.copy(wardsLoading = true) }
        wardsJob = viewModelScope.launch {
            val wards = repo.listWards(provinceCode).getOrDefault(emptyList())
            ensureActive()
            _catalogState.update { it.copy(wards = wards, wardsLoading = false) }
        }
    }

    fun changeSort(sort: String) {
        _catalogState.update { it.copy(sort = sort, page = 1, errorMessage = null) }
        executeCatalogSearch(page = 1, append = false, debounced = false)
    }

    fun applyFilters(
        priceType: String?,
        minPrice: Long?,
        maxPrice: Long?,
        minRating: Double?,
        attributeFilters: Map<String, String>,
        sort: String? = null,
        provinceCode: String? = _catalogState.value.provinceCode,
        provinceName: String? = _catalogState.value.provinceName,
        wardCode: String? = _catalogState.value.wardCode,
        wardName: String? = _catalogState.value.wardName
    ) {
        _catalogState.update {
            it.copy(
                priceType = priceType,
                minPrice = minPrice,
                maxPrice = maxPrice,
                provinceCode = provinceCode,
                provinceName = provinceName,
                wardCode = if (provinceCode.isNullOrBlank()) null else wardCode,
                wardName = if (provinceCode.isNullOrBlank()) null else wardName,
                minRating = minRating,
                attributeFilters = attributeFilters.filterValues { v -> v.isNotBlank() },
                sort = sort ?: it.sort,
                page = 1,
                errorMessage = null,
                loadMoreError = null
            )
        }
        executeCatalogSearch(page = 1, append = false, debounced = false)
    }

    fun resetFilters() {
        if (!loadInitialServices) {
            clearSearchToSuggestions()
            return
        }
        _catalogState.update {
            it.copy(
                searchQuery = "",
                selectedCategory = null,
                priceType = null,
                minPrice = null,
                maxPrice = null,
                provinceCode = null,
                provinceName = null,
                wardCode = null,
                wardName = null,
                wards = emptyList(),
                minRating = null,
                sort = "rating",
                categoryFields = emptyList(),
                attributeFilters = emptyMap(),
                page = 1,
                errorMessage = null,
                loadMoreError = null
            )
        }
        categoryFieldsJob?.cancel()
        wardsJob?.cancel()
        executeCatalogSearch(page = 1, append = false, debounced = false)
    }

    fun loadNextPage() {
        val cur = _catalogState.value
        if (cur.isLoading || cur.isLoadingMore || !cur.hasMore) return
        executeCatalogSearch(page = cur.page + 1, append = true, debounced = false)
    }

    fun retrySearch() {
        executeCatalogSearch(page = 1, append = false, debounced = false)
    }

    private fun loadCategoryFields(categoryCode: String?) {
        categoryFieldsJob?.cancel()
        if (categoryCode.isNullOrBlank()) {
            _catalogState.update { it.copy(categoryFields = emptyList()) }
            return
        }
        categoryFieldsJob = viewModelScope.launch {
            repository.listCategoryFields(categoryCode).onSuccess { fields ->
                ensureActive()
                _catalogState.update { state ->
                    if (state.selectedCategory == categoryCode) {
                        state.copy(categoryFields = fields)
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun executeCatalogSearch(page: Int, append: Boolean, debounced: Boolean) {
        catalogSearchJob?.cancel()
        _catalogState.update {
            if (append) {
                it.copy(isLoadingMore = true, loadMoreError = null)
            } else {
                it.copy(isLoading = true, isLoadingMore = false, errorMessage = null, loadMoreError = null)
            }
        }
        catalogSearchJob = viewModelScope.launch {
            if (debounced) {
                delay(280L)
            }
            ensureActive()
            val cur = _catalogState.value
            val filter = CatalogSearchFilter(
                q = cur.searchQuery.trim().takeIf { it.isNotEmpty() },
                category = cur.selectedCategory,
                priceType = cur.priceType,
                minPrice = cur.minPrice,
                maxPrice = cur.maxPrice,
                provinceCode = cur.provinceCode,
                wardCode = cur.wardCode,
                minRating = cur.minRating,
                sort = cur.sort,
                attributeFilters = cur.attributeFilters,
                page = page,
                size = 20
            )
            val res = repository.searchServices(filter)
            ensureActive()
            res.fold(
                onSuccess = { result ->
                    _catalogState.update { state ->
                        val merged = if (append) {
                            (state.services + result.items).distinctBy { it.id }
                        } else {
                            result.items
                        }
                        state.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            services = merged,
                            page = page,
                            totalElements = result.totalElements,
                            hasMore = result.hasMore,
                            errorMessage = null,
                            loadMoreError = null
                        )
                    }
                },
                onFailure = { err ->
                    _catalogState.update { state ->
                        if (append) {
                            state.copy(
                                isLoadingMore = false,
                                loadMoreError = err.message ?: "Không tải thêm được danh sách dịch vụ"
                            )
                        } else {
                            state.copy(
                                isLoading = false,
                                isLoadingMore = false,
                                errorMessage = err.message ?: "Không thể tải danh sách dịch vụ"
                            )
                        }
                    }
                }
            )
        }
    }

    internal suspend fun loadServiceDetails(serviceId: String): Result<ServiceOfferingDto> =
        repository.getService(serviceId)

    fun previewAvailability(
        serviceId: String,
        serviceAddressId: String?,
        deviceId: String?,
        deviceType: String?,
        preferredStart: String?,
        preferredEnd: String?
    ) {
        if (!isValidUuid(serviceId)) {
            _availabilityPreviewState.value = AvailabilityPreviewUiState.Idle
            return
        }
        availabilityPreviewJob?.cancel()
        availabilityPreviewJob = viewModelScope.launch {
            _availabilityPreviewState.value = AvailabilityPreviewUiState.Loading
            val req = AvailabilityPreviewRequest(
                serviceId = serviceId,
                serviceAddressId = serviceAddressId?.takeIf { isValidUuid(it) },
                deviceId = deviceId?.takeIf { isValidUuid(it) },
                deviceType = deviceType?.takeIf { it.isNotBlank() },
                preferredStart = preferredStart,
                preferredEnd = preferredEnd
            )
            repository.previewAvailability(req).fold(
                onSuccess = { preview ->
                    ensureActive()
                    _availabilityPreviewState.value = AvailabilityPreviewUiState.Loaded(preview)
                },
                onFailure = { err ->
                    ensureActive()
                    _availabilityPreviewState.value = AvailabilityPreviewUiState.Error(
                        err.message ?: "Không thể kiểm tra lịch trống lúc này."
                    )
                }
            )
        }
    }

    fun clearAvailabilityPreview() {
        availabilityPreviewJob?.cancel()
        availabilityPreviewJob = null
        _availabilityPreviewState.value = AvailabilityPreviewUiState.Idle
    }

    fun loadServiceAvailability(
        serviceId: String,
        dateIso: String,
        provinceCode: String? = null,
        wardCode: String? = null
    ) {
        if (!isValidUuid(serviceId) || dateIso.isBlank()) {
            clearServiceAvailability()
            return
        }
        serviceAvailabilityJob?.cancel()
        val normalizedProvince = provinceCode?.takeIf { it.isNotBlank() }
        val normalizedWard = wardCode?.takeIf { it.isNotBlank() }
        _serviceAvailabilityState.value = ServiceAvailabilityUiState.Loading(dateIso)
        serviceAvailabilityJob = viewModelScope.launch {
            val result = repository.getServiceAvailability(
                serviceId = serviceId,
                date = dateIso,
                provinceCode = normalizedProvince,
                wardCode = normalizedWard
            )
            ensureActive()
            _serviceAvailabilityState.value = result.fold(
                onSuccess = {
                    ServiceAvailabilityUiState.Loaded(
                        availability = it,
                        provinceCode = normalizedProvince,
                        wardCode = normalizedWard
                    )
                },
                onFailure = {
                    ServiceAvailabilityUiState.Error(
                        message = it.message ?: "Không thể tải lịch trống",
                        serviceId = serviceId,
                        dateIso = dateIso,
                        provinceCode = normalizedProvince,
                        wardCode = normalizedWard
                    )
                }
            )
        }
    }

    fun clearServiceAvailability() {
        serviceAvailabilityJob?.cancel()
        serviceAvailabilityJob = null
        _serviceAvailabilityState.value = ServiceAvailabilityUiState.Idle
    }

    internal fun submitServiceOrder(
        service: ServiceOfferingDto,
        warrantyId: String?,
        preferredProviderId: String?,
        deviceId: String?,
        address: String,
        notes: String?,
        addressId: String,
        window: BookingTimeWindow,
        issueMediaIds: List<String> = emptyList(),
        orderId: String? = null,
        orderLineId: String? = null,
        purpose: String? = null
    ) {
        if (_createState.value is BookingCreateUiState.Submitting) return
        when {
            !service.active -> {
                _createState.value = BookingCreateUiState.Error("Dịch vụ hiện không khả dụng.")
            }
            warrantyId != null && deviceId != null -> createWarrantyClaimBooking(
                serviceId = service.id, deviceId = deviceId, warrantyId = warrantyId,
                address = address, notes = notes, serviceAddressId = addressId,
                scheduledAt = window.start, scheduledEnd = window.end
            )
            warrantyId != null -> {
                _createState.value = BookingCreateUiState.Error("Vui lòng chọn thiết bị cần bảo hành.")
            }
            service.priceType == "QUOTE_REQUIRED" -> submitQuoteRequest(
                CreateServiceRequestInput(
                    serviceCategory = service.category,
                    serviceOfferingId = service.id,
                    requiresOnsiteSurvey = true,
                    inspectionFee = service.inspectionFee ?: 0,
                    inspectionFeePolicy = service.inspectionFeePolicy,
                    deviceId = deviceId,
                    preferredProviderId = service.providerId,
                    preferredStart = window.start,
                    preferredEnd = window.end,
                    serviceAddressId = addressId,
                    issueDescription = notes,
                    issueMediaIds = issueMediaIds
                )
            )
            service.priceType != "FIXED" -> {
                _createState.value = BookingCreateUiState.Error("Chưa xác định được loại giá của dịch vụ.")
            }
            preferredProviderId != null -> createPreferredProviderBooking(
                serviceId = service.id, providerId = preferredProviderId, deviceId = deviceId,
                address = address, notes = notes, serviceAddressId = addressId,
                scheduledAt = window.start, scheduledEnd = window.end,
                orderId = orderId, orderLineId = orderLineId, purpose = purpose
            )
            else -> createStandardMarketplaceBooking(
                serviceId = service.id, deviceId = deviceId, address = address, notes = notes,
                serviceAddressId = addressId, scheduledAt = window.start, scheduledEnd = window.end,
                issueMediaIds = issueMediaIds,
                orderId = orderId, orderLineId = orderLineId, purpose = purpose
            )
        }
    }

    private fun submitQuoteRequest(request: CreateServiceRequestInput) {
        val key = pendingQuote?.takeIf { it.first == request }?.second ?: UUID.randomUUID().toString()
        pendingQuote = request to key
        _createState.value = BookingCreateUiState.Submitting
        viewModelScope.launch {
            repository.createServiceRequest(request, key).fold(
                onSuccess = {
                    pendingQuote = null
                    _createState.value = BookingCreateUiState.QuoteRequestSent(it.id)
                },
                onFailure = { err ->
                    _createState.value = BookingCreateUiState.Error(
                        err.message?.takeIf { it.isNotBlank() }
                            ?: "Không gửi được yêu cầu báo giá. Vui lòng thử lại."
                    )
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
        serviceAddressId: String? = null,
        scheduledEnd: String? = null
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
                preferredEnd = scheduledEnd,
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
        serviceAddressId: String? = null,
        scheduledEnd: String? = null,
        orderId: String? = null,
        orderLineId: String? = null,
        purpose: String? = null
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
                preferredEnd = scheduledEnd,
                serviceAddressId = serviceAddressId,
                orderId = orderId,
                orderLineId = orderLineId,
                purpose = purpose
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
        serviceAddressId: String? = null,
        scheduledEnd: String? = null,
        issueMediaIds: List<String> = emptyList(),
        orderId: String? = null,
        orderLineId: String? = null,
        purpose: String? = null
    ) {
        submitBooking(
            CreateBookingRequest(
                serviceId = serviceId,
                deviceId = deviceId,
                bookingType = "STANDARD",
                address = address.ifBlank { null },
                notes = notes,
                preferredStart = scheduledAt,
                preferredEnd = scheduledEnd,
                serviceAddressId = serviceAddressId,
                issueMediaIds = issueMediaIds,
                orderId = orderId,
                orderLineId = orderLineId,
                purpose = purpose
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

        val key = pendingBooking?.takeIf { it.first == sanitized }?.second
            ?: UUID.randomUUID().toString().also { pendingBooking = sanitized to it }
        val payloadWithKey = sanitized.copy(clientRequestId = key)
        _createState.value = BookingCreateUiState.Submitting
        viewModelScope.launch {
            val res = repository.createBooking(payloadWithKey, key)
            res.fold(
                onSuccess = { booking ->
                    pendingBooking = null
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
            return runCatching { UUID.fromString(value.trim()) }.isSuccess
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
        repairStart: String? = null,
        repairEnd: String? = null,
        idempotencyKey: String = UUID.nameUUIDFromBytes(
            "quote-accept-$quoteId-$version-$repairStart-$repairEnd".toByteArray()
        ).toString()
    ) {
        if (_quotationSubmitting.value) return
        _quotationSubmitting.value = true
        _quotationActionError.value = null
        viewModelScope.launch {
            val result = repository.acceptQuotation(
                requestId = requestId,
                quoteId = quoteId,
                request = AcceptQuotationRequest(version, repairStart, repairEnd),
                idempotencyKey = idempotencyKey
            )
            _quotationSubmitting.value = false
            result.onFailure { err ->
                _quotationActionError.value = quotationApprovalError(err)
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

    private val _quotationActionError = MutableStateFlow<Int?>(null)
    val quotationActionError = _quotationActionError.asStateFlow()

    private val _quotationRequest = MutableStateFlow<ServiceRequestDto?>(null)
    val quotationRequest = _quotationRequest.asStateFlow()

    private val _quotationDiagnostic = MutableStateFlow<BookingDto?>(null)
    val quotationDiagnostic = _quotationDiagnostic.asStateFlow()

    private var quotationLoadJob: Job? = null

    fun loadQuotations(requestId: String) {
        quotationLoadJob?.cancel()
        if (_quotationRequest.value?.id != requestId) _quotations.value = emptyList()
        _quotationRequest.value = null
        _quotationDiagnostic.value = null
        _quotationsLoading.value = true
        _quotationActionError.value = null
        quotationLoadJob = viewModelScope.launch {
            val result = repository.listQuotations(requestId)
            coroutineContext.ensureActive()
            result.fold(
                onSuccess = { list ->
                    _quotations.value = list
                    if (list.any { it.status == "SENT" }) {
                        val request = repository.getServiceRequest(requestId).getOrNull()
                        val diagnostic = request?.diagnosticBookingId?.let { bookingId ->
                            repository.getBooking(bookingId).getOrNull()
                        }
                        coroutineContext.ensureActive()
                        _quotationRequest.value = request
                        _quotationDiagnostic.value = diagnostic
                    }
                },
                onFailure = { _quotationActionError.value = R.string.quotation_load_error }
            )
            _quotationsLoading.value = false
        }
    }

    fun rejectQuotation(requestId: String, quoteId: String, reason: String) {
        if (_quotationSubmitting.value) return
        val clean = reason.trim()
        if (clean.isEmpty()) {
            _quotationActionError.value = R.string.quotation_rejection_reason_required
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
                onFailure = {
                    _quotationSubmitting.value = false
                    _quotationActionError.value = R.string.quotation_reject_error
                }
            )
        }
    }

    private val quotationErrorJson = Json { ignoreUnknownKeys = true }

    @StringRes
    private fun quotationApprovalError(error: Throwable): Int {
        val errorCode = runCatching {
            quotationErrorJson.decodeFromString<ApiEnvelope<QuotationDto>>(error.message.orEmpty())
                .resolveErrorCode()
        }.getOrNull()
        return when (errorCode) {
            "REPAIR_APPOINTMENT_REQUIRED" -> R.string.quotation_slot_invalid
            "ONSITE_SURVEY_REQUIRED" -> R.string.quotation_survey_incomplete
            "INSPECTION_PAYMENT_UNVERIFIED" -> R.string.quotation_payment_unverified
            else -> R.string.quotation_accept_error
        }
    }

    fun cancelServiceRequest(requestId: String, reason: String? = null) {
        viewModelScope.launch {
            repository.cancelServiceRequest(requestId, reason).onFailure {
                _quotationActionError.value = R.string.quotation_cancel_request_error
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
