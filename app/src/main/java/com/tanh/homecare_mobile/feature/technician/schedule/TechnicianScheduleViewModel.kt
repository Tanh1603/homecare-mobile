package com.tanh.homecare_mobile.feature.technician.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.technician.ScheduleWindowDto
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import com.tanh.homecare_mobile.feature.technician.TechnicianWorkflowValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TechScheduleUiState(
    val isLoading: Boolean = false,
    val technicianId: String = "me",
    val schedules: List<ScheduleWindowDto> = emptyList(),
    val selectedDay: String = "T2",
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class TechnicianScheduleViewModel(
    private val repository: TechnicianRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TechScheduleUiState())
    val uiState: StateFlow<TechScheduleUiState> = _uiState.asStateFlow()

    init {
        loadSchedules("me")
    }

    fun selectDay(day: String) {
        _uiState.value = _uiState.value.copy(selectedDay = day)
    }

    fun loadSchedules(technicianId: String = _uiState.value.technicianId) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.getSchedules(technicianId)
            result.onSuccess { list ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    technicianId = technicianId,
                    schedules = list
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Không thể tải lịch làm việc."
                )
            }
        }
    }

    fun addOrUpdateSchedule(
        window: ScheduleWindowDto,
        onSuccess: () -> Unit = {}
    ) {
        if (window.startsAt >= window.endsAt) {
            _uiState.value = _uiState.value.copy(errorMessage = "Giờ bắt đầu phải trước giờ kết thúc.")
            return
        }

        val currentList = _uiState.value.schedules.toMutableList()
        val existingIndex = window.id?.let { id -> currentList.indexOfFirst { it.id == id } } ?: -1
        if (existingIndex >= 0) {
            currentList[existingIndex] = window
        } else {
            currentList.add(window)
        }

        if (TechnicianWorkflowValidator.hasScheduleOverlap(currentList)) {
            _uiState.value = _uiState.value.copy(errorMessage = "Khung giờ này bị trùng lặp với khung giờ khác đã đăng ký.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = if (window.id == null) {
                repository.createScheduleWindow(
                    technicianId = _uiState.value.technicianId,
                    startsAt = window.startsAt,
                    endsAt = window.endsAt
                )
            } else {
                repository.updateScheduleWindow(
                    technicianId = _uiState.value.technicianId,
                    windowId = window.id,
                    ifMatch = "\"v${window.version}\"",
                    window = window
                )
            }
            result.onSuccess { saved ->
                val syncedList = _uiState.value.schedules.toMutableList()
                val idx = syncedList.indexOfFirst { it.id == saved.id }
                if (idx >= 0) syncedList[idx] = saved else syncedList.add(saved)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    schedules = syncedList,
                    successMessage = "Đã lưu khung giờ làm việc thành công."
                )
                onSuccess()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Không thể lưu khung giờ làm việc."
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}
