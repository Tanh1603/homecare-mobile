package com.tanh.homecare_mobile.feature.customer.service_booking

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderMarketplaceMappingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun providerDtoDecodesPublicProfileFieldsWithoutPrivatePhoneFallback() {
        val raw = """
            {
              "id": "11111111-1111-1111-1111-111111111111",
              "name": "Điện Lạnh Minh Tâm",
              "city": "TP. Hồ Chí Minh",
              "phone": null,
              "ratingAvg": 4.9,
              "reviewCount": 14,
              "status": "ACTIVE",
              "logoUrl": "/api/v1/media/logo-1/public",
              "coverUrl": "/api/v1/media/cover-1/public",
              "shortIntro": "Bảo trì điều hòa dân dụng",
              "detailedDescription": "Đội ngũ kỹ thuật đạt chuẩn",
              "publicPhone": null,
              "publicEmail": "support@minhtam.vn",
              "identityVerified": true,
              "verifiedCategories": [
                {"code": "AC_REPAIR_INSTALL", "name": "Sửa điều hòa"}
              ],
              "coverageAreas": [
                {"locationCode": "79", "level": "PROVINCE", "active": true}
              ]
            }
        """.trimIndent()

        val dto = json.decodeFromString(ProviderDto.serializer(), raw)
        assertNull(dto.phone)
        assertNull(dto.publicPhone)
        assertTrue(dto.identityVerified)
        assertEquals(14, dto.reviewCount)
        assertEquals("Sửa điều hòa", dto.verifiedCategories.first().name)
        assertEquals("79", dto.coverageAreas.first().locationCode)
    }
}
