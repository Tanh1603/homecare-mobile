package com.tanh.homecare_mobile.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DesignTokensTest {

    @Test
    fun brandColorsMatchDesignSpecification() {
        assertEquals(Color(0xFF1E40AF), HcBrandPrimary)
        assertEquals(Color(0xFF0F766E), HcBrandSecondary)
        assertEquals(Color(0xFFC2410C), HcBrandAccent)
    }

    @Test
    fun statusColorMappingProvidesConsistentSemanticColors() {
        val completedColor = HcStatusBadgeColors.forStatus("COMPLETED")
        val requestedColor = HcStatusBadgeColors.forStatus("REQUESTED")
        val cancelledColor = HcStatusBadgeColors.forStatus("CANCELLED")
        val inProgressColor = HcStatusBadgeColors.forStatus("IN_PROGRESS")

        assertEquals(Color(0xFF15803D), completedColor.contentColor)
        assertEquals(Color(0xFFB45309), requestedColor.contentColor)
        assertEquals(Color(0xFFB91C1C), cancelledColor.contentColor)
        assertEquals(Color(0xFF1E40AF), inProgressColor.contentColor)
    }

    @Test
    fun refundStatusesAndRequestedDomainsHaveDistinctLabels() {
        assertEquals(
            "Chờ duyệt hoàn tiền",
            HcStatusBadgeColors.forStatus("REQUESTED", StatusDomain.RETURN).labelVi
        )
        assertEquals(
            "Đang tìm thợ",
            HcStatusBadgeColors.forStatus("REQUESTED", StatusDomain.BOOKING).labelVi
        )
        assertEquals(
            "Chờ hoàn tiền thủ công",
            HcStatusBadgeColors.forStatus("APPROVED_PENDING_MANUAL_REFUND").labelVi
        )
        assertEquals("Đã hoàn tiền", HcStatusBadgeColors.forStatus("REFUNDED").labelVi)
    }

    @Test
    fun spacingAndRadiusTokensAreDefined() {
        assertNotNull(HcSpacing.base)
        assertEquals(16f, HcSpacing.base.value, 0.001f)
        assertEquals(12f, HcRadius.md.value, 0.001f)
    }

    @Test
    fun defaultPromotionalBannersMatchCustomerSpecification() {
        val banners = com.tanh.homecare_mobile.ui.components.DefaultCustomerBanners.items
        assertEquals(3, banners.size)
        assertEquals("BNR-CUS-01", banners[0].id)
        assertEquals("SIÊU THỊ PHỤ TÙNG CHÍNH HÃNG", banners[0].badge)
        assertEquals("BNR-CUS-02", banners[1].id)
        assertEquals("AI AUTO-DISPATCH", banners[1].badge)
        assertEquals("BNR-CUS-03", banners[2].id)
        assertEquals("SỔ TAY THIẾT BỊ SỐ", banners[2].badge)
    }
}
