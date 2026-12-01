package com.tanh.homecare_mobile.feature.technician.jobs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingHistoryDto
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

data class TechJobUiState(
    val isLoading: Boolean = false,
    val isShiftOnline: Boolean = true,
    val technicianDisplayTitle: String = "Kỹ thuật viên HomeCare",
    val assignedJobs: List<BookingDto> = emptyList(),
    val inProgressJobs: List<BookingDto> = emptyList(),
    val completedJobs: List<BookingDto> = emptyList(),
    val activeJob: BookingDto? = null,
    val timeline: List<BookingHistoryDto> = emptyList(),
    val errorMessage: String? = null,
    val actionSuccessMessage: String? = null
)

class TechnicianJobViewModel(
    private val repository: TechnicianRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TechJobUiState())
    val uiState: StateFlow<TechJobUiState> = _uiState.asStateFlow()

    private var dashboardLoaded = false
    private var jobsRefresh: Job? = null

    fun ensureDashboardLoaded() {
        if (dashboardLoaded) return
        dashboardLoaded = true
        loadJobs()
        syncOnlineStatus()
    }

    fun syncOnlineStatus() {
        viewModelScope.launch {
            repository.getTechnicianProfile("me").onSuccess { profile ->
                val suffix = profile.providerName.trim().ifBlank {
                    profile.specialties.filter { it.isNotBlank() }.joinToString(", ")
                }
                val title = listOf(profile.fullName.trim(), suffix)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { "Kỹ thuật viên HomeCare" }
                _uiState.value = _uiState.value.copy(
                    isShiftOnline = profile.isOnline,
                    technicianDisplayTitle = title
                )
            }
        }
    }

    fun toggleShiftOnline() {
        val previous = _uiState.value.isShiftOnline
        val next = !previous
        _uiState.value = _uiState.value.copy(isShiftOnline = next, errorMessage = null)
        viewModelScope.launch {
            repository.updateMyOnlineStatus(next)
                .onSuccess { updated ->
                    _uiState.value = _uiState.value.copy(
                        isShiftOnline = updated.isOnline,
                        actionSuccessMessage = if (updated.isOnline) {
                            "Đã bật trạng thái Online (sẵn sàng nhận booking tức thời trong ca trực)."
                        } else {
                            "Đã chuyển sang Offline (không nhận booking tức thời; các công việc đã nhận vẫn được giữ nguyên)."
                        }
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isShiftOnline = previous,
                        errorMessage = err.message ?: "Không thể cập nhật trạng thái Online/Offline."
                    )
                }
        }
    }

    fun loadJobs() {
        if (jobsRefresh?.isActive == true) return
        jobsRefresh = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.listJobs()
            ensureActive()
            result.onSuccess { allJobs ->
                val assigned = allJobs.filter { it.status == "ASSIGNED" }
                val inProgress = allJobs.filter { it.status == "IN_PROGRESS" }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    assignedJobs = assigned,
                    inProgressJobs = inProgress,
                    completedJobs = allJobs.filter { it.status in completedStatuses }
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Không thể tải danh sách công việc."
                )
            }
        }
    }

    private val completedStatuses = setOf(
        "COMPLETED", "COMPLETED_PENDING_ACCEPTANCE", "ACCEPTED", "CUSTOMER_NO_SHOW", "CLOSED_UNRESOLVED"
    )

    fun loadJobDetail(bookingId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.getJobDetail(bookingId)
            result.onSuccess { job ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    activeJob = job
                )
                loadTimeline(bookingId)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Lỗi tải chi tiết công việc."
                )
            }
        }
    }

    fun loadTimeline(bookingId: String) {
        viewModelScope.launch {
            val result = repository.getJobTimeline(bookingId)
            result.onSuccess { list ->
                _uiState.value = _uiState.value.copy(timeline = list)
            }
        }
    }

    fun uploadEvidence(
        bookingId: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
        onUploaded: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            repository.uploadWorkEvidence(bookingId, fileName, contentType, bytes)
                .onSuccess { ev ->
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    onUploaded(ev.id)
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Tải ảnh minh chứng thất bại."
                    )
                }
        }
    }

    fun updateProgress(
        bookingId: String,
        kind: String,
        note: String?,
        extraCost: Long = 0L,
        evidenceIds: List<String> = emptyList(),
        partSource: String? = null,
        partOrderLineId: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val active = _uiState.value.activeJob
        val currentStatus = active?.status ?: "ASSIGNED"

        if (kind.equals("COMPLETED", ignoreCase = true)) {
            if (active?.hasPendingExtraCostApproval == true) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Khách hàng chưa phê duyệt chi phí phát sinh — chưa thể hoàn tất."
                )
                return
            }
            val validation = TechnicianWorkflowValidator.validateCompleteWork(currentStatus, note)
            if (!validation.isValid) {
                _uiState.value = _uiState.value.copy(errorMessage = validation.errorMessage)
                return
            }
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = when (kind.uppercase()) {
                "COMPLETED" -> repository.submitCompletionForAcceptance(
                    bookingId = bookingId,
                    workSummary = note.orEmpty(),
                    evidenceIds = evidenceIds
                )
                "WAITING_FOR_PARTS" -> repository.markWaitingForParts(
                    bookingId = bookingId,
                    reason = note.orEmpty().ifBlank { "Đang chờ linh kiện thay thế" }
                )
                "CUSTOMER_NO_SHOW" -> {
                    val evId = evidenceIds.firstOrNull()
                    if (evId.isNullOrBlank()) {
                        Result.failure(Exception("Bắt buộc đính kèm ảnh hiện trường khi báo khách vắng mặt."))
                    } else {
                        repository.reportCustomerNoShow(
                            bookingId = bookingId,
                            evidenceId = evId,
                            callLogNote = note.orEmpty().ifBlank { "Đã chờ tối thiểu 30 phút và gọi điện xác nhận" }
                        )
                    }
                }
                else -> repository.updateWorkProgress(
                    bookingId, kind, note, extraCost, evidenceIds, partSource, partOrderLineId
                )
            }
            result.onSuccess { updatedJob ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    activeJob = updatedJob,
                    actionSuccessMessage = when (kind.uppercase()) {
                        "ARRIVED" -> "Đã xác nhận đến nơi"
                        "DIAGNOSED" -> "Đã lưu kết quả khảo sát / chẩn đoán"
                        "IN_PROGRESS", "STARTED" -> "Đã bắt đầu sửa chữa"
                        "WAITING_FOR_PARTS" -> "Đã chuyển trạng thái chờ linh kiện"
                        "CUSTOMER_NO_SHOW" -> "Đã ghi nhận khách vắng mặt"
                        "COMPLETED" -> "Đã gửi nghiệm thu cho khách hàng"
                        else -> "Đã lưu ghi chú kỹ thuật"
                    }
                )
                loadJobs()
                loadTimeline(bookingId)
                onSuccess()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Cập nhật tiến độ thất bại."
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, actionSuccessMessage = null)
    }

    fun createPartsRequest(
        bookingId: String,
        partName: String,
        quantity: Int,
        partSource: String,
        unitPrice: Long? = null,
        compatibilityNote: String? = null,
        evidenceRef: String? = null
    ) {
        viewModelScope.launch {
            repository.createPartsRequest(
                bookingId,
                com.tanh.homecare_mobile.feature.technician.CreatePartsRequestInput(
                    partName = partName.trim(),
                    quantity = quantity.coerceAtLeast(1),
                    partSource = partSource,
                    unitPrice = unitPrice,
                    compatibilityNote = compatibilityNote?.trim()?.takeIf { it.isNotBlank() },
                    evidenceRef = evidenceRef?.trim()?.takeIf { it.isNotBlank() }
                )
            ).onSuccess {
                _uiState.value = _uiState.value.copy(actionSuccessMessage = "Đã ghi nhận yêu cầu linh kiện: ${it.partName}")
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(errorMessage = err.message)
            }
        }
    }

    fun refuseCustomerPartByName(
        bookingId: String,
        partName: String,
        refusalReason: String,
        evidenceRef: String? = null
    ) {
        viewModelScope.launch {
            val cleanReason = refusalReason.trim().ifBlank {
                _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập lý do từ chối linh kiện khách.")
                return@launch
            }
            val listResult = repository.listPartsRequests(bookingId)
            val existing = listResult.getOrDefault(emptyList()).firstOrNull {
                it.partSource == "CUSTOMER_SUPPLIED" &&
                    it.status != "USED" &&
                    it.status != "CANCELLED" &&
                    (partName.isBlank() || it.partName.equals(partName.trim(), ignoreCase = true))
            }
            val target = existing ?: repository.createPartsRequest(
                bookingId,
                com.tanh.homecare_mobile.feature.technician.CreatePartsRequestInput(
                    partName = partName.trim().ifBlank { "Linh kiện khách cung cấp" },
                    quantity = 1,
                    partSource = "CUSTOMER_SUPPLIED",
                    evidenceRef = evidenceRef?.trim()?.takeIf { it.isNotBlank() }
                )
            ).getOrElse { err ->
                _uiState.value = _uiState.value.copy(errorMessage = err.message)
                return@launch
            }
            repository.refuseCustomerPart(bookingId, target.id, target.version, cleanReason, evidenceRef)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(actionSuccessMessage = "Đã từ chối linh kiện khách & chuyển chờ linh kiện.")
                    loadJobDetail(bookingId)
                    loadJobs()
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(errorMessage = err.message)
                }
        }
    }

    fun recordPartsUsage(
        bookingId: String,
        partName: String,
        quantity: Int,
        partSource: String,
        unitPrice: Long? = null,
        partsWarrantyStatus: String = "UNVERIFIED",
        warrantyIssuer: String? = null,
        warrantyDurationDays: Int = 0,
        evidenceRef: String? = null
    ) {
        viewModelScope.launch {
            repository.recordPartsUsage(
                bookingId,
                com.tanh.homecare_mobile.feature.technician.RecordPartsUsageRequest(
                    partName = partName.trim(),
                    quantity = quantity.coerceAtLeast(1),
                    partSource = partSource,
                    unitPrice = unitPrice,
                    partsWarrantyStatus = partsWarrantyStatus,
                    warrantyIssuer = warrantyIssuer?.takeIf { it.isNotBlank() },
                    warrantyDurationDays = warrantyDurationDays.coerceAtLeast(0),
                    evidenceRef = evidenceRef?.trim()?.takeIf { it.isNotBlank() }
                )
            ).onSuccess {
                _uiState.value = _uiState.value.copy(actionSuccessMessage = "Đã ghi nhận sử dụng linh kiện: ${it.partName}")
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(errorMessage = err.message)
            }
        }
    }
}
