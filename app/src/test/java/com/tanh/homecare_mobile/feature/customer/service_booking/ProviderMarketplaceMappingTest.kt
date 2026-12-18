package com.tanh.homecare_mobile.feature.customer.service_booking

import com.tanh.homecare_mobile.core.network.HomeCareApiClient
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

    @Test
    fun serviceOfferingDtoDecodesStructuredDynamicAttributeDetails() {
        val raw = """
            {
              "id": "22222222-2222-2222-2222-222222222222",
              "providerId": "11111111-1111-1111-1111-111111111111",
              "providerName": "Điện Lạnh Minh Tâm",
              "name": "Vệ sinh điều hòa tiêu chuẩn",
              "category": "AC_CLEANING_MAINTENANCE",
              "basePrice": 250000,
              "estimatedDurationMinutes": 60,
              "active": true,
              "publicationStatus": "PUBLISHED",
              "attributeDetails": [
                {
                  "code": "capacity_btu",
                  "label": "Công suất máy tối đa",
                  "fieldType": "NUMBER",
                  "value": 18000,
                  "displayValue": "18.000 BTU",
                  "unit": "BTU"
                }
              ]
            }
        """.trimIndent()

        val dto = json.decodeFromString(ServiceOfferingDto.serializer(), raw)
        assertEquals(1, dto.attributeDetails.size)
        assertEquals("Công suất máy tối đa", dto.attributeDetails.first().label)
        assertEquals("18.000 BTU", dto.attributeDetails.first().displayValue)
    }

    @Test
    fun serviceOfferingDtoDecodesCompatibilitySpec() {
        val raw = """
            {
              "id": "33333333-3333-3333-3333-333333333333",
              "providerId": "11111111-1111-1111-1111-111111111111",
              "name": "Bảo dưỡng Daikin",
              "category": "AC_CLEANING_MAINTENANCE",
              "basePrice": 300000,
              "compatibilityMode": "RESTRICTED",
              "deviceCompatibility": {
                "supportedDeviceTypes": ["AIR_CONDITIONER"],
                "supportedBrands": ["Daikin", "Panasonic"],
                "attributeRules": [
                  {"specKey": "cooling_capacity_btu", "linkedFieldCode": "capacity_btu", "comparator": "LTE_LINKED"}
                ]
              }
            }
        """.trimIndent()

        val dto = json.decodeFromString(ServiceOfferingDto.serializer(), raw)
        assertEquals("RESTRICTED", dto.compatibilityMode)
        assertEquals(listOf("AIR_CONDITIONER"), dto.deviceCompatibility?.supportedDeviceTypes)
        assertEquals(listOf("Daikin", "Panasonic"), dto.deviceCompatibility?.supportedBrands)
        assertEquals("capacity_btu", dto.deviceCompatibility?.attributeRules?.first()?.linkedFieldCode)
    }

    @Test
    fun serviceOfferingDtoCoercesNullCompatibilityListsFromLiveBackend() {
        val raw = """
            {
              "id": "92e592b6-054c-4fba-9618-e0b1d00126b3",
              "providerId": "cca44bb6-c9ab-43ca-9a49-7b806f6cea93",
              "providerName": "Org Test2",
              "name": "Bảo dưỡng máy lạnh 2",
              "category": "AC_CLEANING_MAINTENANCE",
              "basePrice": 300000,
              "compatibilityMode": "NOT_APPLICABLE",
              "deviceCompatibility": {
                "supportedDeviceTypes": null,
                "supportedBrands": null,
                "attributeRules": null
              }
            }
        """.trimIndent()

        val dto = HomeCareApiClient.json
            .decodeFromString(ServiceOfferingDto.serializer(), raw)
        assertTrue(dto.deviceCompatibility?.supportedDeviceTypes.isNullOrEmpty())
        assertTrue(dto.deviceCompatibility?.supportedBrands.isNullOrEmpty())
        assertTrue(dto.deviceCompatibility?.attributeRules.isNullOrEmpty())
    }
}
