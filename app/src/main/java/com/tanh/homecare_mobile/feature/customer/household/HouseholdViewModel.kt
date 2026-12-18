package com.tanh.homecare_mobile.feature.customer.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

data class HouseholdUiState(
    val isLoading: Boolean = false,
    val householdsError: String? = null,
    val isCreatingHousehold: Boolean = false,
    val households: List<HouseholdDto> = emptyList(),
    val selectedHousehold: HouseholdDto? = null,
    val devices: List<DeviceDto> = emptyList(),
    val isLoadingDevices: Boolean = false,
    val devicesError: String? = null,
    val allDevices: List<DeviceDto> = emptyList(),
    val isLoadingAllDevices: Boolean = false,
    val allDevicesError: String? = null,
    val isSavingDeviceDetail: Boolean = false,
    val activeDeviceId: String? = null,
    val selectedDevice: DeviceDto? = null,
    val isLoadingDeviceDetail: Boolean = false,
    val deviceDetailError: String? = null,
    val lifecycle: DeviceLifecycleDto? = null,
    val lifecycleError: String? = null,
    val compatibleParts: List<CompatiblePartRecommendationDto> = emptyList(),
    val isLoadingCompatibleParts: Boolean = false,
    val warranties: List<WarrantyDto> = emptyList(),
    val isLoadingWarranties: Boolean = false,
    val warrantiesError: String? = null,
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
    private var householdsJob: Job? = null
    private var householdsRequestSeq = 0L
    private var devicesJob: Job? = null
    private var devicesRequestSeq = 0L
    private var deviceDetailJob: Job? = null
    private var deviceDetailRequestSeq = 0L
    private var completionBookingsJob: Job? = null

    init {
        loadHouseholds()
    }

    fun loadHouseholds() {
        householdsJob?.cancel()
        val requestSeq = ++householdsRequestSeq
        _uiState.update { it.copy(isLoading = true, householdsError = null) }
        householdsJob = viewModelScope.launch {
            val res = repository.listHouseholds()
            if (requestSeq != householdsRequestSeq) return@launch
            res.fold(
                onSuccess = { list ->
                    val currentSelected = _uiState.value.selectedHousehold
                    val nextSelected = list.firstOrNull { it.id == currentSelected?.id }
                        ?: list.firstOrNull()
                    val householdChanged = currentSelected?.id != nextSelected?.id

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            householdsError = null,
                            households = list,
                            selectedHousehold = nextSelected,
                            devices = if (nextSelected == null || householdChanged) emptyList() else it.devices,
                            devicesError = if (nextSelected == null || householdChanged) null else it.devicesError
                        )
                    }

                    if (nextSelected != null) {
                        loadDevices(nextSelected.id)
                    } else {
                        devicesJob?.cancel()
                        devicesRequestSeq++
                        _uiState.update { it.copy(isLoadingDevices = false) }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            householdsError = err.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: "Không thể tải danh sách ngôi nhà."
                        )
                    }
                }
            )
        }
    }

    fun selectHousehold(household: HouseholdDto) {
        val currentId = _uiState.value.selectedHousehold?.id
        val switched = currentId != household.id
        _uiState.update {
            it.copy(
                selectedHousehold = household,
                devices = if (switched) emptyList() else it.devices,
                devicesError = null,
                isLoadingDevices = true
            )
        }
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
        devicesJob?.cancel()
        val requestSeq = ++devicesRequestSeq
        _uiState.update { it.copy(isLoadingDevices = true, devicesError = null) }
        devicesJob = viewModelScope.launch {
            val res = repository.listDevices(householdId)
            val currentHouseholdId = _uiState.value.selectedHousehold?.id
            if (requestSeq != devicesRequestSeq || (currentHouseholdId != null && currentHouseholdId != householdId)) {
                return@launch
            }
            res.fold(
                onSuccess = { devList ->
                    _uiState.update {
                        it.copy(
                            isLoadingDevices = false,
                            devices = devList,
                            devicesError = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingDevices = false,
                            devicesError = err.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: "Không thể tải danh sách thiết bị."
                        )
                    }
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
        specs: Map<String, JsonPrimitive>? = null,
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
        deviceDetailJob?.cancel()
        val requestSeq = ++deviceDetailRequestSeq
        val isSameDevice = _uiState.value.activeDeviceId == deviceId &&
            _uiState.value.selectedDevice?.id == deviceId

        if (!isSameDevice) {
            completionBookingsJob?.cancel()
        }

        _uiState.update { state ->
            val base = if (isSameDevice) {
                state
            } else {
                state.copy(
                    selectedDevice = null,
                    lifecycle = null,
                    lifecycleError = null,
                    warranties = emptyList(),
                    warrantiesError = null,
                    careRecords = emptyList(),
                    careHistoryError = null,
                    maintenanceSchedules = emptyList(),
                    maintenanceSchedulesError = null,
                    compatibleParts = emptyList(),
                    isLoadingCompatibleParts = false,
                    completionBookings = emptyList(),
                    completionBookingsError = null
                )
            }
            base.copy(
                activeDeviceId = deviceId,
                isLoadingDeviceDetail = true,
                deviceDetailError = null,
                isLoadingWarranties = true,
                warrantiesError = null,
                isLoadingCareHistory = true,
                careHistoryError = null,
                isLoadingMaintenanceSchedules = true,
                maintenanceSchedulesError = null
            )
        }

        deviceDetailJob = viewModelScope.launch {
            val devRes = repository.getDevice(deviceId)
            if (requestSeq != deviceDetailRequestSeq || _uiState.value.activeDeviceId != deviceId) {
                return@launch
            }

            if (devRes.isFailure) {
                val errMsg = devRes.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                    ?: "Không thể tải thông tin thiết bị."
                _uiState.update { state ->
                    if (requestSeq != deviceDetailRequestSeq || state.activeDeviceId != deviceId) {
                        state
                    } else {
                        state.copy(
                            isLoadingDeviceDetail = false,
                            deviceDetailError = errMsg,
                            isLoadingWarranties = false,
                            isLoadingCareHistory = false,
                            isLoadingMaintenanceSchedules = false,
                            isLoadingCompatibleParts = false
                        )
                    }
                }
                return@launch
            }

            val dev = devRes.getOrThrow()
            _uiState.update { state ->
                if (requestSeq != deviceDetailRequestSeq || state.activeDeviceId != deviceId) {
                    state
                } else {
                    state.copy(
                        selectedDevice = dev,
                        devices = state.devices.map { if (it.id == dev.id) dev else it },
                        isLoadingDeviceDetail = false,
                        deviceDetailError = null,
                        isLoadingCompatibleParts = commerceRepository != null
                    )
                }
            }

            coroutineScope {
                val wDeferred = async { repository.getDeviceWarranties(deviceId) }
                val crDeferred = async { repository.getDeviceCareRecords(deviceId) }
                val msDeferred = async { repository.getDeviceMaintenanceSchedules(deviceId) }
                val lcDeferred = async { repository.getDeviceLifecycle(deviceId) }
                val partsDeferred = if (commerceRepository != null) {
                    async { fetchCompatibleParts(dev) }
                } else {
                    null
                }

                val wRes = wDeferred.await()
                val crRes = crDeferred.await()
                val msRes = msDeferred.await()
                val lifecycleRes = lcDeferred.await()
                val partsRes = partsDeferred?.await()

                if (requestSeq != deviceDetailRequestSeq || _uiState.value.activeDeviceId != deviceId) {
                    return@coroutineScope
                }

                _uiState.update { state ->
                    if (requestSeq != deviceDetailRequestSeq || state.activeDeviceId != deviceId) {
                        state
                    } else {
                        val sameResolvedDevice = state.selectedDevice?.id == deviceId
                        state.copy(
                            lifecycle = lifecycleRes.getOrElse { if (sameResolvedDevice) state.lifecycle else null },
                            lifecycleError = lifecycleRes.exceptionOrNull()?.message?.takeIf { it.isNotBlank() },
                            isLoadingWarranties = false,
                            warranties = wRes.getOrElse { if (sameResolvedDevice) state.warranties else emptyList() },
                            warrantiesError = wRes.exceptionOrNull()?.let { err ->
                                err.message?.takeIf { it.isNotBlank() } ?: "Không thể tải thông tin bảo hành."
                            },
                            isLoadingCareHistory = false,
                            careRecords = crRes.getOrElse { if (sameResolvedDevice) state.careRecords else emptyList() },
                            careHistoryError = crRes.exceptionOrNull()?.let { err ->
                                err.message?.takeIf { it.isNotBlank() } ?: "Không thể tải lịch sử chăm sóc."
                            },
                            isLoadingMaintenanceSchedules = false,
                            maintenanceSchedules = msRes.getOrElse { if (sameResolvedDevice) state.maintenanceSchedules else emptyList() },
                            maintenanceSchedulesError = msRes.exceptionOrNull()?.let { err ->
                                err.message?.takeIf { it.isNotBlank() } ?: "Không thể tải lịch bảo dưỡng."
                            },
                            compatibleParts = partsRes ?: if (sameResolvedDevice) state.compatibleParts else emptyList(),
                            isLoadingCompatibleParts = false
                        )
                    }
                }
            }
        }
    }

    private suspend fun fetchCompatibleParts(device: DeviceDto): List<CompatiblePartRecommendationDto> {
        val repo = commerceRepository ?: return emptyList()
        val products = try {
            repo.getProducts(page = 1, size = 20).getOrDefault(emptyList())
                .filter { it.productType == "SMALL_PART" || it.productType == "SUPPLY" }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        return products.mapNotNull { product ->
            val compat = try {
                repo.getPartCompatibility(
                    partProductId = product.id,
                    deviceType = device.deviceType,
                    deviceBrand = device.brand,
                    deviceModel = device.model.orEmpty()
                ).getOrNull()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            } ?: return@mapNotNull null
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
    }

    fun loadCompletionBookingsForDevice(deviceId: String) {
        val repo = bookingRepository
        if (repo == null) {
            _uiState.update { it.copy(completionBookingsError = "Không thể tải danh sách booking.") }
            return
        }
        completionBookingsJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingCompletionBookings = true,
                completionBookingsError = null,
                completionBookings = emptyList()
            )
        }
        completionBookingsJob = viewModelScope.launch {
            repo.listBookings().fold(
                onSuccess = { bookings ->
                    _uiState.update { state ->
                        if (state.activeDeviceId != null && state.activeDeviceId != deviceId) {
                            state
                        } else {
                            state.copy(
                                isLoadingCompletionBookings = false,
                                completionBookings = bookings.filter { booking ->
                                    booking.deviceId == deviceId
                                        && !booking.status.equals("CANCELLED", ignoreCase = true)
                                }
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        if (state.activeDeviceId != null && state.activeDeviceId != deviceId) {
                            state
                        } else {
                            state.copy(
                                isLoadingCompletionBookings = false,
                                completionBookingsError = error.message?.takeIf { it.isNotBlank() }
                                    ?: "Không thể tải danh sách Booking."
                            )
                        }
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
