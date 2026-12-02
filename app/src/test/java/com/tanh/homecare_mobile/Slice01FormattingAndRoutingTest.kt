package com.tanh.homecare_mobile

import com.tanh.homecare_mobile.core.format.formatBookingServiceName
import com.tanh.homecare_mobile.core.format.formatSpecialtyLabel
import com.tanh.homecare_mobile.core.format.resolveCustomerNotificationRoute
import com.tanh.homecare_mobile.core.format.resolveMediaUrl
import com.tanh.homecare_mobile.navigation.AppRoutes
import org.junit.Assert.assertEquals
import org.junit.Test

class Slice01FormattingAndRoutingTest {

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
            AppRoutes.customerBookingDetail("bk-123"),
            resolveCustomerNotificationRoute(
                deeplink = "homecare://requests/bk-123",
                type = "BOOKING",
                body = ""
            )
        )
        assertEquals(
            AppRoutes.customerBookingDetail("bk-456"),
            resolveCustomerNotificationRoute(
                deeplink = "/bookings/bk-456",
                type = "BOOKING",
                body = ""
            )
        )
        assertEquals(
            AppRoutes.customerHome(tab = "DEVICES"),
            resolveCustomerNotificationRoute(
                deeplink = "homecare://devices/dev-789",
                type = "WARRANTY",
                body = ""
            )
        )
        assertEquals(
            AppRoutes.customerHome(tab = "ACTIVITY"),
            resolveCustomerNotificationRoute(
                deeplink = null,
                type = "ORDER_PAYMENT_SUCCEEDED",
                body = "Đơn hàng ord-1 đã thanh toán"
            )
        )
        assertEquals(
            AppRoutes.customerHome(tab = "ACTIVITY"),
            resolveCustomerNotificationRoute(
                deeplink = "homecare://unknown/something",
                type = "SYSTEM",
                body = "Thông báo hệ thống"
            )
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
}
