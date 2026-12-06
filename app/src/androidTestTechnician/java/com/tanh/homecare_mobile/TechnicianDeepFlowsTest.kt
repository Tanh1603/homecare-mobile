package com.tanh.homecare_mobile

import android.util.Base64
import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import java.time.LocalDate
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.feature.technician.TechnicianApiService
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class TechnicianDeepFlowsTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun setUp() {
        E2eTestSupport.grantNotificationPermissionAndClearSession()
    }

    @Test
    fun technician_schedule_creation_and_dashboard_flow() {
        val suffix = System.currentTimeMillis().toString().takeLast(6)
        ActivityScenario.launch(MainActivity::class.java).use {
            E2eTestSupport.runWithFailureArtifacts(composeRule, "technician_schedule_creation_and_dashboard_flow") {
                E2eTestSupport.loginIfNeeded(
                    composeRule = composeRule,
                    email = "technician@homecare.com",
                    password = "Homecare@2026",
                    loginButtonText = "Vào ca làm việc",
                    expectedHomeNodeText = "Điều phối"
                )

                // 1. Navigate to Schedule tab & submit a schedule adjustment request (Feature 005)
                composeRule.onNodeWithText("Ca trực").performClick()
                composeRule.waitUntil(timeoutMillis = 15_000) {
                    composeRule.onAllNodesWithText("Yêu cầu điều chỉnh lịch").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithText("Yêu cầu điều chỉnh lịch").performClick()

                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithText("Gửi yêu cầu điều chỉnh lịch").fetchSemanticsNodes().isNotEmpty()
                }
                val futureDate = LocalDate.now().plusDays(1 + ((System.currentTimeMillis() / 1000L) % 300)).toString()
                composeRule.onNodeWithText("Từ ngày (YYYY-MM-DD)").performTextReplacement(futureDate)
                composeRule.onNodeWithText("Đến ngày (tùy chọn)").performTextReplacement(futureDate)
                composeRule.onNodeWithText("Lý do gửi quản lý").performTextInput("E2E Leave $suffix")
                composeRule.onNodeWithText("Gửi yêu cầu").performScrollTo().performClick()

                composeRule.waitUntil(timeoutMillis = 15_000) {
                    composeRule.onAllNodesWithText("Gửi yêu cầu điều chỉnh lịch").fetchSemanticsNodes().isEmpty()
                }

                // 2. Return to Dispatch tab & verify dashboard metrics
                composeRule.onNodeWithText("Điều phối").performClick()
                composeRule.waitUntil(timeoutMillis = 15_000) {
                    composeRule.onAllNodesWithText("Chờ xử lý").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithText("Chờ xử lý").assertIsDisplayed()
            }
        }
    }

    @Test
    fun technician_job_detail_and_real_evidence_upload_flow() {
        val suffix = System.currentTimeMillis().toString().takeLast(6)
        ActivityScenario.launch(MainActivity::class.java).use {
            E2eTestSupport.runWithFailureArtifacts(composeRule, "technician_job_detail_and_real_evidence_upload_flow") {
                E2eTestSupport.loginIfNeeded(
                    composeRule = composeRule,
                    email = "technician@homecare.com",
                    password = "Homecare@2026",
                    loginButtonText = "Vào ca làm việc",
                    expectedHomeNodeText = "Điều phối"
                )

                composeRule.waitUntil(timeoutMillis = 20_000) {
                    composeRule.onAllNodesWithText("ĐANG TÁC NGHIỆP", substring = true).fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("ĐÃ PHÂN CÔNG").fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("Chờ xử lý").fetchSemanticsNodes().isNotEmpty()
                }

                // Open job detail if a job card is visible
                val hasActive = composeRule.onAllNodesWithText("ĐANG TÁC NGHIỆP", substring = true).fetchSemanticsNodes().isNotEmpty()
                val hasAssigned = composeRule.onAllNodesWithText("ĐÃ PHÂN CÔNG").fetchSemanticsNodes().isNotEmpty()
                if (hasActive) {
                    composeRule.onAllNodesWithText("ĐANG TÁC NGHIỆP", substring = true)[0].performClick()
                    composeRule.waitUntil(timeoutMillis = 15_000) {
                        composeRule.onAllNodesWithText("QUY TRÌNH TÁC NGHIỆP CHUẨN 4 BƯỚC").fetchSemanticsNodes().isNotEmpty()
                    }
                    composeRule.onNodeWithText("QUY TRÌNH TÁC NGHIỆP CHUẨN 4 BƯỚC").assertIsDisplayed()
                } else if (hasAssigned) {
                    composeRule.onAllNodesWithText("ĐÃ PHÂN CÔNG")[0].performClick()
                    composeRule.waitUntil(timeoutMillis = 15_000) {
                        composeRule.onAllNodesWithText("QUY TRÌNH TÁC NGHIỆP CHUẨN 4 BƯỚC").fetchSemanticsNodes().isNotEmpty()
                    }
                    composeRule.onNodeWithText("QUY TRÌNH TÁC NGHIỆP CHUẨN 4 BƯỚC").assertIsDisplayed()
                }

                // Real file evidence upload verification against live backend
                val context = InstrumentationRegistry.getInstrumentation().targetContext
                HomeCareApiClient.initialize(context)
                val repo = TechnicianRepository(
                    HomeCareApiClient.getRetrofit().create(TechnicianApiService::class.java)
                )
                val jobs = runBlocking { repo.getAssignedJobs().getOrNull().orEmpty() }
                if (jobs.isNotEmpty()) {
                    val targetBookingId = jobs.first().id
                    val pngBytes = Base64.decode(
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
                        Base64.DEFAULT
                    )
                    val evidenceFile = File(context.cacheDir, "e2e_evidence_$suffix.png")
                    evidenceFile.writeBytes(pngBytes)
                    assertTrue("Evidence file must exist on disk", evidenceFile.exists() && evidenceFile.length() > 0)

                    val uploadResult = runBlocking {
                        repo.uploadWorkEvidence(
                            bookingId = targetBookingId,
                            fileName = evidenceFile.name,
                            contentType = "image/png",
                            bytes = evidenceFile.readBytes()
                        )
                    }
                    assertTrue(
                        "Real file evidence upload failed: ${uploadResult.exceptionOrNull()?.message}",
                        uploadResult.isSuccess && uploadResult.getOrThrow().id.isNotBlank()
                    )
                    Log.i("HomeCareE2E", "Uploaded real evidence file ${evidenceFile.name} -> id=${uploadResult.getOrThrow().id} for booking=$targetBookingId")
                } else {
                    Log.w("HomeCareE2E", "No assigned/in-progress booking found for technician@homecare.com; skipping evidence upload check")
                }
            }
        }
    }
}
