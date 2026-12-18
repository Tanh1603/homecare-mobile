package com.tanh.homecare_mobile.feature.customer.service_booking

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tanh.homecare_mobile.R
import com.tanh.homecare_mobile.ui.components.HcFormBottomSheet
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val VietnamTimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

@Composable
internal fun RepairAppointmentSheet(
    minimumRepairTime: Long?,
    initialWindow: BookingTimeWindow?,
    onDismiss: () -> Unit,
    onSelect: (BookingTimeWindow) -> Unit
) {
    val context = LocalContext.current
    val initialStart = parseQuotationInstant(initialWindow?.start)
    val initialEnd = parseQuotationInstant(initialWindow?.end)
    var day by rememberSaveable { mutableStateOf(initialStart) }
    var startMinutes by rememberSaveable { mutableStateOf(initialStart?.let(::minutesInDay)) }
    var endMinutes by rememberSaveable { mutableStateOf(initialEnd?.let(::minutesInDay)) }
    val selectedDay = day
    val start = selectedDay?.let { date -> startMinutes?.let { appointmentInstant(date, it) } }
    val end = selectedDay?.let { date -> endMinutes?.let { appointmentInstant(date, it) } }
    val now = System.currentTimeMillis()
    val earliest = maxOf(now, minimumRepairTime ?: now)
    val window = if (start != null && end != null && start > now && start >= earliest && end > start) {
        BookingTimeWindow(isoTime(start), isoTime(end))
    } else null

    HcFormBottomSheet(
        title = stringResource(R.string.quotation_choose_slot),
        confirmLabel = stringResource(R.string.quotation_save_slot),
        confirmEnabled = window != null,
        onDismiss = onDismiss,
        onConfirm = { window?.let(onSelect) }
    ) {
        if (minimumRepairTime != null && minimumRepairTime > now) {
            Text(
                stringResource(
                    R.string.quotation_slot_after_survey,
                    formatVietnamTime(minimumRepairTime, "dd/MM/yyyy HH:mm")
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }
        OutlinedButton(
            onClick = {
                val initialDate = vietnamCalendar(selectedDay ?: earliest)
                DatePickerDialog(
                    context,
                    { _, year, month, date ->
                        day = vietnamCalendar(0).apply {
                            clear()
                            set(year, month, date)
                        }.timeInMillis
                    },
                    initialDate.get(Calendar.YEAR),
                    initialDate.get(Calendar.MONTH),
                    initialDate.get(Calendar.DAY_OF_MONTH)
                ).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(selectedDay?.let { formatVietnamTime(it, "dd/MM/yyyy") } ?: stringResource(R.string.quotation_choose_date))
        }
        AppointmentTimeButton(startMinutes, R.string.quotation_start_time) { startMinutes = it }
        AppointmentTimeButton(endMinutes, R.string.quotation_end_time) { endMinutes = it }
        if (start != null && end != null && window == null) {
            val message = when {
                end <= start -> stringResource(R.string.quotation_slot_order)
                start <= now -> stringResource(R.string.quotation_slot_future)
                else -> stringResource(R.string.quotation_slot_overlaps_survey)
            }
            Text(message, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun AppointmentTimeButton(minutes: Int?, label: Int, onSelected: (Int) -> Unit) {
    val context = LocalContext.current
    val labelText = stringResource(label)
    OutlinedButton(
        onClick = {
            val initialMinutes = minutes ?: minutesInDay(System.currentTimeMillis())
            TimePickerDialog(
                context,
                { _, hour, minute -> onSelected(hour * 60 + minute) },
                initialMinutes / 60,
                initialMinutes % 60,
                true
            ).show()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (minutes == null) labelText else stringResource(
            R.string.quotation_time_value,
            labelText,
            String.format(Locale.forLanguageTag("vi-VN"), "%02d:%02d", minutes / 60, minutes % 60)
        ))
    }
}

private fun vietnamCalendar(millis: Long) =
    Calendar.getInstance(VietnamTimeZone).apply { timeInMillis = millis }

private fun minutesInDay(millis: Long) =
    vietnamCalendar(millis).run { get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE) }

private fun appointmentInstant(day: Long, minutes: Int) = vietnamCalendar(day).apply {
    set(Calendar.HOUR_OF_DAY, minutes / 60)
    set(Calendar.MINUTE, minutes % 60)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun isoTime(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(millis))

internal fun parseQuotationInstant(value: String?): Long? {
    if (value.isNullOrBlank()) return null
    val withoutFraction = value.replace(Regex("\\.\\d+(?=Z|[+-])"), "")
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(withoutFraction)?.time
    }.getOrNull()
}

internal fun formatVietnamTime(millis: Long, pattern: String): String =
    SimpleDateFormat(pattern, Locale.forLanguageTag("vi-VN")).apply { timeZone = VietnamTimeZone }.format(Date(millis))
