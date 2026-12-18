package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.CorrelationAndIdempotencyInterceptor
import com.tanh.homecare_mobile.core.network.EtagStore
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.core.network.PageResponse
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.IssueMediaUrlDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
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
    fun surveyStopsAfterRecordedResultAndRepairRetainsItsOwnWorkflow() {
        val survey = BookingDto(id = "survey", serviceId = "service", address = "Địa chỉ khách",
            status = "ASSIGNED", purpose = "DIAGNOSTIC")
        assertEquals("ARRIVED", TechnicianWorkflowValidator.nextSurveyAction(survey))
        val arrived = survey.copy(status = "IN_PROGRESS", workUpdates = listOf(
            WorkUpdateDto(id = "arrival", bookingId = survey.id, kind = "ARRIVED")
        ))
        assertEquals("DIAGNOSED", TechnicianWorkflowValidator.nextSurveyAction(arrived))
        val diagnosis = WorkUpdateDto(id = "diagnosis", bookingId = survey.id, kind = "DIAGNOSED")
        assertEquals("DIAGNOSED", TechnicianWorkflowValidator.nextSurveyAction(
            arrived.copy(workUpdates = arrived.workUpdates + diagnosis)
        ))
        assertNull(TechnicianWorkflowValidator.nextSurveyAction(
            arrived.copy(status = "COMPLETED", workUpdates = arrived.workUpdates + diagnosis.copy(note = "Kiểm tra tụ điện"))
        ))
        val diagnosedWaiting = arrived.copy(
            status = "IN_PROGRESS",
            workUpdates = arrived.workUpdates + diagnosis.copy(note = "Hư tụ đề máy lạnh")
        )
        assertNull(TechnicianWorkflowValidator.nextSurveyAction(diagnosedWaiting))
        assertTrue(TechnicianWorkflowValidator.isWaitingForOrganizationQuote(diagnosedWaiting))
        assertFalse(TechnicianWorkflowValidator.isWaitingForOrganizationQuote(arrived))
        assertNull(TechnicianWorkflowValidator.nextSurveyAction(survey.copy(status = "CANCELLED")))
        assertEquals("ARRIVED", TechnicianWorkflowValidator.resolveNextActionKind(survey.copy(purpose = "REPAIR")))
    }

    @Test
    fun canStartWorkOnlyFromAssignedOrRequested() {
        assertTrue(TechnicianWorkflowValidator.canStartWork("ASSIGNED"))
        assertTrue(TechnicianWorkflowValidator.canStartWork("REQUESTED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("COMPLETED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("CANCELLED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("IN_PROGRESS"))
    }

    @Test
    fun surveyCannotStartOnAnUncommittedAssignment() {
        val survey = BookingDto(id = "survey", serviceId = "service", address = "Địa chỉ khách",
            status = "ASSIGNED", purpose = "DIAGNOSTIC")
        assertNull(TechnicianWorkflowValidator.nextSurveyAction(survey.copy(assignmentStatus = "OFFERED")))
        assertNull(TechnicianWorkflowValidator.nextSurveyAction(survey.copy(assignmentStatus = "PLANNED")))
        assertNull(TechnicianWorkflowValidator.nextSurveyAction(survey.copy(assignmentStatus = "REASSIGNING")))
        assertEquals("ARRIVED", TechnicianWorkflowValidator.nextSurveyAction(survey.copy(assignmentStatus = "COMMITTED")))

        assertFalse(TechnicianWorkflowValidator.hasPendingOffer(survey.copy(assignmentStatus = "PLANNED")))
        assertFalse(TechnicianWorkflowValidator.canWorkOnAssignment(survey.copy(assignmentStatus = "PLANNED")))
        assertTrue(TechnicianWorkflowValidator.hasPendingOffer(survey.copy(assignmentStatus = "OFFERED")))
        assertFalse(TechnicianWorkflowValidator.canWorkOnAssignment(survey.copy(assignmentStatus = "OFFERED")))
        assertFalse(TechnicianWorkflowValidator.hasPendingOffer(survey.copy(assignmentStatus = "COMMITTED")))
        assertTrue(TechnicianWorkflowValidator.canWorkOnAssignment(survey.copy(assignmentStatus = "COMMITTED")))
    }

    @Test
    fun bookingPayloadWithoutAssignmentFieldsKeepsLegacyExecution() {
        val booking = HomeCareApiClient.json.decodeFromString<BookingDto>(
            """{"id":"bk-legacy","serviceId":"service","address":"Địa chỉ khách","status":"ASSIGNED"}"""
        )
        assertNull(booking.assignmentStatus)
        assertEquals(0L, booking.assignmentGeneration)
        assertFalse(TechnicianWorkflowValidator.hasPendingOffer(booking))
        assertTrue(TechnicianWorkflowValidator.canWorkOnAssignment(booking))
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

        val assignedStatusResult = TechnicianWorkflowValidator.validateCompleteWork("ASSIGNED", "Đã xong.")
        assertFalse(assignedStatusResult.isValid)

        val diagnosticJob = BookingDto(
            id = "bk-diag",
            serviceId = "srv-1",
            address = "123 Lê Lợi",
            status = "IN_PROGRESS",
            purpose = "DIAGNOSTIC"
        )
        val diagnosticCompleteResult = TechnicianWorkflowValidator.validateCompleteWork(diagnosticJob, "Đã khảo sát.")
        assertFalse(diagnosticCompleteResult.isValid)
    }

    @Test
    fun customerCancelAndRescheduleEnforceBackendStateAndArrivalGuards() {
        val requested = BookingDto(id = "b1", serviceId = "s", address = "a", status = "REQUESTED")
        val assigned = BookingDto(id = "b2", serviceId = "s", address = "a", status = "ASSIGNED")
        val pendingLegacy = BookingDto(id = "b3", serviceId = "s", address = "a", status = "PENDING")
        val arrived = assigned.copy(
            workUpdates = listOf(WorkUpdateDto(id = "w1", bookingId = "b2", kind = "ARRIVED"))
        )
        val waitingForParts = BookingDto(id = "b5", serviceId = "s", address = "a", status = "WAITING_FOR_PARTS",
            workUpdates = listOf(WorkUpdateDto(id = "w2", bookingId = "b5", kind = "ARRIVED")))
        val inProgress = BookingDto(id = "b4", serviceId = "s", address = "a", status = "IN_PROGRESS")

        assertTrue(TechnicianWorkflowValidator.canCustomerCancel(requested))
        assertTrue(TechnicianWorkflowValidator.canCustomerCancel(assigned))
        assertFalse(TechnicianWorkflowValidator.canCustomerCancel(pendingLegacy))
        assertFalse(TechnicianWorkflowValidator.canCustomerCancel(arrived))
        assertFalse(TechnicianWorkflowValidator.canCustomerCancel(inProgress))

        assertTrue(TechnicianWorkflowValidator.canCustomerReschedule(requested))
        assertTrue(TechnicianWorkflowValidator.canCustomerReschedule(assigned))
        assertTrue(TechnicianWorkflowValidator.canCustomerReschedule(waitingForParts))
        assertFalse(TechnicianWorkflowValidator.canCustomerReschedule(pendingLegacy))
        assertFalse(TechnicianWorkflowValidator.canCustomerReschedule(arrived))
        assertFalse(TechnicianWorkflowValidator.canCustomerReschedule(inProgress))
    }

    @Test
    fun techJobUiStateHasNoRejectOrIncomingDispatchPath() {
        val state = TechJobUiState()
        assertTrue(state.assignedJobs.isEmpty())
    }

    @Test
    fun updateWorkProgressPreservesExtraCostInNoteWhenNotAlreadyIncluded() = runTest {
        EtagStore.clear("/api/v1/bookings/bk-1")
        val recordedRequests = mutableListOf<TechWorkUpdateRequest>()
        val sentVersions = mutableListOf<String?>()
        val fakeApi = object : TechnicianApiService {
            override suspend fun getBookingIssueMediaUrl(bookingId: String, mediaId: String) =
                RetrofitResponse.success(ApiEnvelope(data = IssueMediaUrlDto(mediaId, "https://media.invalid/$mediaId")))

            override suspend fun listServiceCategories() =
                RetrofitResponse.success(ApiEnvelope<List<ServiceCategoryDto>>(data = emptyList()))

            override suspend fun listAssignedBookings(status: String?, scope: String, page: Int, size: Int) =
                RetrofitResponse.success(ApiEnvelope(data = PageResponse<BookingDto>()))

            override suspend fun getBooking(bookingId: String) =
                RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "ASSIGNED", version = 3L)))

            override suspend fun createWorkUpdate(
                bookingId: String,
                idempotencyKey: String,
                request: TechWorkUpdateRequest,
                ifMatch: String?
            ): RetrofitResponse<ApiEnvelope<BookingDto>> {
                recordedRequests.add(request)
                sentVersions.add(ifMatch)
                return RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "IN_PROGRESS")))
            }

            override suspend fun acceptJobOffer(
                bookingId: String,
                ifMatch: String?,
                request: TechOfferDecisionRequest
            ) = RetrofitResponse.success(ApiEnvelope(data = BookingDto(
                id = bookingId, serviceId = "s", address = "a", status = "ASSIGNED",
                assignmentStatus = "COMMITTED", technicianCommitted = true
            )))

            override suspend fun declineJobOffer(
                bookingId: String,
                ifMatch: String?,
                request: TechOfferDecisionRequest
            ) = RetrofitResponse.success(ApiEnvelope(data = BookingDto(
                id = bookingId, serviceId = "s", address = "a", status = "ASSIGNED",
                assignmentStatus = "REASSIGNING", technicianCommitted = false
            )))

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

            override suspend fun resumeFromWaitingForParts(
                bookingId: String,
                ifMatch: String?,
                request: TechResumeFromPartsRequest
            ) = RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "IN_PROGRESS")))

            override suspend fun reportCustomerNoShow(
                bookingId: String,
                ifMatch: String?,
                request: TechCustomerNoShowRequest
            ) = RetrofitResponse.success(ApiEnvelope(data = BookingDto(id = bookingId, serviceId = "s", address = "a", status = "CUSTOMER_NO_SHOW")))

            override suspend fun createPartsRequest(bookingId: String, idempotencyKey: String, request: CreatePartsRequestInput) =
                RetrofitResponse.success(ApiEnvelope(data = PartsRequestDto(id = "pr-1", bookingId = bookingId, partName = request.partName, quantity = request.quantity, partSource = request.partSource, status = "PROVIDER_APPROVED")))

            override suspend fun listPartsRequests(bookingId: String) =
                RetrofitResponse.success(ApiEnvelope(data = emptyList<PartsRequestDto>()))

            override suspend fun refuseCustomerPart(bookingId: String, requestId: String, ifMatch: String?, request: RefuseCustomerPartRequest) =
                RetrofitResponse.success(ApiEnvelope(data = PartsRequestDto(id = requestId, bookingId = bookingId, partName = "Part", quantity = 1, partSource = "CUSTOMER_SUPPLIED", status = "CUSTOMER_PART_REFUSED", refusalReason = request.refusalReason)))

            override suspend fun recordPartsUsage(bookingId: String, idempotencyKey: String, request: RecordPartsUsageRequest) =
                RetrofitResponse.success(ApiEnvelope(data = PartsUsageDto(id = "pu-1", bookingId = bookingId, partName = request.partName, quantity = request.quantity, partSource = request.partSource, warrantyDurationDays = request.warrantyDurationDays)))

            override suspend fun listPartsUsage(bookingId: String) =
                RetrofitResponse.success(ApiEnvelope(data = emptyList<PartsUsageDto>()))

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
                RetrofitResponse.success(ApiEnvelope(data = TechnicianProfileDto(id = "tech-me", fullName = "Me", isOnline = true)))

            override suspend fun updateMyOnlineStatus(request: UpdateOnlineStatusRequest) =
                RetrofitResponse.success(ApiEnvelope(data = TechnicianProfileDto(id = "tech-me", fullName = "Me", isOnline = request.online)))

            override suspend fun getMyCalendar(from: String, to: String) =
                RetrofitResponse.success(ApiEnvelope(data = TechnicianCalendarDto(technicianId = "tech-me", fullName = "Me")))

            override suspend fun submitMyScheduleRequest(request: CreateScheduleChangeRequestDto) =
                RetrofitResponse.success(
                    ApiEnvelope(
                        data = ScheduleChangeRequestDto(
                            id = "req-1",
                            technicianId = "tech-me",
                            organizationId = "org-1",
                            requestType = request.requestType,
                            fromDate = request.fromDate,
                            toDate = request.toDate ?: request.fromDate,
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
                            technicianId = "tech-me",
                            organizationId = "org-1",
                            requestType = "LEAVE",
                            fromDate = "2026-12-28",
                            toDate = "2026-12-28",
                            status = "CANCELLED"
                        )
                    )
                )

            override suspend fun listTechnicians(providerId: String?, page: Int, size: Int) =
                RetrofitResponse.success(ApiEnvelope(data = PageResponse<TechnicianProfileDto>()))

            override suspend fun getTechnicianProfile(technicianId: String) =
                RetrofitResponse.success(ApiEnvelope(data = TechnicianProfileDto(id = technicianId, fullName = "Test")))

            override suspend fun getMyCredentials() =
                RetrofitResponse.success(ApiEnvelope(data = emptyList<TechCredentialDto>()))

            override suspend fun getMyEligibility() =
                RetrofitResponse.success(ApiEnvelope(data = emptyList<TechCategoryEligibilityDto>()))

            override suspend fun submitMyCredential(credentialTypeId: String, request: UpsertTechCredentialRequest) =
                RetrofitResponse.success(
                    ApiEnvelope(
                        data = TechCredentialDto(
                            id = "cred-1",
                            credentialTypeId = credentialTypeId,
                            credentialTypeCode = "ELECTRIC_LICENSE",
                            credentialTypeName = "Chứng chỉ điện"
                        )
                    )
                )

            override suspend fun deleteMyCredential(credentialId: String) =
                RetrofitResponse.success(Unit)

            override suspend fun getMyCredentialEvidenceReadUrl(mediaId: String?, objectKey: String?) =
                RetrofitResponse.success(ApiEnvelope(data = EvidenceReadUrlDto(signedUrl = "https://cdn.example/signed.pdf")))
        }

        val repo = TechnicianRepository(fakeApi)
        repo.updateWorkProgress("bk-1", "DIAGNOSED", "Thay tụ quạt", extraCost = 250_000L, evidenceIds = listOf("ev-1"))

        assertEquals(250_000L, recordedRequests[0].extraCost)
        assertEquals("Thay tụ quạt", recordedRequests[0].note)
        assertEquals(listOf("ev-1"), recordedRequests[0].evidenceIds)
        assertEquals(listOf("\"v3\""), sentVersions)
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

    @Test
    fun validatesExpiryDatesFormatsVietnameseDatesAndMapsCredentialStatuses() {
        val requiredEmpty = com.tanh.homecare_mobile.feature.technician.profile.validateAndToExpiryIso("", requiresExpiry = true)
        assertTrue(requiredEmpty.isFailure)

        val optionalEmpty = com.tanh.homecare_mobile.feature.technician.profile.validateAndToExpiryIso("", requiresExpiry = false)
        assertTrue(optionalEmpty.isSuccess)
        assertNull(optionalEmpty.getOrNull())

        val invalidCalendarDate = com.tanh.homecare_mobile.feature.technician.profile.validateAndToExpiryIso("2027-02-30", requiresExpiry = true)
        assertTrue(invalidCalendarDate.isFailure)

        val validDate = com.tanh.homecare_mobile.feature.technician.profile.validateAndToExpiryIso("2028-12-31", requiresExpiry = true)
        assertEquals("2028-12-31T23:59:59Z", validDate.getOrNull())

        assertEquals("31/12/2028", com.tanh.homecare_mobile.feature.technician.profile.formatCredentialDateVi("2028-12-31T05:00:00Z"))
        assertEquals("Đã duyệt", com.tanh.homecare_mobile.feature.technician.profile.credentialStatusVisual("VERIFIED").label)
        assertEquals("Chờ duyệt", com.tanh.homecare_mobile.feature.technician.profile.credentialStatusVisual("PENDING").label)
        assertEquals("Đã hết hạn", com.tanh.homecare_mobile.feature.technician.profile.credentialStatusVisual("EXPIRED").label)
        assertEquals("Chưa nộp", com.tanh.homecare_mobile.feature.technician.profile.credentialStatusVisual("NOT_SUBMITTED").label)
    }

    @Test
    fun technicianCredentialRepositoryFetchesSubmitsDeletesAndReadsSignedUrl() = runTest {
        val submittedRequests = mutableListOf<Pair<String, UpsertTechCredentialRequest>>()
        val deletedIds = mutableListOf<String>()
        val apiType = TechnicianApiService::class.java
        val api = java.lang.reflect.Proxy.newProxyInstance(apiType.classLoader, arrayOf(apiType)) { _, method, args ->
            when (method.name) {
                "getMyCredentials" -> RetrofitResponse.success(
                    ApiEnvelope(
                        data = listOf(
                            TechCredentialDto(
                                id = "cred-1",
                                credentialTypeId = "ctype-1",
                                credentialTypeCode = "HIGH_VOLTAGE_CERT",
                                credentialTypeName = "An toàn điện cao áp",
                                status = "PENDING",
                                effectiveStatus = "PENDING",
                                deletable = true,
                                documents = listOf(TechCredentialDocumentDto(id = "d-1", mediaId = "media-1", fileName = "cert.pdf"))
                            )
                        )
                    )
                )
                "getMyEligibility" -> RetrofitResponse.success(
                    ApiEnvelope(
                        data = listOf(
                            TechCategoryEligibilityDto(
                                categoryId = "cat-1",
                                categoryCode = "ELECTRICAL_REPAIR",
                                categoryName = "Sửa chữa điện dân dụng",
                                requiresQualification = true,
                                eligible = false,
                                requirements = listOf(
                                    TechRequirementEligibilityDto(
                                        requirementId = "req-1",
                                        credentialTypeId = "ctype-1",
                                        credentialTypeCode = "HIGH_VOLTAGE_CERT",
                                        credentialTypeName = "An toàn điện cao áp",
                                        targetScope = "TECHNICIAN",
                                        required = true,
                                        requiresExpiry = true,
                                        effectiveStatus = "PENDING",
                                        satisfied = false
                                    )
                                )
                            )
                        )
                    )
                )
                "submitMyCredential" -> {
                    val ctypeId = args[0] as String
                    val req = args[1] as UpsertTechCredentialRequest
                    submittedRequests += ctypeId to req
                    RetrofitResponse.success(
                        ApiEnvelope(
                            data = TechCredentialDto(
                                id = "cred-1",
                                credentialTypeId = ctypeId,
                                credentialTypeCode = "HIGH_VOLTAGE_CERT",
                                credentialTypeName = "An toàn điện cao áp",
                                expiresAt = req.expiresAt,
                                status = "PENDING",
                                effectiveStatus = "PENDING",
                                deletable = true
                            )
                        )
                    )
                }
                "deleteMyCredential" -> {
                    deletedIds += args[0] as String
                    RetrofitResponse.success(Unit)
                }
                "getMyCredentialEvidenceReadUrl" -> RetrofitResponse.success(
                    ApiEnvelope(data = EvidenceReadUrlDto(signedUrl = "https://storage.example/signed-doc.pdf"))
                )
                else -> throw AssertionError("Unexpected call: ${method.name}")
            }
        } as TechnicianApiService

        val repo = TechnicianRepository(api)
        val creds = repo.getMyCredentials().getOrThrow()
        assertEquals(1, creds.size)
        assertTrue(creds[0].deletable)

        val elig = repo.getMyEligibility().getOrThrow()
        assertEquals("TECHNICIAN", elig[0].requirements[0].targetScope)

        val submitted = repo.submitMyCredential(
            "ctype-1",
            UpsertTechCredentialRequest(
                expiresAt = "2028-12-31T23:59:59Z",
                certificateNumber = "EVN-001",
                issuedBy = "EVN",
                documents = listOf(TechCredentialDocumentInput(mediaId = "media-1", fileName = "cert.pdf"))
            )
        ).getOrThrow()
        assertEquals("2028-12-31T23:59:59Z", submitted.expiresAt)
        assertEquals(1, submittedRequests.size)

        val signedUrl = repo.getMyCredentialEvidenceReadUrl(mediaId = "media-1", objectKey = null).getOrThrow()
        assertEquals("https://storage.example/signed-doc.pdf", signedUrl)

        repo.deleteMyCredential("cred-1").getOrThrow()
        assertEquals(listOf("cred-1"), deletedIds)
    }
}
