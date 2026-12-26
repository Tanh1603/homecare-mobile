package com.tanh.homecare_mobile.feature.customer.commerce

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallationCheckoutPricingTest {

    @Test
    fun `normal checkout without installation resolves to zero fee`() {
        val result = evaluateInstallationCheckoutPricing(
            attachInstallNow = false,
            loading = false,
            loadError = null,
            offering = null
        )

        assertTrue(result.resolved)
        assertEquals(0L, result.fee)
        assertNull(result.blockingReason)
    }

    @Test
    fun `null basePrice is blocked even when referencePrice is present`() {
        val offering = ServiceOfferingItemDto(
            id = "off-null-base",
            providerId = "prov-1",
            name = "Lắp đặt điều hòa",
            category = "AC_REPAIR_INSTALL",
            basePrice = null,
            referencePrice = 500_000.0,
            priceType = "FIXED"
        )

        val result = evaluateInstallationCheckoutPricing(
            attachInstallNow = true,
            loading = false,
            loadError = null,
            offering = offering
        )

        assertFalse(result.resolved)
        assertNull(result.fee)
        assertNotNull(result.blockingReason)
    }

    @Test
    fun `QUOTE_REQUIRED offering is blocked even when basePrice or referencePrice is present`() {
        val offering = ServiceOfferingItemDto(
            id = "off-quote",
            providerId = "prov-1",
            name = "Lắp đặt khảo sát báo giá",
            category = "AC_REPAIR_INSTALL",
            basePrice = 300_000L,
            referencePrice = 350_000.0,
            priceType = "QUOTE_REQUIRED"
        )

        val result = evaluateInstallationCheckoutPricing(
            attachInstallNow = true,
            loading = false,
            loadError = null,
            offering = offering
        )

        assertFalse(result.resolved)
        assertNull(result.fee)
        assertNotNull(result.blockingReason)
    }

    @Test
    fun `explicit zero basePrice is allowed for fixed-price free installation`() {
        val offering = ServiceOfferingItemDto(
            id = "off-free",
            providerId = "prov-1",
            name = "Lắp đặt miễn phí",
            category = "AC_REPAIR_INSTALL",
            basePrice = 0L,
            priceType = "FIXED"
        )

        val result = evaluateInstallationCheckoutPricing(
            attachInstallNow = true,
            loading = false,
            loadError = null,
            offering = offering
        )

        assertTrue(result.resolved)
        assertEquals(0L, result.fee)
        assertNull(result.blockingReason)
    }

    @Test
    fun `valid fixed basePrice resolves to authoritative basePrice ignoring referencePrice`() {
        val offering = ServiceOfferingItemDto(
            id = "off-fixed",
            providerId = "prov-1",
            name = "Lắp đặt tiêu chuẩn",
            category = "AC_REPAIR_INSTALL",
            basePrice = 500_000L,
            referencePrice = 650_000.0,
            priceType = "FIXED"
        )

        val result = evaluateInstallationCheckoutPricing(
            attachInstallNow = true,
            loading = false,
            loadError = null,
            offering = offering
        )

        assertTrue(result.resolved)
        assertEquals(500_000L, result.fee)
        assertNull(result.blockingReason)
    }
}
