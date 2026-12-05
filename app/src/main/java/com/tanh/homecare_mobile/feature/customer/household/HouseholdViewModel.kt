package com.tanh.homecare_mobile.feature.customer.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HouseholdUiState(
    val isLoading: Boolean = false,
    val isCreatingHousehold: Boolean = false,
    val households: List<HouseholdDto> = emptyList(),
    val selectedHousehold: HouseholdDto? = null,
    val devices: List<DeviceDto> = emptyList(),
    val allDevices: List<DeviceDto> = emptyList(),
    val isLoadingAllDevices: Boolean = false,
    val allDevicesError: String? = null,
    val isSavingDeviceDetail: Boolean = false,
    val selectedDevice: DeviceDto? = null,
    val lifecycle: DeviceLifecycleDto? = null,
    val compatibleParts: List<CompatiblePartRecommendationDto> = emptyList(),
    val isLoadingCompatibleParts: Boolean = false,
    val warranties: List<WarrantyDto> = emptyList(),
    val careRecords: List<CareRecordDto> = emptyList(),
    val isLoadingCareHistory: Boolean = false,
    val careHistoryError: String? = null,
    val maintenanceSchedules: List<MaintenanceScheduleDto> = emptyList(),
    val isLoadingMaintenanceSchedules: Boolean = false,
    val maintenanceSchedulesError: String? = null,
    val completionBookings: List<BookingDto> = emptyList(),
    val isLoadingCompletionBookings: Boolean = false,
    val completionBookingsError: String? = null,
    val isCompletingMaintenance: Boolean = false,
    val addresses: List<UserAddressDto> = emptyList(),
    val provinces: List<LocationDto> = emptyList(),
    val wards: List<LocationDto> = emptyList(),
    val isLoadingProvinces: Boolean = false,
    val isLoadingWards: Boolean = false,
    val provincesError: String? = null,
    val wardsError: String? = null,
    val isLoadingAddresses: Boolean = false,
    val isSavingAddress: Boolean = false,
    val errorMessage: String? = null
)

class HouseholdViewModel(
    private val repository: HouseholdRepository,
    private val commerceRepository: CommerceRepository? = null,
    private val bookingRepository: BookingRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(HouseholdUiState(isLoading = true))
    val uiState: StateFlow<HouseholdUiState> = _uiState.asStateFlow()

    private val wardsCache = mutableMapOf<String, List<LocationDto>>()
    private var wardsLoadJob: Job? = null

    init {
        loadHouseholds()
    }

    fun loadHouseholds() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val res = repository.listHouseholds()
            res.fold(
                onSuccess = { list ->
                    val currentSelected = _uiState.value.selectedHousehold
                    val nextSelected = list.firstOrNull { it.id == currentSelected?.id }
                        ?: list.firstOrNull()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            households = list,
                            selectedHousehold = nextSelected
                        )
                    }

                    if (nextSelected != null) {
                        loadDevices(nextSelected.id)
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun selectHousehold(household: HouseholdDto) {
        _uiState.update { it.copy(selectedHousehold = household) }
        loadDevices(household.id)
    }

    fun createHousehold(
        name: String,
        address: String? = null,
        defaultServiceAddressId: String? = null,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        _uiState.update { it.copy(isCreatingHousehold = true, errorMessage = null) }
        viewModelScope.launch {
            val res = repository.createHousehold(
                name = name,
                address = address,
                defaultServiceAddressId = defaultServiceAddressId
            )
            res.fold(
                onSuccess = { newHome ->
                    _uiState.update { it.copy(isCreatingHousehold = false) }
                    loadHouseholds()
                    onComplete()
                },
                onFailure = { err ->
                    val msg = err.message ?: "Không thể tạo ngôi nhà"
                    _uiState.update { it.copy(isCreatingHousehold = false, errorMessage = msg) }
                    onError(msg)
                }
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun loadDevices(householdId: String) {
        viewModelScope.launch {
            val res = repository.listDevices(householdId)
            res.fold(
                onSuccess = { devList ->
                    _uiState.update { it.copy(devices = devList) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun loadAllOwnerDevices() {
        _uiState.update { it.copy(isLoadingAllDevices = true, allDevicesError = null) }
        viewModelScope.launch {
            repository.listDevices(householdId = null).fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(isLoadingAllDevices = false, allDevices = list, allDevicesError = null)
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingAllDevices = false,
                            allDevicesError = err.message ?: "Không thể tải thiết bị."
                        )
                    }
                }
            )
        }
    }

    fun updateDevice(
        deviceId: String,
        request: UpdateDeviceRequest,
        onSuccess: () -> Unit = {}
    ) {
        _uiState.update { it.copy(isSavingDeviceDetail = true, errorMessage = null) }
        viewModelScope.launch {
            repository.updateDevice(deviceId, request).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(isSavingDeviceDetail = false, selectedDevice = updated) }
                    _uiState.value.selectedHousehold?.let { loadDevices(it.id) }
                    loadDeviceDetail(deviceId)
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSavingDeviceDetail = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun createManualCareRecord(
        deviceId: String,
        kind: String,
        title: String,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        _uiState.update { it.copy(isSavingDeviceDetail = true, errorMessage = null) }
        viewModelScope.launch {
            repository.createCareRecord(
                deviceId = deviceId,
                request = CreateCareRecordRequest(
                    kind = kind,
                    title = title.trim(),
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSavingDeviceDetail = false) }
                    loadDeviceDetail(deviceId)
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSavingDeviceDetail = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun saveMaintenanceSchedule(
        deviceId: String,
        existingScheduleId: String?,
        title: String,
        cadenceMonths: Int,
        dueOn: String?,
        reminderLeadTimeDays: Int = 7,
        onSuccess: () -> Unit = {}
    ) {
        _uiState.update { it.copy(isSavingDeviceDetail = true, errorMessage = null) }
        viewModelScope.launch {
            val result = if (existingScheduleId.isNullOrBlank()) {
                repository.createMaintenanceSchedule(
                    deviceId = deviceId,
                    request = CreateMaintenanceScheduleRequest(
                        title = title.trim(),
                        cadenceMonths = cadenceMonths,
                        dueOn = dueOn?.trim().orEmpty(),
                        reminderLeadTimeDays = reminderLeadTimeDays
                    )
                )
            } else {
                repository.updateMaintenanceSchedule(
                    deviceId = deviceId,
                    scheduleId = existingScheduleId,
                    request = UpdateMaintenanceScheduleRequest(
                        title = title.trim(),
                        cadenceMonths = cadenceMonths,
                        dueOn = dueOn?.trim()?.takeIf { it.isNotEmpty() },
                        reminderLeadTimeDays = reminderLeadTimeDays
                    )
                )
            }
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSavingDeviceDetail = false) }
                    loadDeviceDetail(deviceId)
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSavingDeviceDetail = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun createDevice(
        householdId: String,
        name: String,
        deviceType: String,
        brand: String,
        model: String?,
        serialNumber: String?,
        purchaseDate: String?,
        specs: Map<String, kotlinx.serialization.json.JsonPrimitive>? = null,
        onSuccess: (DeviceDto) -> Unit = {}
    ) {
        viewModelScope.launch {
            val req = CreateDeviceRequest(
                householdId = householdId,
                name = name,
                deviceType = deviceType,
                brand = brand,
                model = model?.takeIf { it.isNotBlank() },
                serialNumber = serialNumber,
                purchaseDate = purchaseDate,
                specs = specs?.takeIf { it.isNotEmpty() }
            )
            val res = repository.createDevice(req)
            res.fold(
                onSuccess = { created ->
                    loadDevices(householdId)
                    onSuccess(created)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun removeDevice(
        deviceId: String,
        onRemoved: (outcome: String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.removeDevice(deviceId).fold(
                onSuccess = { res ->
                    _uiState.value.selectedHousehold?.let { loadDevices(it.id) }
                    if (res.outcome.equals("ARCHIVED", ignoreCase = true) && res.device != null) {
                        _uiState.update { it.copy(selectedDevice = res.device) }
                    }
                    onRemoved(res.outcome)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun skipMaintenanceSchedule(deviceId: String, scheduleId: String) {
        viewModelScope.launch {
            repository.skipMaintenanceSchedule(deviceId, scheduleId)
                .onSuccess { loadDeviceDetail(deviceId) }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
        }
    }

    fun toggleMaintenanceReminder(deviceId: String, scheduleId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateMaintenanceSchedule(
                deviceId = deviceId,
                scheduleId = scheduleId,
                request = UpdateMaintenanceScheduleRequest(reminderEnabled = enabled)
            ).onSuccess {
                loadDeviceDetail(deviceId)
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    fun loadDeviceDetail(deviceId: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isLoadingCareHistory = true,
                    isLoadingMaintenanceSchedules = true,
                    careHistoryError = null,
                    maintenanceSchedulesError = null
                )
            }
            val devRes = repository.getDevice(deviceId)
            val dev = devRes.getOrNull()

            val wRes = repository.getDeviceWarranties(deviceId)
            val crRes = repository.getDeviceCareRecords(deviceId)
            val msRes = repository.getDeviceMaintenanceSchedules(deviceId)
            val lifecycleRes = repository.getDeviceLifecycle(deviceId)

            _uiState.update { state ->
                state.copy(
                    selectedDevice = dev,
                    lifecycle = lifecycleRes.getOrNull(),
                    warranties = wRes.getOrDefault(emptyList()),
                    isLoadingCareHistory = false,
                    careRecords = crRes.getOrElse { state.careRecords },
                    careHistoryError = crRes.exceptionOrNull()?.message,
                    isLoadingMaintenanceSchedules = false,
                    maintenanceSchedules = msRes.getOrElse { state.maintenanceSchedules },
                    maintenanceSchedulesError = msRes.exceptionOrNull()?.message
                )
            }

            if (dev != null && commerceRepository != null) {
                loadCompatibleParts(dev)
            } else {
                _uiState.update { it.copy(compatibleParts = emptyList(), isLoadingCompatibleParts = false) }
            }
        }
    }

    private suspend fun loadCompatibleParts(device: DeviceDto) {
        val repo = commerceRepository ?: return
        _uiState.update { it.copy(isLoadingCompatibleParts = true) }
        val products = repo.getProducts(page = 1, size = 20).getOrDefault(emptyList())
            .filter { it.productType == "SMALL_PART" || it.productType == "SUPPLY" }
        val resolved = products.mapNotNull { product ->
            val compat = repo.getPartCompatibility(
                partProductId = product.id,
                deviceType = device.deviceType,
                deviceBrand = device.brand,
                deviceModel = device.model.orEmpty()
            ).getOrNull() ?: return@mapNotNull null
            CompatiblePartRecommendationDto(
                product = product,
                compatibilityStatus = compat.status,
                source = compat.source
            )
        }.sortedBy {
            when (it.compatibilityStatus) {
                "VERIFIED_COMPATIBLE" -> 0
                "UNKNOWN" -> 1
                else -> 2
            }
        }
        _uiState.update {
            it.copy(
                compatibleParts = resolved,
                isLoadingCompatibleParts = false
            )
        }
    }

    fun loadCompletionBookingsForDevice(deviceId: String) {
        val repo = bookingRepository
        if (repo == null) {
            _uiState.update { it.copy(completionBookingsError = "Không thể tải danh sách booking.") }
            return
        }
        _uiState.update {
            it.copy(
                isLoadingCompletionBookings = true,
                completionBookingsError = null,
                completionBookings = emptyList()
            )
        }
        viewModelScope.launch {
            repo.listBookings().fold(
                onSuccess = { bookings ->
                    _uiState.update {
                        it.copy(
                            isLoadingCompletionBookings = false,
                            completionBookings = bookings.filter { booking ->
                                booking.deviceId == deviceId
                                    && !booking.status.equals("CANCELLED", ignoreCase = true)
                            }
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isLoadingCompletionBookings = false, completionBookingsError = error.message)
                    }
                }
            )
        }
    }

    fun completeMaintenanceSchedule(
        deviceId: String,
        scheduleId: String,
        occurrenceDueOn: String,
        mode: String,
        bookingId: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isCompletingMaintenance) return
        _uiState.update { it.copy(isCompletingMaintenance = true, errorMessage = null) }
        viewModelScope.launch {
            repository.completeMaintenanceSchedule(
                scheduleId,
                CompleteMaintenanceScheduleRequest(
                    mode = mode,
                    confirmed = mode == "SELF_REPORTED",
                    bookingId = bookingId,
                    occurrenceDueOn = occurrenceDueOn
                )
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isCompletingMaintenance = false) }
                    loadDeviceDetail(deviceId)
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isCompletingMaintenance = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun clearCareHistoryError() {
        _uiState.update { it.copy(careHistoryError = null) }
    }

    fun clearMaintenanceSchedulesError() {
        _uiState.update { it.copy(maintenanceSchedulesError = null) }
    }

    fun clearCompletionError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun loadAddresses() {
        _uiState.update { it.copy(isLoadingAddresses = true, errorMessage = null) }
        viewModelScope.launch {
            repository.listAddresses().fold(
                onSuccess = { list ->
                    _uiState.update { it.copy(isLoadingAddresses = false, addresses = list) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoadingAddresses = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun loadProvinces(query: String? = null, forceRefresh: Boolean = false) {
        if (!forceRefresh && query == null && _uiState.value.provinces.isNotEmpty()) return
        _uiState.update { it.copy(isLoadingProvinces = true, provincesError = null) }
        viewModelScope.launch {
            repository.listProvinces(query).fold(
                onSuccess = { list ->
                    _uiState.update { it.copy(isLoadingProvinces = false, provinces = list, provincesError = null) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingProvinces = false,
                            provincesError = err.message ?: "Không thể tải danh sách Tỉnh/Thành phố"
                        )
                    }
                }
            )
        }
    }

    fun loadWards(provinceCode: String, query: String? = null, forceRefresh: Boolean = false) {
        wardsLoadJob?.cancel()
        if (!forceRefresh && query == null) {
            wardsCache[provinceCode]?.let { cached ->
                _uiState.update { it.copy(isLoadingWards = false, wards = cached, wardsError = null) }
                return
            }
        }
        _uiState.update { it.copy(isLoadingWards = true, wards = emptyList(), wardsError = null) }
        wardsLoadJob = viewModelScope.launch {
            repository.listWards(provinceCode, query).fold(
                onSuccess = { list ->
                    if (query == null) {
                        wardsCache[provinceCode] = list
                    }
                    _uiState.update { it.copy(isLoadingWards = false, wards = list, wardsError = null) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingWards = false,
                            wards = emptyList(),
                            wardsError = err.message ?: "Không thể tải danh sách Phường/Xã"
                        )
                    }
                }
            )
        }
    }

    fun createAddress(
        request: CreateUserAddressRequest,
        onSuccess: (UserAddressDto) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        _uiState.update { it.copy(isSavingAddress = true, errorMessage = null) }
        viewModelScope.launch {
            repository.createAddress(request).fold(
                onSuccess = { created ->
                    _uiState.update { it.copy(isSavingAddress = false) }
                    loadAddresses()
                    onSuccess(created)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Không thể lưu địa chỉ"
                    _uiState.update { it.copy(isSavingAddress = false, errorMessage = msg) }
                    onError(msg)
                }
            )
        }
    }

    fun setDefaultAddress(addressId: String) {
        viewModelScope.launch {
            repository.setDefaultAddress(addressId)
                .onSuccess { loadAddresses() }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(addressId)
                .onSuccess {
                    loadAddresses()
                    loadHouseholds()
                }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
        }
    }

    fun assignHouseholdServiceAddress(
        householdId: String,
        addressId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.assignHouseholdServiceAddress(householdId, addressId)
                .onSuccess {
                    loadHouseholds()
                    onSuccess()
                }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
        }
    }
}
