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
}
