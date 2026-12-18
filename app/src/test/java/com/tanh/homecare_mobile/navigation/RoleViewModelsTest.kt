package com.tanh.homecare_mobile.navigation

import androidx.lifecycle.ViewModel
import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.technician.TechnicianApiService
import com.tanh.homecare_mobile.feature.technician.TechnicianProfileDto
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import com.tanh.homecare_mobile.feature.technician.jobs.TechnicianJobViewModel
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class RoleViewModelsTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun technicianDashboardLoadsOnceAfterDestinationEntry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val session = RoleViewModels()
        val calls = mutableListOf<String>()
        val apiType = TechnicianApiService::class.java
        val api = Proxy.newProxyInstance(apiType.classLoader, arrayOf(apiType)) { _, method, args ->
            calls.add(method.name)
            when (method.name) {
                "listAssignedBookings" -> {
                    assertEquals("TECHNICIAN", args[1])
                    Response.success(ApiEnvelope(data = PageResponse<BookingDto>()))
                }
                "getMyProfile" -> Response.success(
                    ApiEnvelope(data = TechnicianProfileDto(id = "tech", fullName = "Kỹ thuật viên"))
                )
                else -> throw AssertionError("Unexpected request: ${method.name}")
            }
        } as TechnicianApiService
        try {
            val model = session.model { TechnicianJobViewModel(TechnicianRepository(api)) }
            advanceUntilIdle()
            assertTrue(calls.isEmpty())

            model.ensureDashboardLoaded()
            model.ensureDashboardLoaded()
            advanceUntilIdle()
            model.ensureDashboardLoaded()
            advanceUntilIdle()

            assertEquals(listOf("getMyProfile", "listAssignedBookings"), calls.sorted())
        } finally {
            session.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun sharesModelDuringSessionAndClearsItWhenSessionEnds() {
        val session = RoleViewModels()
        val first = session.model(::TrackedModel)
        assertSame(first, session.model<TrackedModel> { error("Navigation must reuse the model") })
        assertFalse(first.cleared)

        session.clear()

        assertTrue(first.cleared)
        val nextSession = RoleViewModels()
        assertNotSame(first, nextSession.model(::TrackedModel))
        nextSession.clear()
    }

    private class TrackedModel : ViewModel() {
        var cleared = false

        override fun onCleared() {
            cleared = true
        }
    }
}
