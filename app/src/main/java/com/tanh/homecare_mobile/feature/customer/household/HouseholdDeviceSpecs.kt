package com.tanh.homecare_mobile.feature.customer.household

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class HouseholdDeviceCategory(
    val code: String,
    val labelVi: String
)

val HOUSEHOLD_DEVICE_CATEGORIES = listOf(
    HouseholdDeviceCategory("AIR_CONDITIONER", "Điều hòa / Máy lạnh"),
    HouseholdDeviceCategory("WASHING_MACHINE", "Máy giặt"),
    HouseholdDeviceCategory("REFRIGERATOR", "Tủ lạnh"),
    HouseholdDeviceCategory("WATER_PURIFIER", "Máy lọc nước"),
    HouseholdDeviceCategory("WATER_HEATER", "Bình nóng lạnh"),
    HouseholdDeviceCategory("ELECTRICAL", "Điện dân dụng"),
    HouseholdDeviceCategory("PLUMBING", "Nước / Ống nước"),
    HouseholdDeviceCategory("OTHER_APPLIANCE", "Thiết bị gia dụng khác")
)

fun deviceCategoryLabelVi(deviceType: String): String {
    val normalized = deviceType.trim().uppercase(Locale.ROOT)
    HOUSEHOLD_DEVICE_CATEGORIES.firstOrNull { it.code == normalized }?.let { return it.labelVi }
    return when (normalized) {
        "MICROWAVE" -> "Lò vi sóng"
        else -> "Thiết bị gia dụng"
    }
}

data class EditableSpecsInput(
    val capacityBtuText: String = "",
    val refrigerantText: String = "",
    val loadKgText: String = "",
    val inverterChoice: Boolean? = null
)

data class SpecsBuildResult(
    val specs: Map<String, JsonPrimitive>? = null,
    val clearSpecs: Boolean = false,
    val capacityBtuError: String? = null,
    val refrigerantError: String? = null,
    val loadKgError: String? = null
) {
    val hasError: Boolean
        get() = capacityBtuError != null || refrigerantError != null || loadKgError != null
}

fun editableSpecsFromDevice(specs: Map<String, JsonPrimitive>?): EditableSpecsInput {
    if (specs == null) return EditableSpecsInput()
    val capacity = specs["cooling_capacity_btu"]?.let { prim ->
        prim.longOrNull?.toString() ?: prim.contentOrNull.orEmpty()
    }.orEmpty()
    val refrigerant = specs["refrigerant"]?.contentOrNull.orEmpty()
    val loadKg = specs["load_capacity_kg"]?.let { prim ->
        prim.longOrNull?.toString()
            ?: prim.doubleOrNull?.let { d ->
                BigDecimal.valueOf(d).stripTrailingZeros().toPlainString()
            }
            ?: prim.contentOrNull.orEmpty()
    }.orEmpty()
    val inverter = specs["inverter"]?.let { prim ->
        prim.booleanOrNull ?: when (prim.contentOrNull?.trim()?.lowercase(Locale.ROOT)) {
            "true" -> true
            "false" -> false
            else -> null
        }
    }
    return EditableSpecsInput(
        capacityBtuText = capacity,
        refrigerantText = refrigerant,
        loadKgText = loadKg,
        inverterChoice = inverter
    )
}

fun buildMergedDeviceSpecs(
    deviceType: String,
    originalSpecs: Map<String, JsonPrimitive>?,
    input: EditableSpecsInput,
    isEdit: Boolean
): SpecsBuildResult {
    val typeUpper = deviceType.trim().uppercase(Locale.ROOT)
    val merged = linkedMapOf<String, JsonPrimitive>()
    originalSpecs?.forEach { (k, v) -> merged[k] = v }

    var btuError: String? = null
    var refError: String? = null
    var loadError: String? = null

    if (typeUpper == "AIR_CONDITIONER") {
        val rawBtu = input.capacityBtuText.trim()
        if (rawBtu.isEmpty()) {
            merged.remove("cooling_capacity_btu")
        } else {
            val parsedBtu = rawBtu.toLongOrNull()
            if (parsedBtu == null || parsedBtu <= 0L) {
                btuError = "Công suất làm lạnh (BTU) phải là số nguyên dương."
            } else {
                merged["cooling_capacity_btu"] = JsonPrimitive(parsedBtu)
            }
        }

        val rawRef = input.refrigerantText.trim()
        if (rawRef.isEmpty()) {
            merged.remove("refrigerant")
        } else if (rawRef.length > 120) {
            refError = "Loại gas không được vượt quá 120 ký tự."
        } else {
            merged["refrigerant"] = JsonPrimitive(rawRef.uppercase(Locale.ROOT))
        }
    }

    if (typeUpper == "WASHING_MACHINE") {
        val rawKg = input.loadKgText.trim().replace(',', '.')
        if (rawKg.isEmpty()) {
            merged.remove("load_capacity_kg")
        } else {
            val parsedKg = rawKg.toDoubleOrNull()
            if (parsedKg == null || !parsedKg.isFinite() || parsedKg <= 0.0) {
                loadError = "Khối lượng giặt (kg) phải lớn hơn 0."
            } else {
                val stripped = BigDecimal.valueOf(parsedKg).stripTrailingZeros()
                val prim = if (stripped.scale() <= 0) {
                    JsonPrimitive(stripped.longValueExact())
                } else {
                    JsonPrimitive(stripped.toDouble())
                }
                merged["load_capacity_kg"] = prim
            }
        }
    }

    if (typeUpper == "AIR_CONDITIONER" || typeUpper == "WASHING_MACHINE") {
        if (input.inverterChoice != null) {
            merged["inverter"] = JsonPrimitive(input.inverterChoice)
        } else {
            merged.remove("inverter")
        }
    }

    if (btuError != null || refError != null || loadError != null) {
        return SpecsBuildResult(
            capacityBtuError = btuError,
            refrigerantError = refError,
            loadKgError = loadError
        )
    }

    if (merged.size > 20) {
        return SpecsBuildResult(
            capacityBtuError = "Số lượng thông số kỹ thuật vượt quá giới hạn 20 mục."
        )
    }

    if (!isEdit) {
        return SpecsBuildResult(
            specs = merged.takeIf { it.isNotEmpty() },
            clearSpecs = false
        )
    }

    val hadOriginal = !originalSpecs.isNullOrEmpty()
    return when {
        merged.isEmpty() && hadOriginal -> SpecsBuildResult(specs = null, clearSpecs = true)
        merged.isEmpty() -> SpecsBuildResult(specs = null, clearSpecs = false)
        merged == (originalSpecs ?: emptyMap<String, JsonPrimitive>()) -> SpecsBuildResult(specs = null, clearSpecs = false)
        else -> SpecsBuildResult(specs = merged, clearSpecs = false)
    }
}

fun formatKnownDeviceSpecs(specs: Map<String, JsonPrimitive>?): List<Pair<String, String>> {
    if (specs.isNullOrEmpty()) return emptyList()
    val viFormat = NumberFormat.getIntegerInstance(Locale.GERMANY)
    val rows = mutableListOf<Pair<String, String>>()

    specs["cooling_capacity_btu"]?.let { prim ->
        val num = prim.longOrNull ?: prim.doubleOrNull?.toLong()
        if (num != null && num > 0L) {
            rows += "Công suất làm lạnh" to "${viFormat.format(num)} BTU"
        }
    }
    specs["refrigerant"]?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let { ref ->
        rows += "Loại gas" to ref
    }
    specs["load_capacity_kg"]?.let { prim ->
        val text = prim.longOrNull?.toString() ?: prim.doubleOrNull?.takeIf { it.isFinite() && it > 0.0 }?.let { d ->
            BigDecimal.valueOf(d).stripTrailingZeros().toPlainString()
        }
        if (!text.isNullOrBlank()) {
            rows += "Khối lượng giặt" to "$text kg"
        }
    }
    specs["inverter"]?.let { prim ->
        val flag = prim.booleanOrNull ?: when (prim.contentOrNull?.trim()?.lowercase(Locale.ROOT)) {
            "true" -> true
            "false" -> false
            else -> null
        }
        if (flag != null) {
            rows += "Công nghệ Inverter" to if (flag) "Có" else "Không"
        }
    }
    return rows
}

private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

fun parseStrictIsoDateUtcMillis(iso: String?): Long? {
    val trimmed = iso?.trim().orEmpty()
    if (!ISO_DATE_REGEX.matches(trimmed)) return null
    return runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        fmt.parse(trimmed)?.time
    }.getOrNull()
}

fun utcMillisToIsoDate(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(millis)
}

fun formatIsoDateVi(iso: String?): String? {
    val millis = parseStrictIsoDateUtcMillis(iso) ?: return null
    val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(millis)
}
