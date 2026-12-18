package com.tanh.homecare_mobile.core.network

import com.tanh.homecare_mobile.ui.components.formatVnd
import com.tanh.homecare_mobile.ui.theme.DarkColorScheme
import com.tanh.homecare_mobile.ui.theme.HcStatusBadgeColors
import com.tanh.homecare_mobile.ui.theme.HcTypography
import com.tanh.homecare_mobile.ui.theme.LightColorScheme
import com.tanh.homecare_mobile.ui.theme.StatusDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class AuditP1RegressionTest {

    @Test
    fun `status mapper separates schedule, quotation, return, and booking domains`() {
        assertEquals("Chờ duyệt", HcStatusBadgeColors.forStatus("PENDING", StatusDomain.SCHEDULE).labelVi)
        assertEquals("Đã duyệt", HcStatusBadgeColors.forStatus("APPROVED", StatusDomain.SCHEDULE).labelVi)
        assertEquals("Đã từ chối", HcStatusBadgeColors.forStatus("REJECTED", StatusDomain.SCHEDULE).labelVi)

        assertEquals("Đã báo giá", HcStatusBadgeColors.forStatus("QUOTED", StatusDomain.QUOTATION).labelVi)
        assertEquals("Đã từ chối", HcStatusBadgeColors.forStatus("REJECTED", StatusDomain.QUOTATION).labelVi)
        assertEquals("Chờ duyệt", HcStatusBadgeColors.forStatus("PENDING", StatusDomain.QUOTATION).labelVi)

        assertEquals("Đã từ chối", HcStatusBadgeColors.forStatus("REJECTED", StatusDomain.RETURN).labelVi)
        assertEquals("Đang tìm thợ", HcStatusBadgeColors.forStatus("PENDING", StatusDomain.BOOKING).labelVi)
        assertEquals("Chưa có thợ", HcStatusBadgeColors.forStatus("REJECTED", StatusDomain.BOOKING).labelVi)
    }

    @Test
    fun `toUserMessage hides technical errors and preserves controlled messages`() {
        assertTrue(ErrorCodeMapper.toUserMessage(SocketTimeoutException("read timed out")).contains("thời gian chờ"))
        assertTrue(ErrorCodeMapper.toUserMessage(IOException("reset by peer")).contains("mạng"))
        assertTrue(ErrorCodeMapper.toUserMessage(RuntimeException("HTTP 401 Unauthorized")).contains("hết hạn"))
        assertEquals("Fallback", ErrorCodeMapper.toUserMessage(RuntimeException(""), "Fallback"))
        assertEquals("Fallback", ErrorCodeMapper.toUserMessage(RuntimeException("java.lang.NullPointerException"), "Fallback"))
        assertEquals("Lý do không được trống", ErrorCodeMapper.toUserMessage(IllegalArgumentException("Lý do không được trống"), "Fallback"))
    }

    @Test
    fun `surface container tiers are distinct and numeric typography enables tnum`() {
        assertNotEquals(LightColorScheme.surfaceContainerLowest, LightColorScheme.surfaceContainerHighest)
        assertNotEquals(DarkColorScheme.surfaceContainerLowest, DarkColorScheme.surfaceContainerHighest)
        assertEquals("tnum", HcTypography.metricValue.fontFeatureSettings)
        assertEquals("tnum", HcTypography.heroStatValue.fontFeatureSettings)
        assertEquals("tnum", HcTypography.priceLarge.fontFeatureSettings)
        assertEquals("200.000 ₫", formatVnd(200_000L))
    }
}
