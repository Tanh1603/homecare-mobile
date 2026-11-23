package com.tanh.homecare_mobile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.tanh.homecare_mobile.ui.components.HcOfflineBanner
import org.junit.Rule
import org.junit.Test

class OfflineBannerInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun offlineBannerAnnouncesTheConnectionState() {
        composeRule.setContent { HcOfflineBanner() }

        composeRule.onNodeWithText("Không có kết nối mạng — một số thao tác bị tạm khóa")
            .assertIsDisplayed()
    }
}
