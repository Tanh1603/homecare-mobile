package com.tanh.homecare_mobile.core.format

import com.tanh.homecare_mobile.navigation.AppRoutes
import java.net.URI

private val SERVICE_CATEGORY_LABELS = mapOf(
    "AC_CLEANING_MAINTENANCE" to "Vệ sinh & bảo dưỡng máy lạnh",
    "AC_REPAIR_INSTALL" to "Sửa chữa & lắp đặt máy lạnh",
    "ELECTRICAL_REPAIR" to "Sửa chữa điện",
    "ELECTRICAL" to "Sửa chữa điện",
    "PLUMBING" to "Sửa chữa ống nước",
    "APPLIANCE_REPAIR" to "Sửa chữa thiết bị gia dụng",
    "WATER_HEATER" to "Bảo dưỡng bình nóng lạnh",
    "WATER_HEATER_GAS" to "Bảo dưỡng bình nóng lạnh & gas",
    "REFRIGERATOR" to "Sửa chữa tủ lạnh",
    "WASHING_MACHINE" to "Sửa chữa máy giặt"
)

private val PURPOSE_LABELS = mapOf(
    "DIAGNOSTIC" to "Khảo sát kỹ thuật tại nhà",
    "REPAIR" to "Sửa chữa kỹ thuật tại nhà",
    "INSTALLATION" to "Lắp đặt thiết bị tại nhà",
    "REPLACEMENT" to "Thay thế linh kiện",
    "WARRANTY_REWORK" to "Xử lý bảo hành"
)

private val RAW_WITH_PURPOSE_REGEX = Regex("""^([A-Z][A-Z0-9_]*)\s*\(([A-Z_]+)\)$""")
private val RAW_CODE_REGEX = Regex("""^[A-Z][A-Z0-9_]{2,}$""")

internal fun formatBookingServiceName(rawName: String?, purpose: String? = null): String {
    val trimmed = rawName?.trim().orEmpty()
    if (trimmed.isNotBlank()) {
        SERVICE_CATEGORY_LABELS[trimmed]?.let { return it }
        RAW_WITH_PURPOSE_REGEX.matchEntire(trimmed)?.let { match ->
            val category = match.groupValues[1]
            val parsedPurpose = match.groupValues[2]
            SERVICE_CATEGORY_LABELS[category]?.let { return it }
            PURPOSE_LABELS[parsedPurpose]?.let { return it }
        }
        if (!RAW_CODE_REGEX.matches(trimmed)) {
            return trimmed
        }
    }
    val normalizedPurpose = purpose?.trim()?.uppercase().orEmpty()
    return PURPOSE_LABELS[normalizedPurpose] ?: "Dịch vụ kỹ thuật tại nhà"
}

internal fun formatSpecialtyLabel(code: String?): String {
    val trimmed = code?.trim().orEmpty()
    if (trimmed.isBlank()) return ""
    return SERVICE_CATEGORY_LABELS[trimmed] ?: trimmed
}

internal fun resolveMediaUrl(rawUrl: String, apiBaseUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank() || trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    if (!trimmed.startsWith("/")) return trimmed
    val origin = runCatching {
        val uri = URI(apiBaseUrl)
        val authority = uri.rawAuthority ?: return@runCatching ""
        val scheme = uri.scheme ?: "https"
        "$scheme://$authority"
    }.getOrDefault("")
    return if (origin.isNotBlank()) "$origin$trimmed" else trimmed
}

internal fun resolveCustomerNotificationRoute(
    deeplink: String?,
    type: String?,
    body: String
): String {
    val link = deeplink?.trim().orEmpty()
    if (link.contains("/devices/") || link.startsWith("homecare://devices")) {
        return AppRoutes.customerHome(tab = "DEVICES")
    }
    if (link.contains("/requests/") || link.contains("/bookings/")) {
        val id = link.substringAfterLast("/").substringBefore("?").trim()
        if (id.isNotBlank()) {
            return AppRoutes.customerBookingDetail(id)
        }
    }
    val normalizedType = type?.trim()?.uppercase().orEmpty()
    if (normalizedType.startsWith("BOOKING") || normalizedType.startsWith("DISPUTE")) {
        if (body.contains("#")) {
            val id = body.substringAfter("#").trim().takeWhile { it.isLetterOrDigit() || it == '-' }
            if (id.isNotBlank()) return AppRoutes.customerBookingDetail(id)
        }
    }
    return AppRoutes.customerHome(tab = "ACTIVITY")
}
