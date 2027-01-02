package com.tanh.homecare_mobile.feature.customer.service_booking

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

internal const val MAX_BOOKING_HORIZON_DAYS = 30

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

internal data class BookingDayOption(
    val dayOffset: Int,
    val label: String
)

internal data class BookingHourSlot(
    val startHour: Int,
    val endHour: Int,
    val label: String,
    val startMinute: Int = 0,
    val endMinute: Int = 0
)

/** 30-minute start times from 07:00 to 21:00 (29 slots) shared across FIXED and QUOTE_REQUIRED. */
internal val BOOKING_HALF_HOUR_SLOTS: List<BookingHourSlot> = buildList {
    var totalMinutes = 7 * 60
    val lastStartMinutes = 21 * 60
    while (totalMinutes <= lastStartMinutes) {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        val endTotal = totalMinutes + 30
        add(
            BookingHourSlot(
                startHour = h,
                endHour = endTotal / 60,
                label = String.format(Locale.US, "%02d:%02d", h, m),
                startMinute = m,
                endMinute = endTotal % 60
            )
        )
        totalMinutes += 30
    }
}

internal fun buildUpcomingBookingDays(nowMillis: Long, count: Int = 6): List<BookingDayOption> {
    val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    val dayFormat = SimpleDateFormat("dd/MM", Locale.US).apply { timeZone = tz }
    val dowNames = arrayOf("", "CN", "T2", "T3", "T4", "T5", "T6", "T7")
    return (0 until count).map { offset ->
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_MONTH, offset)
        }
        val label = when (offset) {
            0 -> "Hôm nay (${dayFormat.format(cal.time)})"
            1 -> "Ngày mai (${dayFormat.format(cal.time)})"
            else -> "${dowNames[cal.get(Calendar.DAY_OF_WEEK)]} · ${dayFormat.format(cal.time)}"
        }
        BookingDayOption(dayOffset = offset, label = label)
    }
}

internal fun formatCustomBookingDayLabel(nowMillis: Long, dayOffset: Int): String {
    val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    val dayFormat = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { timeZone = tz }
    val cal = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_MONTH, dayOffset)
    }
    return dayFormat.format(cal.time)
}

internal fun availableHourSlotsForDay(
    nowMillis: Long,
    dayOffset: Int,
    @Suppress("UNUSED_PARAMETER") isWindowRange: Boolean = false
): List<BookingHourSlot> {
    if (dayOffset < 0) return emptyList()
    if (dayOffset > 0) return BOOKING_HALF_HOUR_SLOTS
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh")).apply {
        timeInMillis = nowMillis
    }
    val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return BOOKING_HALF_HOUR_SLOTS.filter { it.startHour * 60 + it.startMinute > currentMinutes }
}

internal fun computeCustomBookingWindow(
    nowMillis: Long,
    dayOffset: Int,
    hourSlot: BookingHourSlot,
    isWindowRange: Boolean,
    durationMinutes: Int
): BookingTimeWindow {
    val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    val startMillis = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_MONTH, dayOffset)
        set(Calendar.HOUR_OF_DAY, hourSlot.startHour)
        set(Calendar.MINUTE, hourSlot.startMinute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    // QUOTE_REQUIRED uses a 2-hour survey window starting at the chosen 30-min slot;
    // FIXED uses exact service duration.
    val effectiveMinutes = if (isWindowRange) 120 else durationMinutes.coerceAtLeast(1)
    val endMillis = startMillis + TimeUnit.MINUTES.toMillis(effectiveMinutes.toLong())
    val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return BookingTimeWindow(
        start = format.format(startMillis).replace(".000Z", "Z"),
        end = format.format(endMillis).replace(".000Z", "Z")
    )
}

internal data class DerivedAvailabilitySlots(
    val slots: List<BookingHourSlot>,
    val nextAvailableIsoDate: String?
)

internal fun isoDateForDayOffset(nowMillis: Long, dayOffset: Int): String {
    val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    val cal = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_MONTH, dayOffset.coerceAtLeast(0))
    }
    return fmt.format(cal.time)
}

internal fun dayOffsetForIsoDate(nowMillis: Long, targetIsoDate: String): Int? {
    val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = tz
        isLenient = false
    }
    val parsedTarget = runCatching { fmt.parse(targetIsoDate.trim()) }.getOrNull() ?: return null
    val todayStart = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val targetCal = Calendar.getInstance(tz).apply {
        time = parsedTarget
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return TimeUnit.MILLISECONDS.toDays(targetCal - todayStart).toInt()
}

private val ISO_FRACTIONAL_SECONDS_RE = Regex("""\.(\d+)(?=Z|[+-])""")

/**
 * API-24-safe ISO-8601 timestamp parser (matches BookingTimeFormatter without java.time.OffsetDateTime).
 * Returns epoch milliseconds paired with whether sub-minute seconds or fractional seconds are non-zero.
 */
internal fun parseIsoTimestampWithSubMinute(value: String): Pair<Long, Boolean>? {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return null
    val fracMatch = ISO_FRACTIONAL_SECONDS_RE.find(trimmed)
    val hasNonZeroFraction = fracMatch?.groupValues?.getOrNull(1)?.any { it != '0' } == true
    val normalized = ISO_FRACTIONAL_SECONDS_RE.replace(trimmed, "")
    val parsed = runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT).apply {
            isLenient = false
        }.parse(normalized)
    }.getOrNull() ?: return null
    val epochMs = parsed.time
    val hasNonZeroSeconds = ((epochMs % 60_000L) + 60_000L) % 60_000L != 0L
    return epochMs to (hasNonZeroSeconds || hasNonZeroFraction)
}

internal fun slotsFromSuggestedWindows(
    isoDate: String,
    suggestedWindows: List<ServiceSuggestedWindowDto>,
    durationMinutes: Int,
    isWindowRange: Boolean = false
): DerivedAvailabilitySlots {
    val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
    val safeDuration = if (isWindowRange) 120 else durationMinutes.coerceAtLeast(1)
    val seenMinutes = linkedSetOf<Int>()
    val slots = mutableListOf<BookingHourSlot>()
    var nextAvailableIsoDate: String? = null

    for (win in suggestedWindows) {
        val (startMs, startHasSubMinute) = parseIsoTimestampWithSubMinute(win.startsAt) ?: continue
        val (endMs, _) = parseIsoTimestampWithSubMinute(win.endsAt) ?: continue
        if (endMs <= startMs) continue

        val startCal = Calendar.getInstance(tz).apply { timeInMillis = startMs }
        val winIsoDate = dateFmt.format(startCal.time)
        if (winIsoDate != isoDate) {
            if (
                winIsoDate > isoDate &&
                endMs - startMs >= safeDuration * 60_000L &&
                (nextAvailableIsoDate == null || winIsoDate < nextAvailableIsoDate)
            ) {
                nextAvailableIsoDate = winIsoDate
            }
            continue
        }
        val endCal = Calendar.getInstance(tz).apply { timeInMillis = endMs }
        val winStartMin = startCal.get(Calendar.HOUR_OF_DAY) * 60 +
            startCal.get(Calendar.MINUTE) +
            if (startHasSubMinute) 1 else 0
        val sameDay = dateFmt.format(endCal.time) == isoDate
        val winEndMin = if (sameDay) {
            endCal.get(Calendar.HOUR_OF_DAY) * 60 + endCal.get(Calendar.MINUTE)
        } else {
            24 * 60
        }

        var cursor = ((winStartMin + 29) / 30) * 30
        if (cursor + safeDuration > winEndMin && winStartMin + safeDuration <= winEndMin) {
            cursor = winStartMin
        }
        while (cursor + safeDuration <= winEndMin) {
            if (seenMinutes.add(cursor)) {
                val sh = cursor / 60
                val sm = cursor % 60
                val endCursor = cursor + 30
                slots.add(
                    BookingHourSlot(
                        startHour = sh,
                        endHour = endCursor / 60,
                        label = String.format(Locale.US, "%02d:%02d", sh, sm),
                        startMinute = sm,
                        endMinute = endCursor % 60
                    )
                )
            }
            cursor += 30
        }
    }

    slots.sortBy { it.startHour * 60 + it.startMinute }
    return DerivedAvailabilitySlots(slots = slots, nextAvailableIsoDate = nextAvailableIsoDate)
}
