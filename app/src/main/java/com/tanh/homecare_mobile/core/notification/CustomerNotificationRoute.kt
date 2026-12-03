package com.tanh.homecare_mobile.core.notification

import com.tanh.homecare_mobile.navigation.AppRoutes
import java.net.URI

internal fun resolveCustomerNotificationRoute(deeplink: String?): String {
    val link = deeplink?.trim().orEmpty()
    val uri = runCatching { URI(link) }.getOrNull()
        ?: return AppRoutes.customerHome(tab = "ACTIVITY")
    val segments = (uri.path ?: "").split('/').filter(String::isNotBlank)
    val customScheme = uri.scheme.equals("homecare", ignoreCase = true) && uri.host != null
    val target = if (customScheme) uri.host else segments.firstOrNull()
    val expectedSegments = if (customScheme) 1 else 2
    if (segments.size != expectedSegments) {
        return AppRoutes.customerHome(tab = "ACTIVITY")
    }
    val id = (if (customScheme) segments.firstOrNull() else segments.getOrNull(1))
        ?.takeIf { it.isNotBlank() }
        ?: return AppRoutes.customerHome(tab = "ACTIVITY")

    return when (target?.lowercase()) {
        "devices" -> AppRoutes.customerHome(tab = "DEVICES")
        "requests", "quotations" -> "${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/$id"
        "bookings" -> AppRoutes.customerBookingDetail(id)
        else -> AppRoutes.customerHome(tab = "ACTIVITY")
    }
}
