package com.tanh.homecare_mobile.core.notification

import com.tanh.homecare_mobile.navigation.AppRoutes
import java.net.URI

internal fun resolveCustomerNotificationRoute(
    deeplink: String?,
    eventType: String? = null
): String {
    val link = deeplink?.trim().orEmpty()
    val uri = if (link.isNotEmpty()) runCatching { URI(link) }.getOrNull() else null
    if (uri != null) {
        val segments = (uri.path ?: "").split('/').filter(String::isNotBlank)
        val customScheme = uri.scheme.equals("homecare", ignoreCase = true) && !uri.host.isNullOrBlank()
        val target = if (customScheme) uri.host else segments.firstOrNull()
        val id = if (customScheme) segments.firstOrNull() else segments.getOrNull(1)
        val subRoute = if (customScheme) segments.getOrNull(1) else segments.getOrNull(2)

        if (!id.isNullOrBlank()) {
            return when (target?.lowercase()) {
                "devices", "warranties" -> if (subRoute == null) AppRoutes.customerHome(tab = "DEVICES") else AppRoutes.customerHome(tab = "ACTIVITY")
                "requests", "quotations" -> if (subRoute == null) "${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/$id" else AppRoutes.customerHome(tab = "ACTIVITY")
                "bookings" -> when {
                    subRoute == null -> AppRoutes.customerBookingDetail(id)
                    subRoute.equals("quotation", ignoreCase = true) -> "${AppRoutes.CUSTOMER_QUOTATION_REVIEW}/$id"
                    else -> AppRoutes.customerHome(tab = "ACTIVITY")
                }
                "orders", "returns", "disputes" -> AppRoutes.customerHome(tab = "ACTIVITY")
                else -> AppRoutes.customerHome(tab = "ACTIVITY")
            }
        }
    }

    val upperType = eventType?.uppercase().orEmpty()
    return when {
        upperType.contains("WARRANTY") || upperType.contains("DEVICE") ->
            AppRoutes.customerHome(tab = "DEVICES")
        else -> AppRoutes.customerHome(tab = "ACTIVITY")
    }
}
