package com.tanh.homecare_mobile.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuestNavigationPolicyTest {

    @Test
    fun allowsOnlyPublicCustomerRoutesForGuests() {
        assertTrue(GuestNavigationPolicy.isGuestPublicCustomerRoute(AppRoutes.CUSTOMER_HOME))
        assertTrue(GuestNavigationPolicy.isGuestPublicCustomerRoute(AppRoutes.CUSTOMER_SERVICE_CATALOG))
        assertTrue(GuestNavigationPolicy.isGuestPublicCustomerRoute("${AppRoutes.CUSTOMER_SERVICE_DETAIL}/srv-1"))
        assertTrue(GuestNavigationPolicy.isGuestPublicCustomerRoute("${AppRoutes.CUSTOMER_PROVIDER_DETAIL}/prv-1"))
        assertTrue(GuestNavigationPolicy.isGuestPublicCustomerRoute(AppRoutes.CUSTOMER_PRODUCT_SEARCH))
        assertTrue(GuestNavigationPolicy.isGuestPublicCustomerRoute("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/prd-1"))

        assertFalse(GuestNavigationPolicy.isGuestPublicCustomerRoute(AppRoutes.CUSTOMER_CART_CHECKOUT))
        assertFalse(GuestNavigationPolicy.isGuestPublicCustomerRoute(AppRoutes.CUSTOMER_BOOKING_CREATE))
        assertFalse(GuestNavigationPolicy.isGuestPublicCustomerRoute(AppRoutes.CUSTOMER_AI_ASSISTANT))
        assertFalse(GuestNavigationPolicy.isGuestPublicCustomerRoute(AppRoutes.TECHNICIAN_HOME))
    }

    @Test
    fun resolvesSafePostLoginContinuationWithoutSendingTechniciansToCustomerRoutes() {
        assertEquals(
            "${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/prd-1",
            GuestNavigationPolicy.resolvePostLoginDestination("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/prd-1", false)
        )
        assertEquals(
            AppRoutes.CUSTOMER_HOME,
            GuestNavigationPolicy.resolvePostLoginDestination(AppRoutes.LOGIN, false)
        )
        assertEquals(
            AppRoutes.CUSTOMER_HOME,
            GuestNavigationPolicy.resolvePostLoginDestination(null, false)
        )
        assertEquals(
            AppRoutes.TECHNICIAN_HOME,
            GuestNavigationPolicy.resolvePostLoginDestination("${AppRoutes.CUSTOMER_PRODUCT_DETAIL}/prd-1", true)
        )
    }
}
