package com.tanh.homecare_mobile

import com.tanh.homecare_mobile.navigation.AppRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkResolutionTest {

    @Test
    fun testVnpayResultDeepLinkCustomer() {
        val route = MainActivity.resolveDeepLinkRoute(
            bookingId = null,
            orderId = "ORD-999",
            eventType = null,
            status = "00",
            appFlavor = "CUSTOMER",
            isLoggedIn = true
        )
        assertEquals("${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=ORD-999&status=00", route)
    }

    @Test
    fun testVnpayResultDeepLinkCustomerFailedStatus() {
        val route = MainActivity.resolveDeepLinkRoute(
            bookingId = null,
            orderId = "ORD-999",
            eventType = null,
            status = "24",
            appFlavor = "CUSTOMER",
            isLoggedIn = true
        )
        assertEquals("${AppRoutes.CUSTOMER_VNPAY_RESULT}?orderId=ORD-999&status=24", route)
    }

    @Test
    fun testBookingDeepLinkForTechnician() {
        val route = MainActivity.resolveDeepLinkRoute(
            bookingId = "b-123",
            orderId = null,
            eventType = null,
            appFlavor = "TECHNICIAN",
            isLoggedIn = true
        )
        assertEquals("${AppRoutes.TECHNICIAN_JOB_DETAIL}/b-123", route)
    }

    @Test
    fun testBookingDeepLinkForCustomer() {
        val route = MainActivity.resolveDeepLinkRoute(
            bookingId = "b-123",
            orderId = null,
            eventType = null,
            appFlavor = "CUSTOMER",
            isLoggedIn = true
        )
        assertEquals("${AppRoutes.CUSTOMER_BOOKING_DETAIL}/b-123", route)
    }

    @Test
    fun testNotLoggedInReturnsNull() {
        val route = MainActivity.resolveDeepLinkRoute(
            bookingId = "b-123",
            orderId = null,
            eventType = null,
            isLoggedIn = false
        )
        assertNull(route)
    }
}
