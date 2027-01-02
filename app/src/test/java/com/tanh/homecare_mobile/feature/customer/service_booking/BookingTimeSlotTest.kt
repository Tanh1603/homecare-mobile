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
}
