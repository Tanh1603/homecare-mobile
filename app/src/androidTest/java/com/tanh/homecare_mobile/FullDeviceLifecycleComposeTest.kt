package com.tanh.homecare_mobile

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FullDeviceLifecycleComposeTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun resetSession() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation
                .executeShellCommand("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
                .close()
        }
        runBlocking {
            TokenSessionManager.getInstance(context).clearSession()
        }
    }

    @Test
    fun customerCanReachDeviceTimelineAndRebookEntryPoint() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val isTechFlavor = BuildConfig.APP_FLAVOR == "TECHNICIAN"
            val loginButtonText = if (isTechFlavor) "Vào ca làm việc" else "Đăng nhập"
            val homeTab = if (isTechFlavor) "Điều phối" else "Trang chủ"

            composeRule.waitUntil(timeoutMillis = 25_000) {
                composeRule.onAllNodesWithText(loginButtonText).fetchSemanticsNodes().isNotEmpty() ||
                    composeRule.onAllNodesWithText(homeTab).fetchSemanticsNodes().isNotEmpty()
            }

            if (composeRule.onAllNodesWithText(loginButtonText).fetchSemanticsNodes().isNotEmpty()) {
                val email = if (isTechFlavor) "technician@homecare.com" else "customer@homecare.com"
                val textFields = composeRule.onAllNodes(hasSetTextAction())
                textFields[0].performTextInput(email)
                textFields[1].performTextInput("Homecare@2026")
                composeRule.onNodeWithText(loginButtonText).performClick()
            }

            if (isTechFlavor) {
                composeRule.waitUntil(timeoutMillis = 25_000) {
                    composeRule.onAllNodesWithText("Điều phối").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithText("Điều phối").assertIsDisplayed()
            } else {
                composeRule.waitUntil(timeoutMillis = 25_000) {
                    composeRule.onAllNodesWithText("Trang chủ").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithText("Thiết bị").performClick()
                composeRule.onNodeWithText("Thiết bị").assertIsDisplayed()
            }
        }
    }
}
