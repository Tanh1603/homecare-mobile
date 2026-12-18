package com.tanh.homecare_mobile.feature.customer.household

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class DefaultHouseholdRepositoryFeature2Test {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `DeviceDto parses nullable model archived status and manual originSource without crashing`() {
        val raw = """
            {
              "id": "dev-1",
              "householdId": "hh-1",
              "name": "Bình nóng lạnh",
              "deviceType": "WATER_HEATER",
              "brand": "Ariston",
              "model": null,
              "status": "ARCHIVED",
              "originSource": "MANUAL",
              "archivedAt": "2026-11-24T12:00:00Z"
            }
        """.trimIndent()
        val parsed = json.decodeFromString<DeviceDto>(raw)
        assertNull(parsed.model)
        assertTrue(parsed.isArchived)
        assertTrue(parsed.isManualOrigin)
        assertEquals("Bình nóng lạnh", parsed.displayTypeVi)
    }

    @Test
    fun `CareRecordDto distinguishes booking-verified records from manual notes`() {
        val bookingRecord = CareRecordDto(
            id = "cr-1",
            deviceId = "dev-1",
            kind = "PAID_REPAIR",
            title = "Sửa điều hòa",
            bookingId = "bk-1"
        )
        val manualRecord = CareRecordDto(
            id = "cr-2",
            deviceId = "dev-1",
            kind = "MANUAL",
            title = "Tự vệ sinh lưới lọc",
            bookingId = null
        )
        assertTrue(bookingRecord.isVerifiedFromBooking)
        assertFalse(manualRecord.isVerifiedFromBooking)
    }

    @Test
    fun `DefaultHouseholdRepository delegates removeDevice and skipMaintenanceSchedule to HouseholdApiService`() = runBlocking {
        var skippedScheduleId: String? = null
        var deletedDeviceId: String? = null
        val stubApi = Proxy.newProxyInstance(
            HouseholdApiService::class.java.classLoader,
            arrayOf(HouseholdApiService::class.java),
            InvocationHandler { _, method, args ->
                when (method.name) {
                    "deleteDevice" -> {
                        deletedDeviceId = args[0] as String
                        Response.success(
                            ApiEnvelope(
                                success = true,
                                data = DeviceRemovalResponse(
                                    outcome = "ARCHIVED",
                                    device = DeviceDto(
                                        id = "dev-1",
                                        householdId = "hh-1",
                                        name = "AC",
                                        deviceType = "AIR_CONDITIONER",
                                        brand = "Daikin",
                                        model = null,
                                        status = "ARCHIVED"
                                    )
                                )
                            )
                        )
                    }
                    "skipMaintenanceSchedule" -> {
                        skippedScheduleId = args[0] as String
                        Response.success(
                            ApiEnvelope(
                                success = true,
                                data = MaintenanceScheduleDto(
                                    id = "sch-1",
                                    deviceId = "dev-1",
                                    title = "Vệ sinh điều hòa",
                                    cadenceMonths = 6,
                                    dueOn = "2027-05-24",
                                    status = "SCHEDULED",
                                    reminderEnabled = true,
                                    lastSkippedAt = "2026-11-24T16:00:00Z"
                                )
                            )
                        )
                    }
                    else -> throw UnsupportedOperationException("Unexpected call: ${method.name}")
                }
            }
        ) as HouseholdApiService

        val repo = DefaultHouseholdRepository(stubApi)

        val removal = repo.removeDevice("dev-1").getOrThrow()
        assertEquals("dev-1", deletedDeviceId)
        assertEquals("ARCHIVED", removal.outcome)
        assertTrue(removal.device!!.isArchived)

        val skipped = repo.skipMaintenanceSchedule("dev-1", "sch-1").getOrThrow()
        assertEquals("sch-1", skippedScheduleId)
        assertEquals("2027-05-24", skipped.dueOn)
        assertEquals("2026-11-24T16:00:00Z", skipped.lastSkippedAt)
    }

    @Test
    fun `DefaultHouseholdRepository rethrows CancellationException and surfaces maintenance HTTP failure`() = runBlocking {
        val stubApi = Proxy.newProxyInstance(
            HouseholdApiService::class.java.classLoader,
            arrayOf(HouseholdApiService::class.java),
            InvocationHandler { _, method, _ ->
                when (method.name) {
                    "getDevice" -> throw CancellationException("cancelled")
                    "getDeviceMaintenanceSchedules" -> Response.error<Any>(500, "Server error".toResponseBody())
                    else -> throw UnsupportedOperationException("Unexpected call: ${method.name}")
                }
            }
        ) as HouseholdApiService

        val repo = DefaultHouseholdRepository(stubApi)

        var caughtCancellation = false
        try {
            repo.getDevice("dev-1")
        } catch (_: CancellationException) {
            caughtCancellation = true
        }
        assertTrue(caughtCancellation)

        val msResult = repo.getDeviceMaintenanceSchedules("dev-1")
        assertTrue(msResult.isFailure)
    }
}
