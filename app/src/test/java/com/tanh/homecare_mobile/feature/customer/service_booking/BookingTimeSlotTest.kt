package com.tanh.homecare_mobile.feature.customer.service_booking

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class BookingTimeSlotTest {
    @Test
    fun fixedBookingAppointmentUsesOfferingDuration() {
        val start = Instant.parse("2026-12-05T01:00:00Z")

        val appointment = BookingTimeSlot.TOMORROW_MORNING.appointment(
            Instant.parse("2026-12-04T10:00:00Z").toEpochMilli(),
            60
        )

        assertEquals(start, Instant.parse(appointment.start))
        assertEquals(Duration.ofMinutes(60), Duration.between(
            Instant.parse(appointment.start), Instant.parse(appointment.end)
        ))
    }

    @Test
    fun fixedBookingUses30MinStartStepsAndExactDurationWithoutTwoHourHardcode() {
        val nowMillis = Instant.parse("2026-12-04T02:10:00Z").toEpochMilli() // 09:10 VN
        val todaySlots = availableHourSlotsForDay(nowMillis, dayOffset = 0, isWindowRange = false)
        assertEquals(9, todaySlots.first().startHour)
        assertEquals(30, todaySlots.first().startMinute) // Next valid slot is 09:30 VN

        val custom90 = computeCustomBookingWindow(
            nowMillis = nowMillis,
            dayOffset = 0,
            hourSlot = todaySlots.first(),
            isWindowRange = false,
            durationMinutes = 90
        )
        assertEquals(Instant.parse("2026-12-04T02:30:00Z"), Instant.parse(custom90.start))
        assertEquals(Duration.ofMinutes(90), Duration.between(
            Instant.parse(custom90.start), Instant.parse(custom90.end)
        ))
    }

    @Test
    fun quoteBookingSupports30DayHorizonAndTwoHourSurveyWindowFromHalfHourSlot() {
        val nowMillis = Instant.parse("2026-12-04T02:10:00Z").toEpochMilli() // 09:10 VN
        val futureSlots = availableHourSlotsForDay(nowMillis, dayOffset = 20, isWindowRange = true)
        assertEquals(29, futureSlots.size)
        assertEquals("07:00", futureSlots.first().label)
        assertEquals("21:00", futureSlots.last().label)

        val slot = futureSlots.first { it.label == "15:30" }
        val surveyWindow = computeCustomBookingWindow(
            nowMillis = nowMillis,
            dayOffset = 20,
            hourSlot = slot,
            isWindowRange = true,
            durationMinutes = 60
        )
        assertEquals(Instant.parse("2026-12-24T08:30:00Z"), Instant.parse(surveyWindow.start))
        assertEquals(Duration.ofMinutes(120), Duration.between(
            Instant.parse(surveyWindow.start), Instant.parse(surveyWindow.end)
        ))
    }

    @Test
    fun derivesConcreteBookableSlotsFromBackendSuggestedWindowsAndNextDayLookahead() {
        val derived = slotsFromSuggestedWindows(
            isoDate = "2027-01-03",
            suggestedWindows = listOf(
                ServiceSuggestedWindowDto("2027-01-03T08:30:00+07:00", "2027-01-03T10:30:00+07:00"),
                ServiceSuggestedWindowDto("2027-01-03T14:00:00+07:00", "2027-01-03T15:00:00+07:00")
            ),
            durationMinutes = 60
        )
        assertEquals(null, derived.nextAvailableIsoDate)
        assertEquals(listOf("08:30", "09:00", "09:30", "14:00"), derived.slots.map { it.label })

        val nextDay = slotsFromSuggestedWindows(
            isoDate = "2027-01-03",
            suggestedWindows = listOf(
                ServiceSuggestedWindowDto("2027-01-04T08:30:00+07:00", "2027-01-04T11:30:00+07:00")
            ),
            durationMinutes = 60
        )
        assertEquals(emptyList<BookingHourSlot>(), nextDay.slots)
        assertEquals("2027-01-04", nextDay.nextAvailableIsoDate)
    }

    @Test
    fun enforcesExactTwoHourSurveyWindowForQuoteRequiredRegardlessOfDuration() {
        val windows = listOf(
            ServiceSuggestedWindowDto("2027-01-03T08:00:00+07:00", "2027-01-03T10:30:00+07:00")
        )
        // QUOTE_REQUIRED always submits a 120-minute window regardless of offering duration (60 or 180)
        assertEquals(
            listOf("08:00", "08:30"),
            slotsFromSuggestedWindows("2027-01-03", windows, durationMinutes = 60, isWindowRange = true)
                .slots.map { it.label }
        )
        assertEquals(
            listOf("08:00", "08:30"),
            slotsFromSuggestedWindows("2027-01-03", windows, durationMinutes = 180, isWindowRange = true)
                .slots.map { it.label }
        )
    }

    @Test
    fun parsesUtcAndFractionalTimestampsCeilingRoundsSubMinuteAndHandlesMidnightEnd() {
        // 2027-01-03T08:00:15.250Z == 2027-01-03 15:00:15.250 ICT -> rounds UP to 15:30, NOT 15:00
        val utcSubMin = slotsFromSuggestedWindows(
            isoDate = "2027-01-03",
            suggestedWindows = listOf(
                ServiceSuggestedWindowDto("2027-01-03T08:00:15.250Z", "2027-01-03T10:00:00Z")
            ),
            durationMinutes = 60
        )
        assertEquals(listOf("15:30", "16:00"), utcSubMin.slots.map { it.label })

        // Fractional seconds alone (08:00:00.500+07:00) also rounds up past 08:00 to 08:30
        val fracOnly = slotsFromSuggestedWindows(
            isoDate = "2027-01-03",
            suggestedWindows = listOf(
                ServiceSuggestedWindowDto("2027-01-03T08:00:00.500+07:00", "2027-01-03T10:00:00+07:00")
            ),
            durationMinutes = 60
        )
        assertEquals(listOf("08:30", "09:00"), fracOnly.slots.map { it.label })

        // Window ending at midnight next day (22:00..24:00 ICT)
        val midnightEnd = slotsFromSuggestedWindows(
            isoDate = "2027-01-03",
            suggestedWindows = listOf(
                ServiceSuggestedWindowDto("2027-01-03T22:00:00+07:00", "2027-01-04T00:00:00+07:00")
            ),
            durationMinutes = 60
        )
        assertEquals(listOf("22:00", "22:30", "23:00"), midnightEnd.slots.map { it.label })
    }

    @Test
    fun convertsDayOffsetAndIsoDateRoundTripInVietnamTimezone() {
        val nowMillis = Instant.parse("2027-01-02T16:30:00Z").toEpochMilli() // 2027-01-02 23:30 ICT
        assertEquals("2027-01-02", isoDateForDayOffset(nowMillis, 0))
        assertEquals("2027-01-03", isoDateForDayOffset(nowMillis, 1))
        assertEquals(0, dayOffsetForIsoDate(nowMillis, "2027-01-02"))
        assertEquals(1, dayOffsetForIsoDate(nowMillis, "2027-01-03"))
        assertEquals(null, dayOffsetForIsoDate(nowMillis, "invalid-date"))
    }
}
