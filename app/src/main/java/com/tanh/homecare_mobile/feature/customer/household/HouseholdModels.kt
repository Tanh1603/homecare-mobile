package com.tanh.homecare_mobile.feature.customer.household

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class HouseholdDto(
    val id: String,
    val name: String,
    val address: String,
    val timezone: String? = "Asia/Ho_Chi_Minh",
    val defaultServiceAddressId: String? = null
)

@Serializable
data class CreateHouseholdRequest(
    val name: String,
    val address: String? = null,
    val timezone: String = "Asia/Ho_Chi_Minh",
    val defaultServiceAddressId: String? = null
)

@Serializable
data class LocationDto(
    val officialCode: String,
    val name: String,
    val level: String,
    val codename: String = "",
    val divisionType: String = "",
    val phoneCode: Int? = null,
    val parentCode: String? = null
)

@Serializable
data class UserAddressDto(
    val id: String,
    val label: String,
    val recipientName: String,
    val phoneNumber: String,
    val addressLine: String,
    val wardCode: String,
    val wardName: String,
    val provinceCode: String,
    val provinceName: String,
    val formattedAddress: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val defaultShipping: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class CreateUserAddressRequest(
    val label: String,
    val recipientName: String,
    val phoneNumber: String,
    val addressLine: String,
    val locationCode: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val defaultShipping: Boolean = false
)

@Serializable
data class UpdateUserAddressRequest(
    val label: String? = null,
    val recipientName: String? = null,
    val phoneNumber: String? = null,
    val addressLine: String? = null,
    val locationCode: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Serializable
data class AssignHouseholdServiceAddressRequest(
    val addressId: String
)

@Serializable
data class DeviceDto(
    val id: String,
    val householdId: String,
    val name: String,
    val deviceType: String, // AIR_CONDITIONER, REFRIGERATOR, WASHING_MACHINE, WATER_PURIFIER, WATER_HEATER, ELECTRICAL, PLUMBING, OTHER_APPLIANCE
    val brand: String,
    val model: String? = null,
    val serialNumber: String? = null,
    val purchaseDate: String? = null,
    val status: String = "ACTIVE",
    val originSource: String = "MANUAL",
    val archivedAt: String? = null,
    val specs: Map<String, JsonPrimitive>? = null
) {
    val isArchived: Boolean
        get() = status.equals("ARCHIVED", ignoreCase = true)

    val isManualOrigin: Boolean
        get() = originSource.equals("MANUAL", ignoreCase = true)

    val displayTypeVi: String
        get() = when (deviceType) {
            "AIR_CONDITIONER" -> "Điều hòa / Máy lạnh"
            "REFRIGERATOR" -> "Tủ lạnh"
            "WASHING_MACHINE" -> "Máy giặt"
            "WATER_PURIFIER" -> "Máy lọc nước"
            "WATER_HEATER" -> "Bình nóng lạnh"
            "ELECTRICAL" -> "Điện dân dụng"
            "PLUMBING" -> "Nước / Ống nước"
            "MICROWAVE" -> "Lò vi sóng"
            else -> "Thiết bị gia dụng"
        }
}

@Serializable
data class DeviceRemovalResponse(
    val outcome: String, // ARCHIVED or DELETED
    val device: DeviceDto? = null
)

@Serializable
data class DeviceLifecycleDto(
    val deviceId: String,
    val householdId: String,
    val ownerProfileId: String? = null,
    val name: String,
    val deviceType: String,
    val brand: String,
    val model: String? = null,
    val serialNumber: String? = null,
    val installationStatus: String? = null,
    val installationCompletedAt: String? = null,
    val installationBookingId: String? = null,
    val orderId: String? = null,
    val orderLineId: String? = null,
    val warrantyStatus: String? = null,
    val warrantySource: String? = null,
    val manufacturerRegistrationStatus: String? = null,
    val triggerEvidenceRef: String? = null,
    val maintenanceSchedule: List<MaintenanceScheduleDto> = emptyList(),
    val careTimeline: List<CareRecordDto> = emptyList(),
    val linkedPartOrders: List<String> = emptyList()
)

data class CompatiblePartRecommendationDto(
    val product: com.tanh.homecare_mobile.feature.customer.commerce.ProductDto,
    val compatibilityStatus: String,
    val source: String? = null
)

@Serializable
data class CreateDeviceRequest(
    val householdId: String,
    val name: String,
    val deviceType: String,
    val brand: String,
    val model: String? = null,
    val serialNumber: String? = null,
    val purchaseDate: String? = null,
    val specs: Map<String, JsonPrimitive>? = null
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
    val kind: String = "MAINTENANCE", // INSTALLATION, MAINTENANCE, PAID_REPAIR, WARRANTY_REPAIR, MANUAL
    val title: String,
    val notes: String? = null,
    val occurredAt: String? = null,
    val bookingId: String? = null,
    val createdAt: String? = null,
    val source: String? = null,
    val providerName: String? = null,
    val serviceCategoryCode: String? = null,
    val serviceCategoryName: String? = null,
    val maintenanceScheduleId: String? = null,
    val scheduleOccurrenceDueOn: String? = null,
    val selfReportedAt: String? = null
) {
    val isVerifiedFromBooking: Boolean
        get() = source?.equals("BOOKING_VERIFIED", ignoreCase = true)
            ?: (!bookingId.isNullOrBlank() || kind.equals("INSTALLATION", ignoreCase = true))

    val displayKindVi: String
        get() = when (kind) {
            "PAID_REPAIR", "REPAIR" -> "Sửa chữa dịch vụ"
            "WARRANTY_REPAIR" -> "Sửa chữa bảo hành"
            "INSTALLATION" -> "Lắp đặt thiết bị"
            "MAINTENANCE" -> "Bảo dưỡng định kỳ"
            "INSPECTION" -> "Kiểm tra kỹ thuật"
            else -> "Ghi chú chăm sóc"
        }
}

@Serializable
data class MaintenanceScheduleDto(
    val id: String,
    val deviceId: String,
    val title: String,
    val cadenceMonths: Int? = 6,
    val dueOn: String? = null,
    val status: String = "SCHEDULED", // SCHEDULED, PAUSED, COMPLETED, CANCELLED
    val reminderEnabled: Boolean = true,
    val reminderLeadTimeDays: Int = 7,
    val lastCompletedOccurrenceDueOn: String? = null,
    val lastServicedAt: String? = null,
    val lastSkippedAt: String? = null
) {
    val isOverdue: Boolean
        get() = status == "OVERDUE"
}

@Serializable
data class UpdateHouseholdRequest(
    val name: String? = null,
    val address: String? = null,
    val timezone: String? = null
)

@Serializable
data class UpdateDeviceRequest(
    val name: String? = null,
    val deviceType: String? = null,
    val brand: String? = null,
    val model: String? = null,
    val serialNumber: String? = null,
    val purchaseDate: String? = null,
    val status: String? = null,
    val specs: Map<String, JsonPrimitive>? = null,
    val clearSpecs: Boolean? = null
)

@Serializable
data class CreateWarrantyRequest(
    val providerName: String,
    val startsOn: String,
    val endsOn: String,
    val notes: String? = null,
    val documentUrl: String? = null
)

@Serializable
data class UpdateWarrantyRequest(
    val providerName: String? = null,
    val startsOn: String? = null,
    val endsOn: String? = null,
    val notes: String? = null,
    val documentUrl: String? = null,
    val status: String? = null
)

@Serializable
data class CreateMaintenanceScheduleRequest(
    val title: String,
    val cadenceMonths: Int? = 6,
    val dueOn: String,
    val reminderLeadTimeDays: Int = 7
)

@Serializable
data class UpdateMaintenanceScheduleRequest(
    val title: String? = null,
    val cadenceMonths: Int? = null,
    val dueOn: String? = null,
    val status: String? = null,
    val reminderEnabled: Boolean? = null,
    val reminderLeadTimeDays: Int? = null
)

@Serializable
data class CreateCareRecordRequest(
    val kind: String = "MAINTENANCE",
    val title: String,
    val notes: String? = null
)

@Serializable
data class UpdateCareRecordRequest(
    val kind: String? = null,
    val title: String? = null,
    val notes: String? = null
)

@Serializable
data class CompleteMaintenanceScheduleRequest(
    val mode: String,
    val confirmed: Boolean,
    val bookingId: String? = null,
    val occurrenceDueOn: String
)

@Serializable
data class MaintenanceCompletionDto(
    val schedule: MaintenanceScheduleDto,
    val careRecord: CareRecordDto
)
