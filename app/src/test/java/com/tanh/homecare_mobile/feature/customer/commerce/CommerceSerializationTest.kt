package com.tanh.homecare_mobile.feature.customer.commerce

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CommerceSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    @Test
    fun testProductPageResponseDeserialization() {
        val jsonPayload = """
            {
                "success": true,
                "code": 200,
                "message": "Products retrieved",
                "data": {
                    "items": [
                        {
                            "id": "p-1",
                            "merchantId": "m-1",
                            "name": "Bộ lọc Daikin",
                            "price": {
                                "amount": "250000",
                                "currency": "VND"
                            },
                            "category": "AIR_CONDITIONER_PARTS",
                            "inStock": true
                        }
                    ],
                    "page": 1,
                    "size": 20,
                    "total": 1,
                    "totalPages": 1
                }
            }
        """.trimIndent()

        val envelope = json.decodeFromString<ApiEnvelope<PageResponse<ProductDto>>>(jsonPayload)
        assertNotNull(envelope.data)
        assertEquals(1, envelope.data?.items?.size)
        assertEquals("p-1", envelope.data?.items?.first()?.id)
        assertEquals("Bộ lọc Daikin", envelope.data?.items?.first()?.name)
    }

    @Test
    fun testServiceOfferingPageResponseDeserialization() {
        val jsonPayload = """
            {
                "success": true,
                "code": 200,
                "message": "Services retrieved",
                "data": {
                    "items": [
                        {
                            "id": "s-1",
                            "providerId": "pr-1",
                            "name": "Vệ sinh máy lạnh",
                            "referencePrice": 200000.0,
                            "category": "AC"
                        }
                    ],
                    "page": 1,
                    "size": 6,
                    "total": 1,
                    "totalPages": 1
                }
            }
        """.trimIndent()

        val envelope = json.decodeFromString<ApiEnvelope<PageResponse<ServiceOfferingItemDto>>>(jsonPayload)
        assertNotNull(envelope.data)
        assertEquals(1, envelope.data?.items?.size)
        assertEquals("s-1", envelope.data?.items?.first()?.id)
    }

    @Test
    fun testBackendProductResponseUsesUnitPriceWhenPriceObjectOmitted() {
        val jsonPayload = """
            {
                "id": "p-2",
                "merchantId": "m-1",
                "name": "Van khóa nước",
                "category": "PLUMBING",
                "unitPrice": 250000.0,
                "availableQty": 10,
                "status": "ACTIVE"
            }
        """.trimIndent()
        val dto = json.decodeFromString<ProductDto>(jsonPayload)
        assertEquals(250000L, dto.resolvedUnitPrice)
        assertEquals("250.000 ₫", dto.formattedPrice)
    }
}
