package com.tanh.homecare_mobile.feature.technician.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.technician.CalendarDayDto
import com.tanh.homecare_mobile.feature.technician.CreateScheduleChangeRequestDto
import com.tanh.homecare_mobile.feature.technician.ScheduleChangeRequestDto
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal object ScheduleDateHelper {
    private val vnZone: TimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

    fun todayIso(): String = formatIso(newCalendar())

    fun currentScheduleTime(): Pair<String, String> {
        val now = newCalendar()
        val localTime = String.format(Locale.ROOT, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        return formatIso(now) to localTime
    }

    fun mondayOfWeek(isoDate: String): String {
        val cal = parseIso(isoDate)
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val diffFromMonday = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
        cal.add(Calendar.DAY_OF_MONTH, diffFromMonday)
        return formatIso(cal)
    }

    fun addDays(isoDate: String, days: Int): String {
        val cal = parseIso(isoDate)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return formatIso(cal)
    }

    fun weekDates(mondayIso: String): List<String> = (0..6).map { addDays(mondayIso, it) }

    fun dayNumber(isoDate: String): String {
        val cal = parseIso(isoDate)
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun shortDowLabel(isoDate: String): String {
        return when (parseIso(isoDate).get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "T2"
            Calendar.TUESDAY -> "T3"
            Calendar.WEDNESDAY -> "T4"
            Calendar.THURSDAY -> "T5"
            Calendar.FRIDAY -> "T6"
            Calendar.SATURDAY -> "T7"
            Calendar.SUNDAY -> "CN"
            else -> ""
        }
    }

    fun fullVietnameseDate(isoDate: String): String {
        val cal = parseIso(isoDate)
        val dowLabel = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Thứ 2"
            Calendar.TUESDAY -> "Thứ 3"
            Calendar.WEDNESDAY -> "Thứ 4"
            Calendar.THURSDAY -> "Thứ 5"
            Calendar.FRIDAY -> "Thứ 6"
            Calendar.SATURDAY -> "Thứ 7"
            Calendar.SUNDAY -> "Chủ nhật"
            else -> ""
        }
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = cal.get(Calendar.MONTH) + 1
        val y = cal.get(Calendar.YEAR)
        return String.format(Locale.US, "%s, %02d/%02d/%04d", dowLabel, d, m, y)
    }

    fun formatWeekRangeHeader(mondayIso: String): String {
        val start = parseIso(mondayIso)
        val end = parseIso(addDays(mondayIso, 6))
        return String.format(
            Locale.US,
            "%02d/%02d – %02d/%02d",
            start.get(Calendar.DAY_OF_MONTH),
            start.get(Calendar.MONTH) + 1,
            end.get(Calendar.DAY_OF_MONTH),
            end.get(Calendar.MONTH) + 1
        )
    }

    private fun newCalendar(): Calendar = Calendar.getInstance(vnZone, Locale.US)

    private fun formatIso(cal: Calendar): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = vnZone }
        return fmt.format(cal.time)
    }

    private fun parseIso(iso: String): Calendar {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = vnZone }
        val cal = newCalendar()
        val parsed = runCatching { fmt.parse(iso) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        return cal
    }
}

data class TechScheduleUiState(
    val isLoading: Boolean = false,
    val isSubmittingRequest: Boolean = false,
    val selectedDate: String = ScheduleDateHelper.todayIso(),
    val weekStartDate: String = ScheduleDateHelper.mondayOfWeek(ScheduleDateHelper.todayIso()),
    val daysByDate: Map<String, CalendarDayDto> = emptyMap(),
    val scheduleRequests: List<ScheduleChangeRequestDto> = emptyList(),
    val timezone: String = "Asia/Ho_Chi_Minh",
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val weekDates: List<String>
        get() = ScheduleDateHelper.weekDates(weekStartDate)

    val selectedDayData: CalendarDayDto?
        get() = daysByDate[selectedDate]
}

class TechnicianScheduleViewModel(
    private val repository: TechnicianRepository,
    initialTodayIso: String = ScheduleDateHelper.todayIso()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TechScheduleUiState(
            selectedDate = initialTodayIso,
            weekStartDate = ScheduleDateHelper.mondayOfWeek(initialTodayIso)
        )
    )
    val uiState: StateFlow<TechScheduleUiState> = _uiState.asStateFlow()
    private var calendarLoad: Job? = null

    fun selectDate(isoDate: String) {
        val targetMonday = ScheduleDateHelper.mondayOfWeek(isoDate)
        val weekChanged = targetMonday != _uiState.value.weekStartDate
        _uiState.value = _uiState.value.copy(
            selectedDate = isoDate,
            weekStartDate = targetMonday
        )
        if (weekChanged) {
            loadCurrentWeek()
        }
    }

    fun previousWeek() {
        val prevMonday = ScheduleDateHelper.addDays(_uiState.value.weekStartDate, -7)
        val nextSelected = ScheduleDateHelper.addDays(_uiState.value.selectedDate, -7)
        _uiState.value = _uiState.value.copy(
            weekStartDate = prevMonday,
            selectedDate = nextSelected
        )
        loadCurrentWeek()
    }

    fun nextWeek() {
        val nextMonday = ScheduleDateHelper.addDays(_uiState.value.weekStartDate, 7)
        val nextSelected = ScheduleDateHelper.addDays(_uiState.value.selectedDate, 7)
        _uiState.value = _uiState.value.copy(
            weekStartDate = nextMonday,
            selectedDate = nextSelected
        )
        loadCurrentWeek()
    }

    fun jumpToToday() {
        val today = ScheduleDateHelper.todayIso()
        val monday = ScheduleDateHelper.mondayOfWeek(today)
        _uiState.value = _uiState.value.copy(
            selectedDate = today,
            weekStartDate = monday
        )
        loadCurrentWeek()
    }

    fun loadCurrentWeek() {
        val from = _uiState.value.weekStartDate
        val to = ScheduleDateHelper.addDays(from, 6)
        calendarLoad?.cancel()
        calendarLoad = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = repository.getMyCalendar(from = from, to = to)
            ensureActive()
            result.onSuccess { cal ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    daysByDate = cal.days.associateBy { it.date },
                    timezone = cal.timezone
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Không thể tải lịch làm việc."
                )
            }
        }
    }

    fun loadMyRequests() {
        viewModelScope.launch {
            repository.getMyScheduleRequests().onSuccess { list ->
                _uiState.value = _uiState.value.copy(scheduleRequests = list)
            }
        }
    }

    fun submitScheduleRequest(
        requestType: String,
        fromDate: String,
        toDate: String?,
        startTime: String?,
        endTime: String?,
        reason: String,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmittingRequest = true, errorMessage = null)
            val result = repository.submitScheduleRequest(
                CreateScheduleChangeRequestDto(
                    requestType = requestType,
                    fromDate = fromDate,
                    toDate = toDate?.takeIf { it.isNotBlank() } ?: fromDate,
                    requestedStartTime = startTime?.takeIf { it.isNotBlank() },
                    requestedEndTime = endTime?.takeIf { it.isNotBlank() },
                    reason = reason.trim().takeIf { it.isNotBlank() }
                )
            )
            result.onSuccess { created ->
                val updated = listOf(created) + _uiState.value.scheduleRequests.filterNot { it.id == created.id }
                _uiState.value = _uiState.value.copy(
                    isSubmittingRequest = false,
                    scheduleRequests = updated,
                    successMessage = "Đã gửi. Lịch cập nhật sau khi quản lý duyệt."
                )
                onSubmitted()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isSubmittingRequest = false,
                    errorMessage = err.message ?: "Không thể gửi yêu cầu điều chỉnh lịch."
                )
            }
        }
    }

    fun cancelScheduleRequest(requestId: String) {
        viewModelScope.launch {
            repository.cancelScheduleRequest(requestId)
                .onSuccess { cancelled ->
                    val updated = _uiState.value.scheduleRequests.map {
                        if (it.id == cancelled.id) cancelled else it
                    }
                    _uiState.value = _uiState.value.copy(
                        scheduleRequests = updated,
                        successMessage = "Đã hủy yêu cầu đang chờ duyệt."
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = err.message ?: "Không thể hủy yêu cầu."
                    )
                }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}
