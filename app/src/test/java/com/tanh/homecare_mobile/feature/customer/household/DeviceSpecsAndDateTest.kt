package com.tanh.homecare_mobile.feature.customer.household

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class DeviceSpecsAndDateTest {

    @Test
    fun allEightCategoriesHaveVietnameseLabelsAndHandleFallback() {
        assertEquals(8, HOUSEHOLD_DEVICE_CATEGORIES.size)
        assertEquals("Điện dân dụng", deviceCategoryLabelVi("ELECTRICAL"))
        assertEquals("Nước / Ống nước", deviceCategoryLabelVi("PLUMBING"))
        assertEquals("Thiết bị gia dụng khác", deviceCategoryLabelVi("OTHER_APPLIANCE"))
        assertEquals("Thiết bị gia dụng", deviceCategoryLabelVi("UNKNOWN_NEW_TYPE"))
    }

    @Test
    fun editingKnownSpecFieldPreservesUntouchedAndUnknownSpecKeys() {
        val original = mapOf(
            "cooling_capacity_btu" to JsonPrimitive(12000),
            "refrigerant" to JsonPrimitive("R32"),
            "inverter" to JsonPrimitive(true),
            "rated_power_w" to JsonPrimitive(1100)
        )
        val edited = editableSpecsFromDevice(original).copy(capacityBtuText = "18000")
        val result = buildMergedDeviceSpecs(
            deviceType = "AIR_CONDITIONER",
            originalSpecs = original,
            input = edited,
            isEdit = true
        )

        assertFalse(result.hasError)
        assertFalse(result.clearSpecs)
        val specs = result.specs!!
        assertEquals(JsonPrimitive(18000), specs["cooling_capacity_btu"])
        assertEquals(JsonPrimitive("R32"), specs["refrigerant"])
        assertEquals(JsonPrimitive(true), specs["inverter"])
        assertEquals(JsonPrimitive(1100), specs["rated_power_w"])
    }

    @Test
    fun clearingAllSpecsSetsClearSpecsFlagInsteadOfSendingEmptyMap() {
        val original = mapOf(
            "cooling_capacity_btu" to JsonPrimitive(12000),
            "inverter" to JsonPrimitive(true)
        )
        val result = buildMergedDeviceSpecs(
            deviceType = "AIR_CONDITIONER",
            originalSpecs = original,
            input = EditableSpecsInput(),
            isEdit = true
        )

        assertFalse(result.hasError)
        assertNull(result.specs)
        assertTrue(result.clearSpecs)
    }

    @Test
    fun invalidNumericSpecsAreRejectedInlineInsteadOfDropped() {
        val negativeBtu = buildMergedDeviceSpecs(
            deviceType = "AIR_CONDITIONER",
            originalSpecs = null,
            input = EditableSpecsInput(capacityBtuText = "-9000"),
            isEdit = false
        )
        assertTrue(negativeBtu.hasError)
        assertNotNull(negativeBtu.capacityBtuError)

        val badKg = buildMergedDeviceSpecs(
            deviceType = "WASHING_MACHINE",
            originalSpecs = null,
            input = EditableSpecsInput(loadKgText = "abc"),
            isEdit = false
        )
        assertTrue(badKg.hasError)
        assertNotNull(badKg.loadKgError)

        val validDecimalKg = buildMergedDeviceSpecs(
            deviceType = "WASHING_MACHINE",
            originalSpecs = null,
            input = EditableSpecsInput(loadKgText = "8.5", inverterChoice = true),
            isEdit = false
        )
        assertFalse(validDecimalKg.hasError)
        assertEquals(JsonPrimitive(8.5), validDecimalKg.specs!!["load_capacity_kg"])
    }

    @Test
    fun formatKnownDeviceSpecsFormatsVietnameseLabelsAndSkipsRawUnknownKeys() {
        val specs = mapOf(
            "cooling_capacity_btu" to JsonPrimitive(12000),
            "refrigerant" to JsonPrimitive("R32"),
            "inverter" to JsonPrimitive(true),
            "internal_debug_key" to JsonPrimitive("xyz")
        )
        val rows = formatKnownDeviceSpecs(specs)
        assertEquals(
            listOf(
                "Công suất làm lạnh" to "12.000 BTU",
                "Loại gas" to "R32",
                "Công nghệ Inverter" to "Có"
            ),
            rows
        )
    }

    @Test
    fun strictDateParsingAndUtcConversionAvoidTimezoneShiftsAndValidateLeapDay() {
        val originalTz = TimeZone.getDefault()
        try {
            for (tzId in listOf("Asia/Ho_Chi_Minh", "America/New_York", "UTC")) {
                TimeZone.setDefault(TimeZone.getTimeZone(tzId))
                val leapMillis = parseStrictIsoDateUtcMillis("2024-02-29")
                assertNotNull("Expected leap day valid in $tzId", leapMillis)
                assertEquals("2024-02-29", utcMillisToIsoDate(leapMillis!!))
                assertEquals("29/02/2024", formatIsoDateVi("2024-02-29"))
                assertNull("Expected invalid 2026-02-30 rejected", parseStrictIsoDateUtcMillis("2026-02-30"))
                assertNull("Expected invalid month rejected", parseStrictIsoDateUtcMillis("2026-13-01"))
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }
}
