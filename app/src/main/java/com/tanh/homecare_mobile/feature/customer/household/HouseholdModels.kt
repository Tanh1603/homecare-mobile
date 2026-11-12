package com.tanh.homecare_mobile.feature.customer.household

import kotlinx.serialization.Serializable

@Serializable
data class HouseholdDto(
    val id: String,
    val name: String,
    val address: String,
    val timezone: String? = "Asia/Ho_Chi_Minh"
)

@Serializable
data class CreateHouseholdRequest(
    val name: String,
    val address: String,
    val timezone: String = "Asia/Ho_Chi_Minh"
)

@Serializable
data class DeviceDto(
    val id: String,
    val householdId: String,
    val name: String,
    val deviceType: String, // AIR_CONDITIONER, REFRIGERATOR, WASHING_MACHINE, WATER_PURIFIER, FAN, OTHER
    val brand: String,
    val model: String,
    val serialNumber: String? = null,
    val purchaseDate: String? = null,
    val status: String = "ACTIVE"
) {
    val displayTypeVi: String
        get() = when (deviceType) {
            "AIR_CONDITIONER" -> "Điều hòa / Máy lạnh"
            "REFRIGERATOR" -> "Tủ lạnh"
            "WASHING_MACHINE" -> "Máy giặt"
            "WATER_PURIFIER" -> "Máy lọc nước"
            "WATER_HEATER" -> "Bình nóng lạnh"
            "MICROWAVE" -> "Lò vi sóng"
            else -> "Thiết bị điện tử"
        }
}

@Serializable
data class CreateDeviceRequest(
    val householdId: String,
    val name: String,
    val deviceType: String,
    val brand: String,
    val model: String,
    val serialNumber: String? = null,
    val purchaseDate: String? = null
)

@Serializable
data class WarrantyDto(
    val id: String,
    val deviceId: String,
    val organizationId: String? = null,
    val orderId: String? = null,
    val orderLineId: String? = null,
    val productId: String? = null,
    val source: String? = "MANUAL", // ORDER_AUTO_ACTIVATED, MANUAL
    val providerName: String,
    val startsOn: String? = null,
    val endsOn: String? = null,
    val notes: String? = null,
    val documentUrl: String? = null,
    val status: String = "ACTIVE" // ACTIVE, EXPIRED, VOID
) {
    val isAutoActivated: Boolean
        get() = source == "ORDER_AUTO_ACTIVATED"

    val isActive: Boolean
        get() = status == "ACTIVE"
}

@Serializable
data class CareRecordDto(
    val id: String,
    val deviceId: String,
    val kind: String = "MAINTENANCE", // REPAIR, MAINTENANCE, INSPECTION
    val title: String,
    val notes: String? = null,
    val occurredAt: String? = null,
    val bookingId: String? = null
) {
    val displayKindVi: String
        get() = when (kind) {
            "REPAIR" -> "Sửa chữa sự cố"
            "MAINTENANCE" -> "Bảo dưỡng định kỳ"
            "INSPECTION" -> "Kiểm tra kỹ thuật"
            else -> "Chăm sóc thiết bị"
        }
}

@Serializable
data class MaintenanceScheduleDto(
    val id: String,
    val deviceId: String,
    val title: String,
    val cadenceMonths: Int? = 6,
    val dueOn: String? = null,
    val status: String = "PENDING" // PENDING, OVERDUE, COMPLETED
) {
    val isOverdue: Boolean
        get() = status == "OVERDUE"
}
