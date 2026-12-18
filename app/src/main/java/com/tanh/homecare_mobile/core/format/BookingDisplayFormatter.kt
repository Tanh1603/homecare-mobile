package com.tanh.homecare_mobile.core.format

import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto

@Volatile
private var dynamicCategoryLabels: Map<String, String> = emptyMap()

@Volatile
private var dynamicCategoryIcons: Map<String, String> = emptyMap()

/**
 * Fallback labels only for legacy/historical category codes before the DB catalog
 * finishes loading or when formatting inactive historical records.
 */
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
    "WASHING_MACHINE" to "Sửa chữa máy giặt",
    "WATER_PURIFIER" to "Lọc nước",
    "AIR_CONDITIONER" to "Máy lạnh",
    "AC" to "Máy lạnh"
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

internal fun updateDynamicServiceCategories(categories: List<ServiceCategoryDto>) {
    val updatedLabels = buildMap(categories.size) {
        categories.forEach { cat ->
            val code = cat.code.trim().uppercase()
            val name = cat.name.trim()
            if (code.isNotEmpty() && name.isNotEmpty()) {
                put(code, name)
            }
        }
    }
    val updatedIcons = buildMap(categories.size) {
        categories.forEach { cat ->
            val code = cat.code.trim().uppercase()
            val icon = cat.iconKey?.trim()?.takeIf { it.isNotEmpty() }
                ?: cat.iconName?.trim()?.takeIf { it.isNotEmpty() }
            if (code.isNotEmpty() && icon != null) {
                put(code, icon)
            }
        }
    }
    dynamicCategoryLabels = updatedLabels
    dynamicCategoryIcons = updatedIcons
}

fun resolveServiceCategoryIconKey(categoryCode: String?): String? {
    val code = categoryCode?.trim()?.uppercase().orEmpty()
    return if (code.isEmpty()) null else dynamicCategoryIcons[code]
}

internal fun clearDynamicServiceCategories() {
    dynamicCategoryLabels = emptyMap()
}

private fun resolveCategoryLabel(code: String): String? {
    val upper = code.trim().uppercase()
    if (upper.isEmpty()) return null
    return dynamicCategoryLabels[upper] ?: SERVICE_CATEGORY_LABELS[upper]
}

internal fun formatBookingServiceName(rawName: String?, purpose: String? = null): String {
    val trimmed = rawName?.trim().orEmpty()
    if (trimmed.isNotBlank()) {
        resolveCategoryLabel(trimmed)?.let { return it }
        RAW_WITH_PURPOSE_REGEX.matchEntire(trimmed)?.let { match ->
            val category = match.groupValues[1]
            val parsedPurpose = match.groupValues[2]
            resolveCategoryLabel(category)?.let { return it }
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
    return resolveCategoryLabel(trimmed) ?: trimmed
}

internal fun formatPartSourceLabel(code: String?): String? = when (code?.trim()?.uppercase()) {
    null, "" -> null
    "CUSTOMER_SUPPLIED" -> "Khách tự chuẩn bị"
    "PROVIDER_STOCK" -> "Kho đơn vị cung cấp"
    "HOMECARE_ORDER" -> "Đơn hàng HomeCare"
    "WORKMANSHIP" -> "Vật tư thi công"
    else -> "Nguồn khác"
}

internal fun formatPartsWarrantyStatusLabel(code: String?): String? = when (code?.trim()?.uppercase()) {
    null, "" -> null
    "AVAILABLE" -> "Có bảo hành linh kiện"
    "NONE" -> "Không bảo hành riêng"
    "UNVERIFIED" -> "Chưa xác minh bảo hành"
    else -> "Đang cập nhật"
}

internal fun formatWarrantyCategoryLabel(code: String?): String = when (code?.trim()?.uppercase()) {
    "PRODUCT_MANUFACTURER" -> "Bảo hành hãng"
    "WORKMANSHIP" -> "Bảo hành tay nghề"
    "PARTS" -> "Bảo hành linh kiện"
    else -> "Yêu cầu bảo hành"
}

internal fun formatWarrantyClaimStatusLabel(code: String?): String = when (code?.trim()?.uppercase()) {
    "SUBMITTED" -> "Đã gửi yêu cầu"
    "PENDING_VERIFICATION" -> "Chờ xác minh"
    "VERIFIED" -> "Đã xác minh"
    "ACCEPTED" -> "Đã tiếp nhận"
    "REJECTED" -> "Từ chối"
    "CLOSED" -> "Đã đóng"
    else -> "Đang xử lý"
}
