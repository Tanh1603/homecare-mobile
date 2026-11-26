package com.tanh.homecare_mobile.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchablePickerNormalizationTest {

    @Test
    fun normalizeSearchText_stripsVietnameseDiacriticsAndĐ() {
        assertEquals("thanh pho ho chi minh", normalizeSearchText("  Thành phố Hồ Chí Minh  "))
        assertEquals("phuong ben nghe", normalizeSearchText("Phường Bến Nghé"))
        assertEquals("phuong da kao", normalizeSearchText("Phường Đa Kao"))
        assertTrue(normalizeSearchText("Thành phố Đà Nẵng").contains(normalizeSearchText("da nang")))
    }
}
