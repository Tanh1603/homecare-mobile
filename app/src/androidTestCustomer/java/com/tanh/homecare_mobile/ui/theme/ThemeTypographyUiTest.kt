package com.tanh.homecare_mobile.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeTypographyUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun beVietnamProRendersVietnameseLabelsAtLargeFontScale() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
            ) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HcSpacing.base)
                    ) {
                        Text(
                            text = "Chăm sóc ngôi nhà của bạn",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = "Vệ sinh và bảo dưỡng máy lạnh",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Đặt lịch dịch vụ tại nhà và theo dõi tiến độ.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Chăm sóc ngôi nhà của bạn").assertIsDisplayed()
        composeRule.onNodeWithText("Vệ sinh và bảo dưỡng máy lạnh").assertIsDisplayed()
        composeRule.onNodeWithText("Đặt lịch dịch vụ tại nhà và theo dõi tiến độ.").assertIsDisplayed()
    }
}
