package com.tanh.homecare_mobile.feature.technician.jobs

import com.tanh.homecare_mobile.core.media.MediaAssetResponse
import com.tanh.homecare_mobile.core.media.MediaContentSource
import com.tanh.homecare_mobile.core.media.MediaPurpose
import com.tanh.homecare_mobile.core.media.MediaUploadApiService
import com.tanh.homecare_mobile.core.media.MediaUploadInitRequest
import com.tanh.homecare_mobile.core.media.MediaUploadInitResponse
import com.tanh.homecare_mobile.core.media.MediaUploadRepository
import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.IssueMediaUrlDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.WorkEvidenceDto
import com.tanh.homecare_mobile.feature.technician.CreatePartsRequestInput
import com.tanh.homecare_mobile.feature.technician.CreateScheduleChangeRequestDto
import com.tanh.homecare_mobile.feature.technician.EvidenceReadUrlDto
import com.tanh.homecare_mobile.feature.technician.PartsRequestDto
import com.tanh.homecare_mobile.feature.technician.PartsUsageDto
import com.tanh.homecare_mobile.feature.technician.RecordPartsUsageRequest
import com.tanh.homecare_mobile.feature.technician.RefuseCustomerPartRequest
import com.tanh.homecare_mobile.feature.technician.ScheduleChangeRequestDto
import com.tanh.homecare_mobile.feature.technician.TechCategoryEligibilityDto
import com.tanh.homecare_mobile.feature.technician.TechCredentialDto
import com.tanh.homecare_mobile.feature.technician.TechCustomerNoShowRequest
import com.tanh.homecare_mobile.feature.technician.TechOfferDecisionRequest
import com.tanh.homecare_mobile.feature.technician.TechResumeFromPartsRequest
import com.tanh.homecare_mobile.feature.technician.TechSubmitCompletionRequest
import com.tanh.homecare_mobile.feature.technician.TechWaitingForPartsRequest
import com.tanh.homecare_mobile.feature.technician.TechWorkUpdateRequest
import com.tanh.homecare_mobile.feature.technician.TechnicianApiService
import com.tanh.homecare_mobile.feature.technician.TechnicianCalendarDto
import com.tanh.homecare_mobile.feature.technician.TechnicianProfileDto
import com.tanh.homecare_mobile.feature.technician.TechnicianRepository
import com.tanh.homecare_mobile.feature.technician.UpdateOnlineStatusRequest
import com.tanh.homecare_mobile.feature.technician.UpsertTechCredentialRequest
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response as RetrofitResponse

private class DirectExecutorService : AbstractExecutorService() {
    override fun shutdown() {}
    override fun shutdownNow(): MutableList<Runnable> = mutableListOf()
    override fun isShutdown(): Boolean = false
    override fun isTerminated(): Boolean = false
    override fun awaitTermination(timeout: Long, unit: TimeUnit): Boolean = true
    override fun execute(command: Runnable) = command.run()
}

@OptIn(ExperimentalCoroutinesApi::class)
class TechnicianJobViewModelMediaTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeContentSource(
        override val fileName: String,
        override val contentType: String = "image/jpeg",
        private val bytes: ByteArray = byteArrayOf(1, 2, 3)
    ) : MediaContentSource {
        override val sizeBytes: Long = bytes.size.toLong()
        override fun openInputStream(): InputStream = ByteArrayInputStream(bytes)
    }

    private class ScriptedMediaApi : MediaUploadApiService {
        private val seq = AtomicInteger(0)
        val purposes = mutableListOf<String>()
        val cancelledIds = mutableListOf<String>()
        var failSecondFileOnce = AtomicBoolean(false)

        override suspend fun initUpload(request: MediaUploadInitRequest): RetrofitResponse<ApiEnvelope<MediaUploadInitResponse>> {
            purposes += request.purpose
            val id = "media-${seq.incrementAndGet()}"
            return RetrofitResponse.success(
                ApiEnvelope(
                    success = true,
                    code = 201,
                    data = MediaUploadInitResponse(
                        mediaId = id,
                        purpose = request.purpose,
                        bucket = "booking-evidence",
                        objectKey = "evidence/$id-${request.fileName}",
                        uploadUrl = "https://storage.example.com/${request.fileName}",
                        method = "PUT"
                    )
                )
            )
        }

        override suspend fun confirmUpload(mediaId: String): RetrofitResponse<ApiEnvelope<MediaAssetResponse>> {
            return RetrofitResponse.success(
                ApiEnvelope(
                    success = true,
                    code = 200,
                    data = MediaAssetResponse(
                        mediaId = mediaId,
                        purpose = "PRIVATE_IMAGE",
                        status = "VERIFIED",
                        bucket = "booking-evidence",
                        objectKey = "evidence/$mediaId.jpg"
                    )
                )
            )
        }

        override suspend fun cancelUpload(mediaId: String): RetrofitResponse<Unit> {
            cancelledIds += mediaId
            return RetrofitResponse.success(204, Unit)
        }

        override suspend fun getReadUrl(mediaId: String): RetrofitResponse<ApiEnvelope<com.tanh.homecare_mobile.core.media.MediaReadUrlResponse>> {
            return RetrofitResponse.success(
                ApiEnvelope(
                    success = true,
                    code = 200,
                    data = com.tanh.homecare_mobile.core.media.MediaReadUrlResponse(
                        mediaId = mediaId,
                        readUrl = "https://storage.example.com/signed-read/$mediaId"
                    )
                )
            )
        }
    }

    private class FakeTechApi(
        private val submitDelayMs: Long = 0L
    ) : TechnicianApiService {
        var completionCalls = 0
        var lastSubmittedEvidenceIds: List<String> = emptyList()
        var noShowCalls = 0
        var workUpdateCalls = 0
        val offerDecisions = mutableListOf<Pair<String?, Long?>>()
        var failListJobs = false
        val failBookingIds = mutableSetOf<String>()
        val jobsById = mutableMapOf<String, BookingDto>()
        val bookingDelaysMs = mutableMapOf<String, Long>()
        var job = BookingDto(
            id = "bk-1",
            serviceId = "svc-1",
            address = "Q1",
            status = "IN_PROGRESS",
            version = 2L
        )

        override suspend fun getBookingIssueMediaUrl(bookingId: String, mediaId: String) =
            RetrofitResponse.success(ApiEnvelope(data = IssueMediaUrlDto(mediaId, "https://media.invalid/$mediaId")))

        override suspend fun listServiceCategories() =
            RetrofitResponse.success(ApiEnvelope<List<ServiceCategoryDto>>(data = emptyList()))

        override suspend fun listAssignedBookings(status: String?, scope: String, page: Int, size: Int) =
            if (failListJobs) {
                RetrofitResponse.error(500, "".toResponseBody(null))
            } else {
                RetrofitResponse.success(ApiEnvelope(data = PageResponse(items = listOf(job))))
            }

        override suspend fun getBooking(bookingId: String): RetrofitResponse<ApiEnvelope<BookingDto>> {
            bookingDelaysMs[bookingId]?.let { delay(it) }
            if (bookingId in failBookingIds) {
                return RetrofitResponse.error(500, "".toResponseBody(null))
            }
            val found = jobsById[bookingId] ?: job.copy(id = bookingId)
            return RetrofitResponse.success(ApiEnvelope(data = found))
        }

        override suspend fun createWorkUpdate(bookingId: String, idempotencyKey: String, request: TechWorkUpdateRequest, ifMatch: String?): RetrofitResponse<ApiEnvelope<BookingDto>> {
            workUpdateCalls++
            return RetrofitResponse.success(ApiEnvelope(data = job))
        }

        override suspend fun acceptJobOffer(bookingId: String, ifMatch: String?, request: TechOfferDecisionRequest): RetrofitResponse<ApiEnvelope<BookingDto>> {
            offerDecisions += ifMatch to request.generation
            if (request.generation != job.assignmentGeneration) {
                return RetrofitResponse.error(409, "".toResponseBody(null))
            }
            job = job.copy(assignmentStatus = "COMMITTED", technicianCommitted = true)
            return RetrofitResponse.success(ApiEnvelope(data = job))
        }

        override suspend fun declineJobOffer(bookingId: String, ifMatch: String?, request: TechOfferDecisionRequest) =
            RetrofitResponse.success(ApiEnvelope(data = job.copy(assignmentStatus = "REASSIGNING", technicianCommitted = false)))

        override suspend fun submitCompletion(bookingId: String, ifMatch: String?, request: TechSubmitCompletionRequest): RetrofitResponse<ApiEnvelope<BookingDto>> {
            if (submitDelayMs > 0) delay(submitDelayMs)
            completionCalls++
            lastSubmittedEvidenceIds = request.evidenceIds
            return RetrofitResponse.success(ApiEnvelope(data = job.copy(status = "COMPLETED_PENDING_ACCEPTANCE")))
        }

        override suspend fun markWaitingForParts(bookingId: String, ifMatch: String?, request: TechWaitingForPartsRequest) =
            RetrofitResponse.success(ApiEnvelope(data = job))

        override suspend fun resumeFromWaitingForParts(bookingId: String, ifMatch: String?, request: TechResumeFromPartsRequest) =
            RetrofitResponse.success(ApiEnvelope(data = job.copy(status = "IN_PROGRESS")))

        override suspend fun reportCustomerNoShow(bookingId: String, ifMatch: String?, request: TechCustomerNoShowRequest): RetrofitResponse<ApiEnvelope<BookingDto>> {
            noShowCalls++
            return RetrofitResponse.success(ApiEnvelope(data = job.copy(status = "CUSTOMER_NO_SHOW")))
        }

        override suspend fun uploadWorkEvidence(bookingId: String, file: MultipartBody.Part) =
            RetrofitResponse.success(ApiEnvelope(data = WorkEvidenceDto(id = "ev-legacy", bookingId = bookingId)))

        override suspend fun getMyProfile() =
            RetrofitResponse.success(ApiEnvelope(data = TechnicianProfileDto(id = "t-1", fullName = "Tech")))

        override suspend fun updateMyOnlineStatus(request: UpdateOnlineStatusRequest) =
            RetrofitResponse.success(ApiEnvelope(data = TechnicianProfileDto(id = "t-1", fullName = "Tech", isOnline = request.online)))

        override suspend fun getMyCalendar(from: String, to: String) =
            RetrofitResponse.success(ApiEnvelope(data = TechnicianCalendarDto(technicianId = "t-1", fullName = "Tech")))

        override suspend fun submitMyScheduleRequest(request: CreateScheduleChangeRequestDto) =
            RetrofitResponse.success(
                ApiEnvelope(
                    data = ScheduleChangeRequestDto(
                        id = "r-1",
                        technicianId = "t-1",
                        organizationId = "org-1",
                        requestType = "LEAVE",
                        fromDate = "2026-12-01",
                        toDate = "2026-12-01",
                        status = "PENDING"
                    )
                )
            )

        override suspend fun listMyScheduleRequests(status: String?) =
            RetrofitResponse.success(ApiEnvelope(data = emptyList<ScheduleChangeRequestDto>()))

        override suspend fun cancelMyScheduleRequest(requestId: String) =
            RetrofitResponse.success(
                ApiEnvelope(
                    data = ScheduleChangeRequestDto(
                        id = requestId,
                        technicianId = "t-1",
                        organizationId = "org-1",
                        requestType = "LEAVE",
                        fromDate = "2026-12-01",
                        toDate = "2026-12-01",
                        status = "CANCELLED"
                    )
                )
            )

        override suspend fun listTechnicians(providerId: String?, page: Int, size: Int) =
            RetrofitResponse.success(ApiEnvelope(data = PageResponse<TechnicianProfileDto>()))

        override suspend fun getTechnicianProfile(technicianId: String) =
            RetrofitResponse.success(ApiEnvelope(data = TechnicianProfileDto(id = technicianId, fullName = "Tech")))

        override suspend fun createPartsRequest(bookingId: String, idempotencyKey: String, request: CreatePartsRequestInput) =
            RetrofitResponse.success(ApiEnvelope(data = PartsRequestDto(id = "p-1", bookingId = bookingId, partName = request.partName, quantity = request.quantity, partSource = request.partSource, status = "PENDING")))

        override suspend fun listPartsRequests(bookingId: String) =
            RetrofitResponse.success(ApiEnvelope(data = emptyList<PartsRequestDto>()))

        override suspend fun refuseCustomerPart(bookingId: String, requestId: String, ifMatch: String?, request: RefuseCustomerPartRequest) =
            RetrofitResponse.success(ApiEnvelope(data = PartsRequestDto(id = requestId, bookingId = bookingId, partName = "Part", quantity = 1, partSource = "CUSTOMER_SUPPLIED", status = "REFUSED")))

        override suspend fun recordPartsUsage(bookingId: String, idempotencyKey: String, request: RecordPartsUsageRequest) =
            RetrofitResponse.success(ApiEnvelope(data = PartsUsageDto(id = "pu-1", bookingId = bookingId, partName = request.partName, quantity = request.quantity, partSource = request.partSource)))

        override suspend fun listPartsUsage(bookingId: String) =
            RetrofitResponse.success(ApiEnvelope(data = emptyList<PartsUsageDto>()))

        override suspend fun getMyCredentials() =
            RetrofitResponse.success(ApiEnvelope(data = emptyList<TechCredentialDto>()))

        override suspend fun getMyEligibility() =
            RetrofitResponse.success(ApiEnvelope(data = emptyList<TechCategoryEligibilityDto>()))

        override suspend fun submitMyCredential(
            credentialTypeId: String,
            request: UpsertTechCredentialRequest
        ) = RetrofitResponse.success(
            ApiEnvelope(
                data = TechCredentialDto(
                    id = "cred-1",
                    credentialTypeId = credentialTypeId,
                    credentialTypeCode = "TECH_CERT",
                    credentialTypeName = "Chứng chỉ KTV"
                )
            )
        )

        override suspend fun deleteMyCredential(credentialId: String) =
            RetrofitResponse.success(Unit)

        override suspend fun getMyCredentialEvidenceReadUrl(mediaId: String?, objectKey: String?) =
            RetrofitResponse.success(ApiEnvelope(data = EvidenceReadUrlDto("https://cdn.example/read")))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun directClient(interceptor: Interceptor): OkHttpClient =
        OkHttpClient.Builder()
            .dispatcher(Dispatcher(DirectExecutorService()))
            .addInterceptor(interceptor)
            .build()

    @Test
    fun `stale offer refreshes open detail and uses new generation and ETag on retry`() = runTest {
        val api = FakeTechApi().apply {
            job = job.copy(status = "ASSIGNED", assignmentStatus = "OFFERED", assignmentGeneration = 3L)
        }
        val vm = TechnicianJobViewModel(TechnicianRepository(api))
        vm.loadJobDetail(api.job.id)
        advanceUntilIdle()

        api.job = api.job.copy(assignmentGeneration = 4L, version = 5L)
        vm.acceptJobOffer(api.job.id, 3L)
        vm.acceptJobOffer(api.job.id, 3L)
        advanceUntilIdle()

        assertEquals(4L, vm.uiState.value.activeJob?.assignmentGeneration)
        assertTrue(vm.uiState.value.errorMessage.orEmpty().contains("409"))
        assertFalse(vm.uiState.value.isSubmittingAction)
        vm.acceptJobOffer(api.job.id, vm.uiState.value.activeJob?.assignmentGeneration)
        advanceUntilIdle()

        assertEquals(listOf("\"v2\"" to 3L, "\"v5\"" to 4L), api.offerDecisions)
        assertEquals("COMMITTED", vm.uiState.value.activeJob?.assignmentStatus)
    }

    @Test
    fun `work update requires a committed assignment when the API provides its status`() = runTest {
        val api = FakeTechApi().apply {
            job = job.copy(status = "ASSIGNED", assignmentStatus = "REASSIGNING")
        }
        val vm = TechnicianJobViewModel(TechnicianRepository(api))
        vm.loadJobDetail(api.job.id)
        advanceUntilIdle()
        vm.updateProgress(api.job.id, "ARRIVED", null)
        advanceUntilIdle()

        assertEquals(0, api.workUpdateCalls)
        assertTrue(vm.uiState.value.errorMessage.orEmpty().isNotBlank())
    }

    @Test
    fun `partial multi-image failure preserves succeeded item and retries only failed item`() = runTest {
        val mediaApi = ScriptedMediaApi()
        val failOnce = AtomicBoolean(true)
        val okHttp = directClient { chain ->
            val url = chain.request().url.toString()
            val code = if (url.endsWith("fail.jpg") && failOnce.compareAndSet(true, false)) 500 else 200
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("status=$code")
                .body("".toResponseBody(null))
                .build()
        }

        val vm = TechnicianJobViewModel(
            TechnicianRepository(FakeTechApi()),
            MediaUploadRepository(mediaApi, okHttp, ioDispatcher = testDispatcher)
        )

        vm.enqueueEvidenceUploads(
            actionKind = "COMPLETED",
            sources = listOf(
                "content://media/1" to FakeContentSource("ok.jpg"),
                "content://media/2" to FakeContentSource("fail.jpg")
            )
        )
        advanceUntilIdle()

        val itemsAfterFirstBatch = vm.uiState.value.evidenceUploads
        assertEquals(2, itemsAfterFirstBatch.size)
        val okItem = itemsAfterFirstBatch.first { it.fileName == "ok.jpg" }
        val failedItem = itemsAfterFirstBatch.first { it.fileName == "fail.jpg" }
        assertEquals(EvidenceUploadStatus.UPLOADED, okItem.status)
        assertEquals(EvidenceUploadStatus.FAILED, failedItem.status)
        assertEquals(listOf("media-2"), mediaApi.cancelledIds)

        vm.retryEvidenceUpload(failedItem.localId)
        advanceUntilIdle()

        val afterRetry = vm.uiState.value.evidenceUploads
        assertTrue(afterRetry.all { it.status == EvidenceUploadStatus.UPLOADED })
        assertEquals(2, afterRetry.mapNotNull { it.mediaId }.distinct().size)
    }

    @Test
    fun `uses no-show purpose and cancels unattached media on remove and dismiss`() = runTest {
        val mediaApi = ScriptedMediaApi()
        val okHttp = directClient { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("".toResponseBody(null))
                .build()
        }

        val vm = TechnicianJobViewModel(
            TechnicianRepository(FakeTechApi()),
            MediaUploadRepository(mediaApi, okHttp, ioDispatcher = testDispatcher)
        )

        vm.enqueueEvidenceUploads(
            actionKind = "CUSTOMER_NO_SHOW",
            sources = listOf(
                "content://media/10" to FakeContentSource("gate-1.jpg"),
                "content://media/11" to FakeContentSource("gate-2.jpg")
            )
        )
        advanceUntilIdle()

        assertTrue(mediaApi.purposes.all { it == MediaPurpose.PRIVATE_IMAGE.wireName })
        val first = vm.uiState.value.evidenceUploads.first()

        vm.removeOrCancelEvidenceUpload(first.localId)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.evidenceUploads.size)
        assertTrue(mediaApi.cancelledIds.contains(first.mediaId))

        vm.clearUnattachedEvidenceUploads(cancelRemote = true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.evidenceUploads.isEmpty())
        assertEquals(2, mediaApi.cancelledIds.size)
    }

    @Test
    fun `blocks duplicate submit and clears local list without remote cancel after submit succeeds`() = runTest {
        val mediaApi = ScriptedMediaApi()
        val okHttp = directClient { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("".toResponseBody(null))
                .build()
        }
        val techApi = FakeTechApi(submitDelayMs = 200L)
        val vm = TechnicianJobViewModel(
            TechnicianRepository(techApi),
            MediaUploadRepository(mediaApi, okHttp, ioDispatcher = testDispatcher)
        )

        vm.loadJobDetail("bk-1")
        vm.enqueueEvidenceUploads("COMPLETED", listOf("content://media/1" to FakeContentSource("done.jpg")))
        advanceUntilIdle()

        val uploadedIds = vm.uiState.value.evidenceUploads.mapNotNull { it.mediaId }
        assertEquals(1, uploadedIds.size)

        vm.updateProgress("bk-1", "COMPLETED", "Hoàn tất sửa chữa", evidenceIds = uploadedIds)
        vm.updateProgress("bk-1", "COMPLETED", "Hoàn tất sửa chữa", evidenceIds = uploadedIds)
        advanceUntilIdle()

        assertEquals(1, techApi.completionCalls)
        assertEquals(uploadedIds, techApi.lastSubmittedEvidenceIds)
        assertFalse(vm.uiState.value.isSubmittingAction)
        assertTrue(vm.uiState.value.evidenceUploads.isEmpty())
        assertTrue(mediaApi.cancelledIds.isEmpty())
    }

    @Test
    fun `initial loadJobs failure keeps hasLoadedJobs false and records jobsLoadError without clearing later success`() = runTest {
        val techApi = FakeTechApi().apply { failListJobs = true }
        val vm = TechnicianJobViewModel(TechnicianRepository(techApi))

        vm.loadJobs()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hasLoadedJobs)
        assertTrue(vm.uiState.value.jobsLoadError != null)
        assertTrue(vm.uiState.value.inProgressJobs.isEmpty())
        assertTrue(vm.uiState.value.assignedJobs.isEmpty())

        // Retry succeeds -> hasLoadedJobs true and error cleared
        techApi.failListJobs = false
        vm.loadJobs()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasLoadedJobs)
        assertEquals(null, vm.uiState.value.jobsLoadError)
        assertEquals(1, vm.uiState.value.inProgressJobs.size)

        // Subsequent refresh fails -> keeps existing jobs and surfaces jobsLoadError
        techApi.failListJobs = true
        vm.loadJobs()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasLoadedJobs)
        assertTrue(vm.uiState.value.jobsLoadError != null)
        assertEquals(1, vm.uiState.value.inProgressJobs.size)
    }

    @Test
    fun `loadJobDetail failure persists detailLoadError after clearMessages and isolates stale job when switching`() = runTest {
        val techApi = FakeTechApi().apply {
            jobsById["bk-a"] = job.copy(id = "bk-a", address = "District 1")
            jobsById["bk-b"] = job.copy(id = "bk-b", address = "District 7")
            bookingDelaysMs["bk-a"] = 500L
            failBookingIds += "bk-err"
        }
        val vm = TechnicianJobViewModel(TechnicianRepository(techApi))

        vm.loadJobDetail("bk-err")
        advanceUntilIdle()
        assertEquals(null, vm.uiState.value.activeJob)
        assertEquals("bk-err", vm.uiState.value.detailErrorBookingId)
        assertTrue(vm.uiState.value.detailLoadError != null)

        // Snackbar dismissal must not erase persistent detail load error
        vm.clearMessages()
        assertTrue(vm.uiState.value.detailLoadError != null)

        // Switch quickly from slow bk-a to fast bk-b -> bk-a must not overwrite bk-b
        vm.loadJobDetail("bk-a")
        vm.loadJobDetail("bk-b")
        advanceUntilIdle()
        assertEquals("bk-b", vm.uiState.value.activeJob?.id)
        assertEquals(null, vm.uiState.value.detailLoadError)
    }
}
