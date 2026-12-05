package com.tanh.homecare_mobile.feature.customer.service_booking

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

internal enum class BookingTimeSlot(val label: String) {
    NEXT_TWO_HOURS("Trong 2 giờ tới"),
    TOMORROW_MORNING("Sáng mai · 08:00–12:00"),
    TOMORROW_AFTERNOON("Chiều mai · 13:00–17:00");

    fun window(nowMillis: Long): BookingTimeWindow {
        val start = startMillis(nowMillis)
        return BookingTimeWindow(instant(start), instant(start + windowDurationMillis()))
    }

    fun appointment(nowMillis: Long, durationMinutes: Int): BookingTimeWindow {
        val start = startMillis(nowMillis)
        val duration = durationMinutes.coerceAtLeast(1)
        return BookingTimeWindow(
            instant(start),
            instant(start + TimeUnit.MINUTES.toMillis(duration.toLong()))
        )
    }

    private fun startMillis(nowMillis: Long): Long {
        if (this == NEXT_TWO_HOURS) return nowMillis
        val tomorrow = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh")).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, if (this@BookingTimeSlot == TOMORROW_MORNING) 8 else 13)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return tomorrow.timeInMillis
    }

    private fun windowDurationMillis(): Long = when (this) {
        NEXT_TWO_HOURS -> TimeUnit.HOURS.toMillis(2)
        TOMORROW_MORNING, TOMORROW_AFTERNOON -> TimeUnit.HOURS.toMillis(4)
    }

    private fun instant(millis: Long): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return format.format(millis).replace(".000Z", "Z")
    }
}

internal data class BookingTimeWindow(val start: String, val end: String)
