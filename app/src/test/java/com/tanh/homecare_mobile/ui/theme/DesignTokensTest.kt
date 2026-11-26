package com.tanh.homecare_mobile.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DesignTokensTest {

    @Test
    fun brandColorsMatchDesignSpecification() {
        assertEquals(Color(0xFF0F7A3A), HcBrandPrimary)
        assertEquals(Color(0xFF007B4D), HcBrandSecondary)
        assertEquals(Color(0xFFD97706), HcBrandAccent)
        assertEquals(Color(0xFF0C1713), HcBrandRail)
    }

    @Test
    fun statusColorMappingProvidesConsistentSemanticColors() {
        val completedColor = HcStatusBadgeColors.forStatus("COMPLETED")
        val acceptedColor = HcStatusBadgeColors.forStatus("ACCEPTED")
        val archivedColor = HcStatusBadgeColors.forStatus("ARCHIVED")
        val requestedColor = HcStatusBadgeColors.forStatus("REQUESTED")
        val cancelledColor = HcStatusBadgeColors.forStatus("CANCELLED")
        val inProgressColor = HcStatusBadgeColors.forStatus("IN_PROGRESS")

        assertEquals(Color(0xFF15803D), completedColor.contentColor)
        assertEquals("Đã nghiệm thu", acceptedColor.labelVi)
        assertEquals("Đã lưu trữ", archivedColor.labelVi)
        assertEquals(Color(0xFFB45309), requestedColor.contentColor)
        assertEquals(Color(0xFFDC2626), cancelledColor.contentColor)
        assertEquals(Color(0xFF0F766E), inProgressColor.contentColor)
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
        assertEquals("CHĂM SÓC THIẾT BỊ TẠI NHÀ", banners[0].badge)
        assertEquals("BNR-CUS-02", banners[1].id)
        assertEquals("SỔ TAY THIẾT BỊ GIA ĐÌNH", banners[1].badge)
        assertEquals("BNR-CUS-03", banners[2].id)
        assertEquals("PHỤ TÙNG & VẬT TƯ CHÍNH HÃNG", banners[2].badge)
    }
}
