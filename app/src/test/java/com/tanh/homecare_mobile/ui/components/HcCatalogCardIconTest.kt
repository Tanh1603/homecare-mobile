package com.tanh.homecare_mobile.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.WaterDrop
import com.tanh.homecare_mobile.core.format.resolveServiceCategoryIconKey
import com.tanh.homecare_mobile.core.format.updateDynamicServiceCategories
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HcCatalogCardIconTest {

    @Test
    fun resolvesIconKeyDynamicallyFromApiAndDefaultsToBuild() {
        updateDynamicServiceCategories(
            listOf(
                ServiceCategoryDto(id = "1", code = "CUSTOM_NEW", name = "Mới", iconName = "wrench", iconKey = "ac_unit"),
                ServiceCategoryDto(id = "2", code = "LEGACY_ICON", name = "Cũ", iconName = "droplets")
            )
        )

        assertEquals("ac_unit", resolveServiceCategoryIconKey("CUSTOM_NEW"))
        assertEquals("droplets", resolveServiceCategoryIconKey("legacy_icon"))
        assertNull(resolveServiceCategoryIconKey("UNKNOWN_CODE"))

        assertEquals(Icons.Default.AcUnit, resolveCategoryIconVector("wind"))
        assertEquals(Icons.Default.AcUnit, resolveCategoryIconVector("ac_unit"))
        assertEquals(Icons.Default.WaterDrop, resolveCategoryIconVector("droplets"))
        assertEquals(Icons.Default.Build, resolveCategoryIconVector("not_mapped"))
        assertEquals(Icons.Default.Build, resolveCategoryIconVector(null))
    }
}
