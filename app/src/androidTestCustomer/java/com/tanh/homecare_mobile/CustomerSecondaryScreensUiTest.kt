package com.tanh.homecare_mobile

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import com.tanh.homecare_mobile.feature.customer.household.ApplianceInventoryListScreen
import com.tanh.homecare_mobile.feature.customer.household.CareRecordDto
import com.tanh.homecare_mobile.feature.customer.household.CreateDeviceRequest
import com.tanh.homecare_mobile.feature.customer.household.DeviceDto
import com.tanh.homecare_mobile.feature.customer.household.HouseholdDto
import com.tanh.homecare_mobile.feature.customer.household.HouseholdRepository
import com.tanh.homecare_mobile.feature.customer.household.HouseholdViewModel
import com.tanh.homecare_mobile.feature.customer.household.MaintenanceScheduleDto
import com.tanh.homecare_mobile.feature.customer.household.WarrantyDto
import com.tanh.homecare_mobile.feature.customer.profile.CustomerProfileScreen
import com.tanh.homecare_mobile.ui.theme.HomecaremobileTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomerSecondaryScreensUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fakeHouseholdRepository(): HouseholdRepository = object : HouseholdRepository {
        private val home = HouseholdDto(
            id = "hh-1",
            name = "Nhà riêng Q7",
            address = "123 Nguyễn Thị Thập, Quận 7, TP.HCM"
        )
        private val dev = DeviceDto(
            id = "dev-1",
            householdId = "hh-1",
            name = "Điều hòa phòng khách",
            deviceType = "AIR_CONDITIONER",
            brand = "Daikin",
            model = "FTKC25UAVMV"
        )

        override suspend fun listHouseholds() = Result.success(listOf(home))
        override suspend fun createHousehold(
            name: String,
            address: String?,
            defaultServiceAddressId: String?
        ) = Result.success(home)
        override suspend fun listDevices(householdId: String?) = Result.success(listOf(dev))
        override suspend fun createDevice(request: CreateDeviceRequest) = Result.success(dev)
        override suspend fun getDevice(deviceId: String) = Result.success(dev)
        override suspend fun getDeviceWarranties(deviceId: String) = Result.success(emptyList<WarrantyDto>())
        override suspend fun getDeviceCareRecords(deviceId: String) = Result.success(emptyList<CareRecordDto>())
        override suspend fun getDeviceMaintenanceSchedules(deviceId: String) =
            Result.success(emptyList<MaintenanceScheduleDto>())
    }

    @Test
    fun devicesTabUsesContextualHeaderAndRoutesAddAndDetailActions() {
        val householdVm = HouseholdViewModel(fakeHouseholdRepository())
        var addApplianceHouseholdId: String? = null
        var openedDeviceId: String? = null
        var openedMaintenance = false

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = false, dynamicColor = false) {
                    ApplianceInventoryListScreen(
                        viewModel = householdVm,
                        onNavigateToAddAppliance = { addApplianceHouseholdId = it },
                        onNavigateToApplianceDetail = { openedDeviceId = it },
                        onNavigateToMaintenanceBooking = { openedMaintenance = true }
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("Điều hòa phòng khách").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Thiết bị gia đình").assertIsDisplayed()
        composeRule.onNodeWithText("Nhà riêng Q7").assertIsDisplayed()
        composeRule.onNodeWithText("Thêm thiết bị")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals("hh-1", addApplianceHouseholdId)

        composeRule.onNodeWithText("Bảo dưỡng định kỳ")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(true, openedMaintenance)

        composeRule.onNodeWithText("Điều hòa phòng khách").performClick()
        assertEquals("dev-1", openedDeviceId)
    }

    @Test
    fun profileScreenDisplaysIdentityAndPolicySheetInDarkModeAtLargeFontScale() {
        composeRule.setContent {
            val context = LocalContext.current
            val tokenSessionManager = androidx.compose.runtime.remember(context) {
                TokenSessionManager(context)
            }
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                HomecaremobileTheme(darkTheme = true, dynamicColor = false) {
                    Modifier.CustomerProfileScreen(
                        tokenSessionManager = tokenSessionManager,
                        onNavigateToLogin = {},
                        onNavigateToDevices = {},
                        onNavigateToServices = {},
                        onNavigateToForgotPassword = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Khách hàng HomeCare").assertIsDisplayed()
        composeRule.onNodeWithText("Điều khoản & Chính sách HomeCare")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText("Đã hiểu").assertIsDisplayed().performClick()
    }
}
