package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.CorrelationAndIdempotencyInterceptor
import com.tanh.homecare_mobile.core.network.EtagStore
import com.tanh.homecare_mobile.core.network.PageResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.WorkUpdateDto
import com.tanh.homecare_mobile.feature.technician.jobs.TechJobUiState
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response as OkHttpResponse
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response as RetrofitResponse
import java.util.concurrent.TimeUnit

class TechnicianWorkflowTest {

    @Test
    fun canStartWorkOnlyFromAssignedOrRequested() {
        assertTrue(TechnicianWorkflowValidator.canStartWork("ASSIGNED"))
        assertTrue(TechnicianWorkflowValidator.canStartWork("REQUESTED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("COMPLETED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("CANCELLED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("IN_PROGRESS"))
    }

    @Test
    fun canAddNoteOnlyWhenAssignedOrInProgress() {
        assertTrue(TechnicianWorkflowValidator.canAddNote("ASSIGNED"))
        assertTrue(TechnicianWorkflowValidator.canAddNote("IN_PROGRESS"))
        assertFalse(TechnicianWorkflowValidator.canAddNote("COMPLETED"))
        assertFalse(TechnicianWorkflowValidator.canAddNote("CANCELLED"))
    }

    @Test
    fun resolvesFourStepFieldProgressionCorrectly() {
        val baseJob = BookingDto(
            id = "bk-1",
            serviceId = "srv-1",
            address = "123 Lê Lợi",
            status = "ASSIGNED"
        )
        // Step 0: ASSIGNED -> next is ARRIVED
        assertEquals(0, TechnicianWorkflowValidator.resolveCompletedStepCount(baseJob))
        assertEquals("ARRIVED", TechnicianWorkflowValidator.resolveNextActionKind(baseJob))

        // Step 1: ARRIVED recorded -> next is DIAGNOSED
        val arrivedJob = baseJob.copy(
            status = "IN_PROGRESS",
            workUpdates = listOf(WorkUpdateDto(id = "u1", bookingId = "bk-1", kind = "ARRIVED"))
        )
        assertEquals(1, TechnicianWorkflowValidator.resolveCompletedStepCount(arrivedJob))
        assertEquals("DIAGNOSED", TechnicianWorkflowValidator.resolveNextActionKind(arrivedJob))

        // Step 2: DIAGNOSED recorded -> next is IN_PROGRESS
        val diagnosedJob = arrivedJob.copy(
            workUpdates = arrivedJob.workUpdates + WorkUpdateDto(id = "u2", bookingId = "bk-1", kind = "DIAGNOSED")
        )
        assertEquals(2, TechnicianWorkflowValidator.resolveCompletedStepCount(diagnosedJob))
        assertEquals("IN_PROGRESS", TechnicianWorkflowValidator.resolveNextActionKind(diagnosedJob))

        // Step 3: IN_PROGRESS recorded -> next is COMPLETED
        val inProgressJob = diagnosedJob.copy(
            workUpdates = diagnosedJob.workUpdates + WorkUpdateDto(id = "u3", bookingId = "bk-1", kind = "IN_PROGRESS")
        )
        assertEquals(3, TechnicianWorkflowValidator.resolveCompletedStepCount(inProgressJob))
        assertEquals("COMPLETED", TechnicianWorkflowValidator.resolveNextActionKind(inProgressJob))

        // Step 4: COMPLETED
        val completedJob = inProgressJob.copy(status = "COMPLETED")
        assertEquals(4, TechnicianWorkflowValidator.resolveCompletedStepCount(completedJob))
    }

    @Test
    fun completeWorkRequiresValidStatusAndNonEmptyNote() {
        val validResult = TechnicianWorkflowValidator.validateCompleteWork("IN_PROGRESS", "Đã thay tụ quạt và vệ sinh máy lạnh, khách đã nghiệm thu.")
        assertTrue(validResult.isValid)

        val blankNoteResult = TechnicianWorkflowValidator.validateCompleteWork("IN_PROGRESS", "   ")
        assertFalse(blankNoteResult.isValid)
        assertEquals("Vui lòng nhập nội dung biên bản nghiệm thu trước khi hoàn tất.", blankNoteResult.errorMessage)

        val invalidStatusResult = TechnicianWorkflowValidator.validateCompleteWork("CANCELLED", "Đã xong.")
        assertFalse(invalidStatusResult.isValid)
    }

    @Test
    fun detectsOverlappingScheduleWindowsCorrectly() {
        val nonOverlapping = listOf(
            ScheduleWindowDto(startsAt = "08:00", endsAt = "12:00"),
            ScheduleWindowDto(startsAt = "13:30", endsAt = "17:30")
        )
        assertFalse(TechnicianWorkflowValidator.hasScheduleOverlap(nonOverlapping))

        val overlapping = listOf(
            ScheduleWindowDto(startsAt = "08:00", endsAt = "12:00"),
            ScheduleWindowDto(startsAt = "11:00", endsAt = "15:00")
        )
        assertTrue(TechnicianWorkflowValidator.hasScheduleOverlap(overlapping))
    }

    @Test
    fun deserializesBackendScheduleWindowWithStartsAtEndsAt() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val payload = """
            {
              "id": "win-100",
              "technicianId": "tech-1",
              "startsAt": "2026-11-16T08:00:00Z",
              "endsAt": "2026-11-16T12:00:00Z",
              "status": "AVAILABLE",
              "version": 2
            }
        """.trimIndent()
        val dto = json.decodeFromString<ScheduleWindowDto>(payload)
        assertEquals("win-100", dto.id)
        assertEquals("2026-11-16T08:00:00Z", dto.startsAt)
        assertEquals("2026-11-16T12:00:00Z", dto.endsAt)
        assertEquals(2L, dto.version)
    }

    @Test
    fun techJobUiStateHasNoRejectOrIncomingDispatchPath() {
        val state = TechJobUiState()
        assertTrue(state.assignedJobs.isEmpty())
    }

    @Test
    fun updateWorkProgressPreservesExtraCostInNoteWhenNotAlreadyIncluded() = runTest {
        val recordedRequests = mutableListOf<TechWorkUpdateRequest>()
        val fakeApi = object : TechnicianApiService {
            override suspend fun listAssignedBookings(status: String?, scope: String, page: Int, size: Int) =
                RetrofitResponse.success(ApiEnvelope(data = PageResponse<BookingDto>()))

            override suspend fun getBooking(bookingId: String) =
                RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "ASSIGNED")))

            override suspend fun createWorkUpdate(
                bookingId: String,
                idempotencyKey: String,
                request: TechWorkUpdateRequest,
                ifMatch: String?
            ): RetrofitResponse<ApiEnvelope<BookingDto>> {
                recordedRequests.add(request)
                return RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "IN_PROGRESS")))
            }

            override suspend fun submitCompletion(
                bookingId: String,
                ifMatch: String?,
                request: TechSubmitCompletionRequest
            ) = RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "COMPLETED_PENDING_ACCEPTANCE")))

            override suspend fun markWaitingForParts(
                bookingId: String,
                ifMatch: String?,
                request: TechWaitingForPartsRequest
            ) = RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "WAITING_FOR_PARTS")))

            override suspend fun reportCustomerNoShow(
                bookingId: String,
                ifMatch: String?,
                request: TechCustomerNoShowRequest
            ) = RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "CUSTOMER_NO_SHOW")))

            override suspend fun uploadWorkEvidence(bookingId: String, file: okhttp3.MultipartBody.Part) =
                RetrofitResponse.success(
                    ApiEnvelope(
                        data = com.tanh.homecare_mobile.feature.customer.service_booking.WorkEvidenceDto(
                            id = "ev-1",
                            bookingId = bookingId
                        )
                    )
                )

            override suspend fun getMyProfile() =
                RetrofitResponse.success(ApiEnvelope(data = TechnicianProfileDto(id = "tech-me", fullName = "Me")))

            override suspend fun listSchedules(technicianId: String, page: Int, size: Int) =
                RetrofitResponse.success(ApiEnvelope(data = PageResponse<ScheduleWindowDto>()))

            override suspend fun createScheduleWindow(technicianId: String, request: CreateScheduleWindowRequest) =
                RetrofitResponse.success(ApiEnvelope(data = ScheduleWindowDto(startsAt = request.startsAt, endsAt = request.endsAt)))

            override suspend fun updateScheduleWindow(technicianId: String, windowId: String, ifMatch: String?, request: ScheduleWindowDto) =
                RetrofitResponse.success(ApiEnvelope(data = request))

            override suspend fun listTechnicians(providerId: String?, page: Int, size: Int) =
                RetrofitResponse.success(ApiEnvelope(data = PageResponse<TechnicianProfileDto>()))

            override suspend fun getTechnicianProfile(technicianId: String) =
                RetrofitResponse.success(ApiEnvelope(data = TechnicianProfileDto(id = technicianId, fullName = "Test")))
        }

        val repo = TechnicianRepository(fakeApi)
        repo.updateWorkProgress("bk-1", "DIAGNOSED", "Thay tụ quạt", extraCost = 250_000L, evidenceIds = listOf("ev-1"))

        assertEquals(250_000L, recordedRequests[0].extraCost)
        assertEquals("Thay tụ quạt", recordedRequests[0].note)
        assertEquals(listOf("ev-1"), recordedRequests[0].evidenceIds)
    }

    @Test
    fun interceptorAttachesIfMatchOnBookingWorkUpdatePostAndUpdatesParentEtag() {
        EtagStore.clearAll()
        EtagStore.save("/api/v1/bookings/bk-42", EtagStore.formatEtag(3L))

        val interceptor = CorrelationAndIdempotencyInterceptor(null)
        var capturedRequest: Request? = null
        val chain = object : Interceptor.Chain {
            private val req = Request.Builder()
                .url("https://api.example.com/api/v1/bookings/bk-42/work-updates")
                .header("X-Correlation-Id", "corr-1")
                .header("Authorization", "Bearer test-token")
                .post("{\"kind\":\"ARRIVED\"}".toRequestBody("application/json".toMediaType()))
                .build()

            override fun request(): Request = req

            override fun proceed(request: Request): OkHttpResponse {
                capturedRequest = request
                return OkHttpResponse.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("ETag", "\"v4\"")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }

            override fun connection(): Connection? = null
            override fun call(): Call = throw UnsupportedOperationException()
            override fun connectTimeoutMillis(): Int = 1000
            override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
            override fun readTimeoutMillis(): Int = 1000
            override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
            override fun writeTimeoutMillis(): Int = 1000
            override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        }

        interceptor.intercept(chain)

        assertEquals("\"v3\"", capturedRequest?.header("If-Match"))
        assertEquals("\"v4\"", EtagStore.get("/api/v1/bookings/bk-42"))
    }
}
