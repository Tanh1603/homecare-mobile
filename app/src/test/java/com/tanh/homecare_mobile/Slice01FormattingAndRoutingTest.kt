package com.tanh.homecare_mobile

import com.tanh.homecare_mobile.core.format.clearDynamicServiceCategories
import com.tanh.homecare_mobile.core.format.formatBookingServiceName
import com.tanh.homecare_mobile.core.format.formatPartSourceLabel
import com.tanh.homecare_mobile.core.format.formatPartsWarrantyStatusLabel
import com.tanh.homecare_mobile.core.format.formatSpecialtyLabel
import com.tanh.homecare_mobile.core.format.formatWarrantyCategoryLabel
import com.tanh.homecare_mobile.core.format.formatWarrantyClaimStatusLabel
import com.tanh.homecare_mobile.core.format.updateDynamicServiceCategories
import com.tanh.homecare_mobile.core.media.resolveMediaUrl
import com.tanh.homecare_mobile.core.notification.resolveCustomerNotificationRoute
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.navigation.AppRoutes
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class Slice01FormattingAndRoutingTest {

    @After
    fun resetCategories() {
        clearDynamicServiceCategories()
    }

    @Test
    fun dynamicCategoryRegistryResolvesCustomCodesBeforeFallback() {
        updateDynamicServiceCategories(
            listOf(
                ServiceCategoryDto(
                    id = "cat-solar",
                    code = "SOLAR_PANEL_CARE",
                    name = "Bảo trì điện mặt trời"
                )
            )
        )
        assertEquals("Bảo trì điện mặt trời", formatBookingServiceName("SOLAR_PANEL_CARE"))
        assertEquals("Bảo trì điện mặt trời", formatSpecialtyLabel("SOLAR_PANEL_CARE"))

        updateDynamicServiceCategories(emptyList())
        assertEquals("Dịch vụ kỹ thuật tại nhà", formatBookingServiceName("SOLAR_PANEL_CARE"))
        assertEquals("SOLAR_PANEL_CARE", formatSpecialtyLabel("SOLAR_PANEL_CARE"))
        assertEquals("Sửa chữa ống nước", formatBookingServiceName("PLUMBING"))

        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString<ServiceCategoryDto>(
            """
            {
              "id": "cat-solar",
              "code": "SOLAR_PANEL_CARE",
              "name": "Bảo trì điện mặt trời",
              "riskLevel": "MEDIUM",
              "requiresQualification": true,
              "requirements": [
                {"id": "r1", "credentialTypeId": "ct1", "credentialTypeCode": "ELEC", "credentialTypeName": "An toàn điện"}
              ]
            }
            """.trimIndent()
        )
        assertEquals("MEDIUM", decoded.riskLevel)
        assertEquals(true, decoded.requiresQualification)
    }

    @Test
    fun formatBookingServiceNameMapsRawEnumCodesToVietnameseAndPreservesLocalizedNames() {
        assertEquals("Vệ sinh & bảo dưỡng máy lạnh", formatBookingServiceName("AC_CLEANING_MAINTENANCE"))
        assertEquals("Sửa chữa điện", formatBookingServiceName("ELECTRICAL_REPAIR"))
        assertEquals("Sửa chữa ống nước", formatBookingServiceName("PLUMBING"))
        assertEquals("Sửa chữa thiết bị gia dụng", formatBookingServiceName("APPLIANCE_REPAIR"))
        assertEquals("Bảo dưỡng bình nóng lạnh", formatBookingServiceName("WATER_HEATER"))
        assertEquals("Sửa chữa tủ lạnh", formatBookingServiceName("REFRIGERATOR"))
        assertEquals("Sửa chữa máy giặt", formatBookingServiceName("WASHING_MACHINE"))
        assertEquals("Khảo sát kỹ thuật tại nhà", formatBookingServiceName(null, purpose = "DIAGNOSTIC"))
        assertEquals("Vệ sinh máy lạnh tiêu chuẩn", formatBookingServiceName("Vệ sinh máy lạnh tiêu chuẩn"))
    }

    @Test
    fun formatSpecialtyLabelMapsTechnicianSpecialtyEnums() {
        assertEquals("Vệ sinh & bảo dưỡng máy lạnh", formatSpecialtyLabel("AC_CLEANING_MAINTENANCE"))
        assertEquals("Sửa chữa điện", formatSpecialtyLabel("ELECTRICAL"))
        assertEquals("Điện lạnh dân dụng", formatSpecialtyLabel("Điện lạnh dân dụng"))
    }

    @Test
    fun resolveCustomerNotificationRouteHandlesAllSupportedDeeplinksAndFallbacks() {
        assertEquals(
            "${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/sr-123",
            resolveCustomerNotificationRoute("homecare://requests/sr-123")
        )
        assertEquals(
            AppRoutes.customerBookingDetail("bk-456"),
            resolveCustomerNotificationRoute("/bookings/bk-456")
        )
        assertEquals(
            AppRoutes.customerHome(tab = "ACTIVITY"),
            resolveCustomerNotificationRoute("homecare://bookings/bk-456/extra")
        )
        assertEquals(
            AppRoutes.customerHome(tab = "DEVICES"),
            resolveCustomerNotificationRoute("homecare://devices/dev-789")
        )
        assertEquals(
            AppRoutes.customerHome(tab = "ACTIVITY"),
            resolveCustomerNotificationRoute(null)
        )
        assertEquals(
            AppRoutes.customerHome(tab = "ACTIVITY"),
            resolveCustomerNotificationRoute("homecare://unknown/something")
        )
    }

    @Test
    fun resolveMediaUrlPrependsGatewayBaseOnlyForRelativePaths() {
        assertEquals(
            "https://gateway.example.com/api/v1/bookings/work-evidence/local/bookings/1/a.jpg",
            resolveMediaUrl(
                rawUrl = "/api/v1/bookings/work-evidence/local/bookings/1/a.jpg",
                apiBaseUrl = "https://gateway.example.com/api/"
            )
        )
        assertEquals(
            "https://cdn.example.com/signed.jpg",
            resolveMediaUrl(
                rawUrl = "https://cdn.example.com/signed.jpg",
                apiBaseUrl = "https://gateway.example.com/api/"
            )
        )
    }

    @Test
    fun formatPartAndWarrantyEnumsMapToClearVietnameseLabels() {
        assertEquals("Kho đơn vị cung cấp", formatPartSourceLabel("PROVIDER_STOCK"))
        assertEquals("Đơn hàng HomeCare", formatPartSourceLabel("HOMECARE_ORDER"))
        assertEquals("Khách tự chuẩn bị", formatPartSourceLabel("CUSTOMER_SUPPLIED"))
        assertEquals("Có bảo hành linh kiện", formatPartsWarrantyStatusLabel("AVAILABLE"))
        assertEquals("Chưa xác minh bảo hành", formatPartsWarrantyStatusLabel("UNVERIFIED"))
        assertEquals("Bảo hành tay nghề", formatWarrantyCategoryLabel("WORKMANSHIP"))
        assertEquals("Bảo hành hãng", formatWarrantyCategoryLabel("PRODUCT_MANUFACTURER"))
        assertEquals("Chờ xác minh", formatWarrantyClaimStatusLabel("PENDING_VERIFICATION"))
        assertEquals("Đã tiếp nhận", formatWarrantyClaimStatusLabel("ACCEPTED"))
    }
}
