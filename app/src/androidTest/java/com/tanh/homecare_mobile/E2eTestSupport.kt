package com.tanh.homecare_mobile

import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.platform.app.InstrumentationRegistry
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import kotlinx.coroutines.runBlocking
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.File
import java.io.FileOutputStream

object E2eTestSupport {
    private const val TAG = "HomeCareE2E"

    fun grantNotificationPermissionAndClearSession() {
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

    fun shouldRunVnpaySandbox(): Boolean {
        val args = InstrumentationRegistry.getArguments()
        return args.getString("runVnpaySandbox")?.equals("true", ignoreCase = true) == true
    }

    fun loginIfNeeded(
        composeRule: ComposeTestRule,
        email: String,
        password: String,
        loginButtonText: String,
        expectedHomeNodeText: String
    ) {
        composeRule.waitUntil(timeoutMillis = 25_000) {
            composeRule.onAllNodesWithText(loginButtonText).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText(expectedHomeNodeText).fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithText(loginButtonText).fetchSemanticsNodes().isNotEmpty()) {
            val textFields = composeRule.onAllNodes(hasSetTextAction())
            textFields[0].performTextInput(email)
            textFields[1].performTextInput(password)
            composeRule.onNodeWithText(loginButtonText).performClick()
        }

        composeRule.waitUntil(timeoutMillis = 25_000) {
            composeRule.onAllNodesWithText(expectedHomeNodeText).fetchSemanticsNodes().isNotEmpty()
        }
    }

    fun captureFailureArtifacts(composeRule: ComposeTestRule, testName: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val outDir = File(context.getExternalFilesDir(null), "e2e-failures").apply { mkdirs() }

        runCatching {
            val bitmap = instrumentation.uiAutomation.takeScreenshot()
            if (bitmap != null) {
                val pngFile = File(outDir, "$testName.png")
                FileOutputStream(pngFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                bitmap.recycle()
                Log.e(TAG, "Saved failure screenshot: ${pngFile.absolutePath}")
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed to capture screenshot: ${err.message}")
        }

        runCatching {
            val tree = composeRule.onAllNodes(isRoot())[0].printToString()
            val txtFile = File(outDir, "$testName-tree.txt")
            txtFile.writeText(tree)
            Log.e(TAG, "Saved semantics tree: ${txtFile.absolutePath}")
            Log.e(TAG, "Semantics tree snippet:\n${tree.take(3500)}")
        }.onFailure { err ->
            Log.e(TAG, "Failed to dump semantics tree: ${err.message}")
        }
    }

    inline fun <T> runWithFailureArtifacts(
        composeRule: ComposeTestRule,
        testName: String,
        block: () -> T
    ): T {
        return try {
            block()
        } catch (t: Throwable) {
            captureFailureArtifacts(composeRule, testName)
            throw t
        }
    }

    class FailureArtifactWatcher(
        private val composeRuleProvider: () -> ComposeTestRule
    ) : TestWatcher() {
        override fun failed(e: Throwable, description: Description) {
            val safeName = "${description.className.substringAfterLast('.')}_${description.methodName}"
            captureFailureArtifacts(composeRuleProvider(), safeName)
        }
    }
}
