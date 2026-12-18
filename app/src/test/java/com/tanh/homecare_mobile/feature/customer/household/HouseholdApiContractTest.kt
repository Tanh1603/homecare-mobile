package com.tanh.homecare_mobile.feature.customer.household

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class HouseholdApiContractTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun sixPatchAndDeleteEndpointsUseFlatBackendPathsWithoutDevicePrefix() = runTest {
        val recorded = mutableListOf<Pair<String, String>>()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                recorded += req.method to req.url.encodedPath
                val body = when {
                    req.method == "DELETE" -> """{"success":true,"code":200,"message":"Deleted","data":null,"timestamp":"2026-11-17T00:00:00Z"}"""
                    req.url.encodedPath.contains("warranties") -> """{"success":true,"code":200,"message":"OK","data":{"id":"w1","deviceId":"d1","providerName":"Daikin","startsOn":"2026-01-01","endsOn":"2027-01-01"},"timestamp":"2026-11-17T00:00:00Z"}"""
                    req.url.encodedPath.contains("care-history") -> """{"success":true,"code":200,"message":"OK","data":{"id":"c1","deviceId":"d1","title":"Clean","occurredAt":"2026-01-01T00:00:00Z"},"timestamp":"2026-11-17T00:00:00Z"}"""
                    else -> """{"success":true,"code":200,"message":"OK","data":{"id":"m1","deviceId":"d1","title":"Check","dueOn":"2026-12-01"},"timestamp":"2026-11-17T00:00:00Z"}"""
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val api = Retrofit.Builder()
            .baseUrl("https://api.example.com/api/v1/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HouseholdApiService::class.java)

        api.updateWarranty("w-1", UpdateWarrantyRequest(notes = "upd"))
        api.deleteWarranty("w-1")
        api.updateCareRecord("c-1", UpdateCareRecordRequest(notes = "upd"))
        api.deleteCareRecord("c-1")
        api.updateMaintenanceSchedule("m-1", UpdateMaintenanceScheduleRequest(status = "COMPLETED"))
        api.deleteMaintenanceSchedule("m-1")

        assertEquals(
            listOf(
                "PATCH" to "/api/v1/warranties/w-1",
                "DELETE" to "/api/v1/warranties/w-1",
                "PATCH" to "/api/v1/care-history/c-1",
                "DELETE" to "/api/v1/care-history/c-1",
                "PATCH" to "/api/v1/maintenance-schedules/m-1",
                "DELETE" to "/api/v1/maintenance-schedules/m-1"
            ),
            recorded
        )
    }
}
