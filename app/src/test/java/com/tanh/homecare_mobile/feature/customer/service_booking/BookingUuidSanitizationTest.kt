package com.tanh.homecare_mobile.feature.customer.service_booking

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingUuidSanitizationTest {

    @Test
    fun isValidUuid_rejectsPlaceholdersAndBlanks() {
        assertFalse(BookingViewModel.isValidUuid(null))
        assertFalse(BookingViewModel.isValidUuid(""))
        assertFalse(BookingViewModel.isValidUuid("   "))
        assertFalse(BookingViewModel.isValidUuid("srv-01"))
        assertFalse(BookingViewModel.isValidUuid("srv-warranty"))
        assertTrue(BookingViewModel.isValidUuid("550e8400-e29b-41d4-a716-446655440000"))
    }
}
