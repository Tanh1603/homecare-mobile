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
import kotlinx.coroutines.launch

data class TechJobUiState(
    val isLoading: Boolean = false,
    val isShiftOnline: Boolean = true,
    val incomingDispatchJob: BookingDto? = BookingDto(
        id = "booking-dispatch-9045",
        serviceId = "srv-ac-emergency",
        serviceName = "Cấp cứu Máy lạnh chảy nước & mất nguồn Panasonic",
        bookingType = "EMERGENCY",
        deviceType = "AIR_CONDITIONER",
        preferredStart = "Trong vòng 30 phút (Cách bạn 1.2 km)",
        address = "Số 25 Lê Duẩn, Phường Bến Nghé, Quận 1, TP.HCM",
        notes = "Nước tràn từ máng dàn lạnh xuống sàn gỗ, khách cần xử lý gấp.",
        status = "DISPATCHED",
        allocationStatus = "PENDING_TECH_CONFIRM",
        quotedPrice = 420_000L
    ),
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

    init {
        loadJobs()
        loadCompletedHistory()
    }

    fun toggleShiftOnline() {
        val next = !_uiState.value.isShiftOnline
        _uiState.value = _uiState.value.copy(
            isShiftOnline = next,
            actionSuccessMessage = if (next) "Đã bật trạng thái Sẵn sàng nhận việc từ AI Auto-Dispatch" else "Đã chuyển sang trạng thái Tạm nghỉ"
        )
    }

    fun acceptIncomingDispatch() {
        val dispatchJob = _uiState.value.incomingDispatchJob ?: return
        viewModelScope.launch {
            val accepted = repository.acceptDispatchedJob(dispatchJob)
            _uiState.value = _uiState.value.copy(
                incomingDispatchJob = null,
                assignedJobs = listOf(accepted) + _uiState.value.assignedJobs,
                actionSuccessMessage = "Đã nhận đơn #${accepted.id.takeLast(4).uppercase()} thành công!"
            )
        }
    }

    fun rejectIncomingDispatch(reason: String) {
        _uiState.value = _uiState.value.copy(
            incomingDispatchJob = null,
            actionSuccessMessage = "Đã từ chối đơn ($reason). Hệ thống đang chuyển cho KTV tiếp theo."
        )
    }

    fun loadJobs() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.getAssignedJobs()
            result.onSuccess { allJobs ->
                val assigned = allJobs.filter { it.status == "ASSIGNED" }
                val inProgress = allJobs.filter { it.status == "IN_PROGRESS" }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    assignedJobs = assigned,
                    inProgressJobs = inProgress
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Không thể tải danh sách công việc."
                )
            }
        }
    }

    fun loadCompletedHistory() {
        viewModelScope.launch {
            val result = repository.getCompletedJobs()
            result.onSuccess { completed ->
                _uiState.value = _uiState.value.copy(completedJobs = completed)
            }
        }
    }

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

    fun updateProgress(
        bookingId: String,
        kind: String,
        note: String?,
        extraCost: Long = 0L,
        onSuccess: () -> Unit = {}
    ) {
        val currentStatus = _uiState.value.activeJob?.status ?: "ASSIGNED"

        if (kind.equals("COMPLETED", ignoreCase = true)) {
            val validation = TechnicianWorkflowValidator.validateCompleteWork(currentStatus, note)
            if (!validation.isValid) {
                _uiState.value = _uiState.value.copy(errorMessage = validation.errorMessage)
                return
            }
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.updateWorkProgress(bookingId, kind, note, extraCost)
            result.onSuccess { updatedJob ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    activeJob = updatedJob,
                    actionSuccessMessage = "Đã cập nhật bước: $kind"
                )
                loadJobs()
                loadCompletedHistory()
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
}
