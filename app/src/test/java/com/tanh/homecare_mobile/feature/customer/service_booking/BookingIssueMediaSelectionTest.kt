package com.tanh.homecare_mobile.feature.customer.service_booking

import org.junit.Assert.assertEquals
import org.junit.Test

class BookingIssueMediaSelectionTest {
    @Test
    fun selectionAndRemovalRespectFiveImageLimit() {
        var selected = listOf("media-1", "media-2", "media-3", "media-4")
        assertEquals(1, remainingBookingIssueMediaSlots(selected.size))

        selected = addBookingIssueMedia(selected, "media-5")
        assertEquals(5, selected.size)
        assertEquals(0, remainingBookingIssueMediaSlots(selected.size))
        assertEquals(selected, addBookingIssueMedia(selected, "media-6"))

        selected = selected.filterNot { it == "media-3" }
        assertEquals(1, remainingBookingIssueMediaSlots(selected.size))
        selected = addBookingIssueMedia(selected, "media-6")
        assertEquals(5, selected.size)
        assertEquals(0, remainingBookingIssueMediaSlots(selected.size))
    }
}
