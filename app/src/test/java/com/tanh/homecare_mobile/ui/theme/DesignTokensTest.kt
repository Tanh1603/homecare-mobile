package com.tanh.homecare_mobile.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class DesignTokensTest {

    @Test
    fun brandColorsMatchDesignSpecification() {
        assertEquals(Color(0xFF0F7A3A), HcBrandPrimary)
        assertEquals(Color(0xFF15803D), HcBrandPrimaryDark)
        assertEquals(Color(0xFF007B4D), HcBrandSecondary)
        assertEquals(Color(0xFF10B981), HcBrandSecondaryLight)
        assertEquals(Color(0xFFD97706), HcBrandAccent)
    }

    @Test
    fun semanticAndTypographyTokensMatchDesignSpecification() {
        assertEquals(Color(0xFF0E3A25), HcBrandHeroDark)
        assertEquals(Color(0xFFEDF2EF), HcLightCanvas)
        assertEquals(Color(0xFFE3EBE6), HcLightSurfaceVariant)
        assertEquals(Color(0xFFD4DFD8), HcLightBorder)
        assertEquals(Color(0xFFB91C1C), HcStatusDangerBgDark)
        assertEquals(Color(0xFF450A0A), HcStatusDangerContainerDark)
        assertEquals(Color(0xFFFCA5A5), HcStatusDangerOnContainerDark)
        assertEquals(Color(0xFF7A8F84), HcLightOutlineStrong)
        assertEquals(Color(0xFF566B60), HcDarkOutlineStrong)
        assertEquals(12.sp, HcTypography.badgeLabel.fontSize)
        assertEquals(FontWeight.ExtraBold, HcTypography.badgeLabel.fontWeight)
        assertEquals(FontWeight.Medium, HcTypography.badgeLabel.fontWeight)
        assertEquals(BeVietnamProFontFamily, HcTypography.badgeLabel.fontFamily)
        assertEquals(12.sp, HcTypography.captionLabel.fontSize)
        assertEquals(FontWeight.Normal, HcTypography.captionLabel.fontWeight)
        assertEquals(22.sp, HcTypography.metricValue.fontSize)
        assertEquals(FontWeight.Bold, HcTypography.metricValue.fontWeight)
        assertEquals(26.sp, HcTypography.heroStatValue.fontSize)
        assertEquals(FontFamily.SansSerif, Typography.labelSmall.fontFamily)
        assertEquals(18.sp, HcTypography.priceLarge.fontSize)
        assertEquals(FontWeight.SemiBold, HcTypography.priceLarge.fontWeight)
        assertEquals(32.sp, Typography.displayLarge.fontSize)
        assertEquals(22.sp, Typography.headlineLarge.fontSize)
        assertEquals(FontWeight.SemiBold, Typography.headlineLarge.fontWeight)
        assertEquals(FontWeight.Medium, Typography.titleMedium.fontWeight)
        assertEquals(FontWeight.Medium, Typography.labelLarge.fontWeight)
        assertEquals(BeVietnamProFontFamily, Typography.displayLarge.fontFamily)
        assertEquals(BeVietnamProFontFamily, Typography.headlineSmall.fontFamily)
        assertEquals(BeVietnamProFontFamily, Typography.titleLarge.fontFamily)
        assertEquals(BeVietnamProFontFamily, Typography.bodyLarge.fontFamily)
        assertEquals(BeVietnamProFontFamily, Typography.labelSmall.fontFamily)
        assertEquals(12.sp, Typography.labelSmall.fontSize)
        assertEquals(FontFamily.Monospace, HcTypography.monoCode.fontFamily)
        assertEquals(12.sp, HcTypography.monoCode.fontSize)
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
        assertEquals(12f, HcSpacing.md.value, 0.001f)
        assertEquals(24f, HcSpacing.xl.value, 0.001f)
        assertEquals(12f, HcRadius.md.value, 0.001f)
        assertEquals(16f, HcRadius.lg.value, 0.001f)
        assertTrue(HcTouchTarget.minSize >= 48.dp)
        assertTrue(HcTouchTarget.buttonHeight >= 48.dp)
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

    @Test
    fun lightAndDarkColorSchemesMeetWcagAaContrast() {
        val pairs = listOf(
            "Light onPrimary/primary" to (LightColorScheme.onPrimary to LightColorScheme.primary),
            "Light secondary/surface" to (LightColorScheme.secondary to LightColorScheme.surface),
            "Light secondary/background" to (LightColorScheme.secondary to LightColorScheme.background),
            "Light secondary/secondaryContainer" to (LightColorScheme.secondary to LightColorScheme.secondaryContainer),
            "Light onSurfaceVariant/background" to (LightColorScheme.onSurfaceVariant to LightColorScheme.background),
            "Light onSurfaceVariant/surfaceVariant" to (LightColorScheme.onSurfaceVariant to LightColorScheme.surfaceVariant),
            "Light onPrimaryContainer/primaryContainer" to (LightColorScheme.onPrimaryContainer to LightColorScheme.primaryContainer),
            "Light onError/error" to (LightColorScheme.onError to LightColorScheme.error),
            "Light onErrorContainer/errorContainer" to (LightColorScheme.onErrorContainer to LightColorScheme.errorContainer),
            "Light onHeroContainer/heroContainer" to (LightHcSemanticColors.onHeroContainer to LightHcSemanticColors.heroContainer),
            "Light hero accent success" to (DarkHcSemanticColors.success to LightHcSemanticColors.heroContainer),
            "Light hero accent warning" to (DarkHcSemanticColors.warning to LightHcSemanticColors.heroContainer),
            "Light hero accent info" to (DarkHcSemanticColors.info to LightHcSemanticColors.heroContainer),
            "Dark onPrimary/primary" to (DarkColorScheme.onPrimary to DarkColorScheme.primary),
            "Dark secondary/surface" to (DarkColorScheme.secondary to DarkColorScheme.surface),
            "Dark secondary/background" to (DarkColorScheme.secondary to DarkColorScheme.background),
            "Dark secondary/secondaryContainer" to (DarkColorScheme.secondary to DarkColorScheme.secondaryContainer),
            "Dark onPrimaryContainer/primaryContainer" to (DarkColorScheme.onPrimaryContainer to DarkColorScheme.primaryContainer),
            "Dark onError/error" to (DarkColorScheme.onError to DarkColorScheme.error),
            "Dark onErrorContainer/errorContainer" to (DarkColorScheme.onErrorContainer to DarkColorScheme.errorContainer),
            "Dark onHeroContainer/heroContainer" to (DarkHcSemanticColors.onHeroContainer to DarkHcSemanticColors.heroContainer),
            "Light semantic success" to (LightHcSemanticColors.success to LightHcSemanticColors.successContainer),
            "Light semantic warning" to (LightHcSemanticColors.warning to LightHcSemanticColors.warningContainer),
            "Light semantic info" to (LightHcSemanticColors.info to LightHcSemanticColors.infoContainer),
            "Dark semantic success/container" to (DarkHcSemanticColors.success to DarkHcSemanticColors.successContainer),
            "Dark semantic warning/container" to (DarkHcSemanticColors.warning to DarkHcSemanticColors.warningContainer),
            "Dark semantic info/container" to (DarkHcSemanticColors.info to DarkHcSemanticColors.infoContainer),
            "Dark semantic success/surface" to (DarkHcSemanticColors.success to DarkColorScheme.surface),
            "Dark semantic warning/surface" to (DarkHcSemanticColors.warning to DarkColorScheme.surface),
            "Dark semantic info/surface" to (DarkHcSemanticColors.info to DarkColorScheme.surface)
        )

        for ((label, colors) in pairs) {
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue("$label contrast $ratio must be >= 4.5", ratio >= 4.5)
        }
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linear(c: Float): Double {
            val v = c.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }
}
