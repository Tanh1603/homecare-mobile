package com.tanh.homecare_mobile.feature.customer.activity

import com.tanh.homecare_mobile.core.format.formatLocalBookingTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookingTimePresentationTest {
    @Test
    fun displaysVietnamTimeAcrossMidnight() {
        assertEquals("01:30 · 01/12/2026", formatLocalBookingTime("2026-11-30T18:30:00.123456Z"))
        assertEquals("01:30 · 01/12/2026", formatLocalBookingTime("2026-12-01T01:30:00+07:00"))
    }

    @Test
    fun hidesInvalidTimestamp() {
        assertNull(formatLocalBookingTime("INVALID"))
    }
}
