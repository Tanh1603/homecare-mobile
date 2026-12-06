package com.tanh.homecare_mobile.feature.customer.household

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.tanh.homecare_mobile.feature.customer.household.AddressBookContent
import com.tanh.homecare_mobile.feature.customer.household.LocationDto
import com.tanh.homecare_mobile.feature.customer.household.SavedAddressSelector
import com.tanh.homecare_mobile.feature.customer.household.UserAddressDto
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AddressBookUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun addressBookShowsEmptyStateAndOpensAddDialog() {
        var showAdd by mutableStateOf(false)
        composeRule.setContent {
            MaterialTheme {
                AddressBookContent(
                    addresses = emptyList(),
                    provinces = listOf(LocationDto("79", "Thành phố Hồ Chí Minh", "PROVINCE")),
                    wards = listOf(LocationDto("26734", "Phường Tân Định", "WARD", parentCode = "79")),
                    isLoading = false,
                    isSaving = false,
                    errorMessage = null,
                    onBackClick = {},
                    onProvinceSelected = {},
                    onCreateAddress = { _, done -> done() },
                    onSetDefault = {},
                    onDeleteAddress = {},
                    showAddDialog = showAdd,
                    onToggleAddDialog = { showAdd = it }
                )
            }
        }

        composeRule.onNodeWithText("Sổ địa chỉ").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa có địa chỉ nào").assertIsDisplayed()
        composeRule.onNodeWithText("Thêm địa chỉ mới").performClick()
        composeRule.onNodeWithText("Nhãn gợi nhớ *").assertIsDisplayed()
        composeRule.onNodeWithText("Lưu địa chỉ").assertIsDisplayed()
    }

    @Test
    fun savedAddressSelectorSelectsAddress() {
        val sample = listOf(
            UserAddressDto(
                id = "addr-1",
                label = "Nhà riêng",
                recipientName = "Nguyen Van A",
                phoneNumber = "0901234567",
                addressLine = "10 Hai Ba Trung",
                wardCode = "26734",
                wardName = "Phường Tân Định",
                provinceCode = "79",
                provinceName = "Thành phố Hồ Chí Minh",
                formattedAddress = "10 Hai Ba Trung, Phường Tân Định, Thành phố Hồ Chí Minh",
                defaultShipping = true
            ),
            UserAddressDto(
                id = "addr-2",
                label = "Công ty",
                recipientName = "Nguyen Van A",
                phoneNumber = "0901234567",
                addressLine = "20 Le Loi",
                wardCode = "26740",
                wardName = "Phường Bến Nghé",
                provinceCode = "79",
                provinceName = "Thành phố Hồ Chí Minh",
                formattedAddress = "20 Le Loi, Phường Bến Nghé, Thành phố Hồ Chí Minh",
                defaultShipping = false
            )
        )
        var selectedId by mutableStateOf<String?>("addr-1")

        composeRule.setContent {
            MaterialTheme {
                SavedAddressSelector(
                    addresses = sample,
                    selectedAddressId = selectedId,
                    onSelectAddress = { selectedId = it?.id },
                    onManageAddressesClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Nhà riêng · Nguyen Van A").assertIsDisplayed()
        composeRule.onNodeWithText("Công ty · Nguyen Van A").performClick()
        assertEquals("addr-2", selectedId)
    }
}
