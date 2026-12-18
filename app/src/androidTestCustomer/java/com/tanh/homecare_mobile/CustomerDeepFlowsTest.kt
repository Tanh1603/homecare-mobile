package com.tanh.homecare_mobile

import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomerDeepFlowsTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun setUp() {
        E2eTestSupport.grantNotificationPermissionAndClearSession()
    }

    @Test
    fun customer_household_appliance_and_service_booking_flow() {
        val suffix = System.currentTimeMillis().toString().takeLast(6)
        val deviceName = "E2E Daikin $suffix"

        ActivityScenario.launch(MainActivity::class.java).use {
            E2eTestSupport.runWithFailureArtifacts(composeRule, "customer_household_appliance_and_service_booking_flow") {
                E2eTestSupport.loginIfNeeded(
                    composeRule = composeRule,
                    email = "customer@homecare.com",
                    password = "Homecare@2026",
                    loginButtonText = "Đăng nhập",
                    expectedHomeNodeText = "Trang chủ"
                )

                // 1. Household & Appliance flow
                composeRule.onAllNodesWithText("Thiết bị")[0].performClick()
                composeRule.waitUntil(timeoutMillis = 20_000) {
                    composeRule.onAllNodes(hasContentDescription("Thêm thiết bị") and isEnabled()).fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("Chưa chọn ngôi nhà", substring = true).fetchSemanticsNodes().isNotEmpty()
                }

                if (composeRule.onAllNodesWithText("Chưa chọn ngôi nhà", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                    composeRule.onNodeWithText("Chưa chọn ngôi nhà", substring = true).performClick()
                    composeRule.waitUntil(timeoutMillis = 10_000) {
                        composeRule.onAllNodesWithText("Thêm ngôi nhà mới").fetchSemanticsNodes().isNotEmpty()
                    }
                    composeRule.onNodeWithText("Thêm ngôi nhà mới").performClick()
                    composeRule.waitUntil(timeoutMillis = 10_000) {
                        composeRule.onAllNodesWithText("Lưu ngôi nhà").fetchSemanticsNodes().isNotEmpty()
                    }
                    val fields = composeRule.onAllNodes(hasSetTextAction())
                    fields[0].performTextInput("E2E Home $suffix")
                    fields[1].performTextInput("123 Nguyen Hue Q1")
                    composeRule.onNodeWithText("Lưu ngôi nhà").performClick()
                    composeRule.waitUntil(timeoutMillis = 15_000) {
                        composeRule.onAllNodes(hasContentDescription("Thêm thiết bị") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
                    }
                }

                composeRule.onNodeWithContentDescription("Thêm thiết bị").performClick()
                composeRule.waitUntil(timeoutMillis = 10_000) {
                    composeRule.onAllNodesWithText("Lưu thiết bị vào ngôi nhà").fetchSemanticsNodes().isNotEmpty()
                }

                composeRule.onNodeWithText("Tên gọi gợi nhớ *").performTextInput(deviceName)
                composeRule.onNodeWithText("Hãng sản xuất *").performTextInput("Daikin")
                composeRule.onNodeWithText("Mã Model (tùy chọn)").performTextInput("FTKC-$suffix")

                composeRule.onNodeWithText("Lưu thiết bị vào ngôi nhà").performScrollTo().performClick()

                composeRule.waitUntil(timeoutMillis = 25_000) {
                    composeRule.onAllNodesWithText(deviceName).fetchSemanticsNodes().isNotEmpty() &&
                        (composeRule.onAllNodesWithContentDescription("Thêm thiết bị").fetchSemanticsNodes().isNotEmpty() ||
                            composeRule.onAllNodesWithText("Thông tin").fetchSemanticsNodes().isNotEmpty() ||
                            composeRule.onAllNodesWithText("Chi tiết thiết bị").fetchSemanticsNodes().isNotEmpty())
                }
                if (composeRule.onAllNodesWithText("Thông tin").fetchSemanticsNodes().isNotEmpty() ||
                    composeRule.onAllNodesWithText("Chi tiết thiết bị").fetchSemanticsNodes().isNotEmpty()
                ) {
                    composeRule.onNodeWithContentDescription("Quay lại").performClick()
                    composeRule.waitUntil(timeoutMillis = 15_000) {
                        composeRule.onAllNodesWithContentDescription("Thêm thiết bị").fetchSemanticsNodes().isNotEmpty() ||
                            composeRule.onAllNodesWithText("Dịch vụ").fetchSemanticsNodes().isNotEmpty()
                    }
                } else {
                    composeRule.onAllNodesWithText(deviceName)[0].assertIsDisplayed()
                }

                // 2. Service Booking (Auto Dispatch) flow
                composeRule.onAllNodesWithText("Dịch vụ")[0].performClick()
                composeRule.waitUntil(timeoutMillis = 20_000) {
                    composeRule.onAllNodesWithText("Đặt lịch").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onAllNodesWithText("Đặt lịch")[0].performClick()

                composeRule.waitUntil(timeoutMillis = 15_000) {
                    composeRule.onAllNodesWithText("Kiểm tra khả năng phục vụ (dự kiến)").fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("Cần thêm địa chỉ để đặt lịch").fetchSemanticsNodes().isNotEmpty()
                }
                composeRule.onNodeWithText("Địa chỉ").assertIsDisplayed()
                val fixedSlotNodes = composeRule.onAllNodesWithText("khoảng", substring = true).fetchSemanticsNodes()
                val isQuoteFlow = composeRule.onAllNodesWithText("Gửi yêu cầu báo giá").fetchSemanticsNodes().isNotEmpty()
                val submitLabel = if (isQuoteFlow) "Gửi yêu cầu báo giá" else "Xác nhận đặt lịch dịch vụ"

                fun waitPreviewAvailable(timeoutMs: Long = 4_000L): Boolean {
                    val deadline = System.currentTimeMillis() + timeoutMs
                    while (System.currentTimeMillis() < deadline) {
                        if (composeRule.onAllNodesWithText("Có thể phục vụ", substring = true).fetchSemanticsNodes().isNotEmpty() ||
                            composeRule.onAllNodesWithText("Có thể điều phối", substring = true).fetchSemanticsNodes().isNotEmpty()
                        ) {
                            return true
                        }
                        if (composeRule.onAllNodesWithText("Chưa thể phục vụ", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                            return false
                        }
                        composeRule.waitForIdle()
                        Thread.sleep(200)
                    }
                    return false
                }

                var foundAvailableSlot = isQuoteFlow
                if (!isQuoteFlow) {
                    val slotIndices = if (fixedSlotNodes.isNotEmpty()) fixedSlotNodes.indices.toList() else listOf(0)
                    for (slotIdx in slotIndices) {
                        if (fixedSlotNodes.isNotEmpty()) {
                            composeRule.onAllNodesWithText("khoảng", substring = true)[slotIdx].performScrollTo().performClick()
                        } else if (composeRule.onAllNodesWithText("Sáng mai · 08:00–12:00").fetchSemanticsNodes().isNotEmpty()) {
                            composeRule.onNodeWithText("Sáng mai · 08:00–12:00").performScrollTo().performClick()
                        }
                        if (waitPreviewAvailable()) {
                            foundAvailableSlot = true
                            break
                        }
                    }

                    // Fallback for persistent DEV DB when quick slots are already booked: pick a free custom 30-min slot
                    if (!foundAvailableSlot && composeRule.onAllNodesWithText("Chọn ngày & giờ bắt đầu khác (bước 30 phút)").fetchSemanticsNodes().isNotEmpty()) {
                        composeRule.onNodeWithText("Chọn ngày & giờ bắt đầu khác (bước 30 phút)").performScrollTo().performClick()
                        composeRule.waitForIdle()
                        val dayCandidates = listOf(null, "Ngày mai")
                        for (dayLabel in dayCandidates) {
                            if (dayLabel != null && composeRule.onAllNodesWithText(dayLabel, substring = true).fetchSemanticsNodes().isNotEmpty()) {
                                composeRule.onAllNodesWithText(dayLabel, substring = true)[0].performScrollTo().performClick()
                                composeRule.waitForIdle()
                            }
                            for (hourLabel in listOf("09:00", "10:00", "14:00", "15:00", "16:00")) {
                                if (composeRule.onAllNodesWithText(hourLabel).fetchSemanticsNodes().isEmpty()) continue
                                composeRule.onAllNodesWithText(hourLabel)[0].performScrollTo().performClick()
                                if (waitPreviewAvailable()) {
                                    foundAvailableSlot = true
                                    break
                                }
                            }
                            if (foundAvailableSlot) break
                        }
                    }
                } else if (composeRule.onAllNodesWithText("Sáng mai · 08:00–12:00").fetchSemanticsNodes().isNotEmpty()) {
                    composeRule.onNodeWithText("Sáng mai · 08:00–12:00").performScrollTo().performClick()
                }

                composeRule.onNodeWithText(submitLabel).performScrollTo().performClick()

                // Confirm booking/request success & navigate to Activity
                composeRule.waitUntil(timeoutMillis = 25_000) {
                    composeRule.onAllNodesWithText("Đặt lịch thành công!").fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("Theo dõi trong Hoạt động").fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("Đang xử lý").fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("Chi tiết", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
                if (composeRule.onAllNodesWithText("Theo dõi trong Hoạt động").fetchSemanticsNodes().isNotEmpty()) {
                    composeRule.onNodeWithText("Theo dõi trong Hoạt động").performClick()
                }

                composeRule.waitUntil(timeoutMillis = 15_000) {
                    composeRule.onAllNodesWithText("Đang xử lý").fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("Hoạt động", substring = true).fetchSemanticsNodes().isNotEmpty() ||
                        composeRule.onAllNodesWithText("Chi tiết", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            }
        }
    }

    @Test
    fun customer_commerce_cart_checkout_and_notifications_flow() {
        ActivityScenario.launch(MainActivity::class.java).use {
            E2eTestSupport.runWithFailureArtifacts(composeRule, "customer_commerce_cart_checkout_and_notifications_flow") {
                E2eTestSupport.loginIfNeeded(
                composeRule = composeRule,
                email = "customer@homecare.com",
                password = "Homecare@2026",
                loginButtonText = "Đăng nhập",
                expectedHomeNodeText = "Trang chủ"
            )

            // 1. Open Product Search Catalog via Home "Sản phẩm & linh kiện" -> "Khám phá", filter in-stock, & open first Product Detail
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodes(hasScrollAction())[0].performScrollToKey("products-shelf-header")
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Khám phá").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodesWithText("Khám phá")[0].performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Còn hàng").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Còn hàng").performClick()
            composeRule.waitUntil(timeoutMillis = 25_000) {
                composeRule.onAllNodesWithContentDescription("vào giỏ", substring = true).fetchSemanticsNodes().isNotEmpty() &&
                    composeRule.onAllNodesWithText("₫", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }

            // Tap first product card (with price ₫) to open ProductDetailScreen
            composeRule.onAllNodesWithText("₫", substring = true, useUnmergedTree = true)[0].performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Mua ngay").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Mua ngay").performClick()

            // 2. CartCheckoutScreen
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Đặt hàng & Thanh toán VNPAY").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Đặt hàng & Thanh toán VNPAY").assertIsDisplayed()

            if (E2eTestSupport.shouldRunVnpaySandbox()) {
                composeRule.onNodeWithText("Đặt hàng & Thanh toán VNPAY").performClick()
                composeRule.waitUntil(timeoutMillis = 20_000) {
                    composeRule.onAllNodesWithText("Thanh toán VNPAY", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            } else {
                Log.i("HomeCareE2E", "Skipping live VNPay Sandbox WebView checkout (runVnpaySandbox=false)")
            }

            // 3. Navigate back to Home & open Notification Inbox
            while (composeRule.onAllNodesWithContentDescription("Thông báo", substring = true).fetchSemanticsNodes().isEmpty()) {
                val quayLai = composeRule.onAllNodesWithContentDescription("Quay lại").fetchSemanticsNodes()
                val back = composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes()
                when {
                    quayLai.isNotEmpty() -> composeRule.onAllNodesWithContentDescription("Quay lại")[0].performClick()
                    back.isNotEmpty() -> composeRule.onAllNodesWithContentDescription("Back")[0].performClick()
                    else -> break
                }
                composeRule.waitForIdle()
            }
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithContentDescription("Thông báo", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodesWithContentDescription("Thông báo", substring = true)[0].performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Thông báo").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodesWithText("Thông báo")[0].assertIsDisplayed()
            }
        }
    }
}
