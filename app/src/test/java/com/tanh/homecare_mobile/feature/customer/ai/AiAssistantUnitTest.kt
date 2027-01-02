package com.tanh.homecare_mobile.feature.customer.ai

import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AiAssistantUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun redisStreamIdComparesNumericallyNotLexicographically() {
        val a = RedisStreamId.parseOrNull("1734220000000-2")!!
        val b = RedisStreamId.parseOrNull("1734220000000-10")!!
        assertTrue(a < b)
        assertNull(RedisStreamId.parseOrNull("invalid"))
    }

    @Test
    fun sseParserHandlesUtf8HeartbeatsDedupAndTerminalSnapshot() {
        val parser = AiSseFrameParser()
        parser.seedCursor("100-1")

        // Heartbeat comment is ignored
        assertNull(parser.feedLine(": keepalive"))

        // Duplicate / older ID is deduplicated
        assertNull(parser.feedLine("id: 100-1"))
        assertNull(parser.feedLine("event: delta"))
        assertNull(parser.feedLine("""data: {"text":"cũ"}"""))
        assertNull(parser.feedLine(""))

        // Newer UTF-8 Vietnamese delta is emitted
        assertNull(parser.feedLine("id: 100-2"))
        assertNull(parser.feedLine("event: delta"))
        assertNull(parser.feedLine("""data: {"text":"Máy lạnh Daikin "}"""))
        val delta = parser.feedLine("") as AiStreamEvent.Delta
        assertEquals("100-2", delta.eventId)
        assertEquals("Máy lạnh Daikin ", delta.text)

        assertNull(parser.feedLine("id: 100-3"))
        assertNull(parser.feedLine("event: status"))
        assertNull(parser.feedLine("""data: {"status":"RUNNING","step":"diagnostic_agent","label":"Đang phân tích hình ảnh…"}"""))
        val st = parser.feedLine("") as AiStreamEvent.Status
        assertEquals("RUNNING", st.status)
        assertEquals("diagnostic_agent", st.step)
        assertEquals("Đang phân tích hình ảnh…", st.label)

        // Terminal snapshot without eventId replaces accumulated reply
        assertNull(parser.feedLine("event: done"))
        assertNull(parser.feedLine("""data: {"status":"COMPLETED","version":1,"reply":"Máy lạnh Daikin còn bảo hành.","ui_blocks":[{"type":"warranty_card","title":"Bảo hành hãng"}]}"""))
        val done = parser.feedLine("") as AiStreamEvent.Done
        assertNull(done.eventId)
        assertEquals("Máy lạnh Daikin còn bảo hành.", done.reply)
        assertEquals(1, done.uiBlocks.size)
        assertEquals("warranty_card", done.uiBlocks.first().type)
    }

    @Test
    fun viewModelRetriesWithFrozenMessageIdAndReconcilesStreamCompletion() = runTest {
        val submittedInputs = mutableListOf<AiTurnInputDto>()
        var failFirstRun = true

        val fakeRepo = object : AiRepository {
            override suspend fun createConversation(): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = "conv-1", version = 0, busy = false))

            override suspend fun listConversations(limit: Int): AiResult<List<AiConversationDto>> =
                AiResult.Success(emptyList())

            override suspend fun getConversation(conversationId: String): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = conversationId, version = 1, busy = false))

            override suspend fun listMessages(
                conversationId: String,
                limit: Int,
                beforeVersion: Int?
            ): AiResult<AiConversationMessagesDto> = AiResult.Success(
                AiConversationMessagesDto(conversationId = conversationId, version = 1, busy = false)
            )

            override suspend fun createRun(conversationId: String, input: AiTurnInputDto): AiResult<AiTurnViewDto> {
                submittedInputs.add(input)
                if (failFirstRun) {
                    failFirstRun = false
                    return AiResult.Failure(isNetworkError = true, messageVi = "Mất kết nối")
                }
                return AiResult.Success(
                    AiTurnViewDto(runId = "run-1", messageId = input.messageId, version = 1, status = "QUEUED")
                )
            }

            override suspend fun getRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(
                    AiTurnViewDto(
                        runId = runId,
                        messageId = submittedInputs.last().messageId,
                        version = 1,
                        reply = "Dịch vụ vệ sinh máy lạnh",
                        status = "COMPLETED"
                    )
                )

            override suspend fun cancelRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(
                    AiTurnViewDto(
                        runId = runId,
                        messageId = submittedInputs.last().messageId,
                        version = 1,
                        status = "CANCELLED"
                    )
                )

            override fun streamRun(conversationId: String, runId: String, lastEventId: String?): Flow<AiStreamEvent> = flow {
                emit(AiStreamEvent.Status("100-1", "RUNNING"))
                emit(AiStreamEvent.Delta("100-2", "Dịch vụ "))
                emit(AiStreamEvent.Delta("100-3", "vệ sinh máy lạnh"))
                emit(
                    AiStreamEvent.Done(
                        eventId = "100-4",
                        version = 1,
                        reply = null,
                        replyKind = "answer",
                        requestedFields = emptyList(),
                        uiBlocks = listOf(
                            AiUiBlockDto(
                                type = "service_card",
                                resourceId = "svc-uuid-1",
                                title = "Vệ sinh máy lạnh",
                                priceType = "FIXED",
                                priceVnd = 150000L,
                                ratingAvg = 4.8,
                                reviewCount = 120
                            )
                        )
                    )
                )
            }
        }

        val vm = AiChatViewModel(fakeRepo)
        vm.onDraftChanged("Tìm dịch vụ vệ sinh máy lạnh")
        vm.sendTextMessage()
        advanceUntilIdle()

        // First attempt failed with network error -> frozen retry preserved
        assertEquals(1, submittedInputs.size)
        assertNotNull(vm.uiState.value.pendingRetrySubmission)
        val firstMessageId = submittedInputs.first().messageId

        // Retry reuses the EXACT same message_id and expected_version
        vm.retryPendingSubmission()
        advanceUntilIdle()

        assertEquals(2, submittedInputs.size)
        assertEquals(firstMessageId, submittedInputs[1].messageId)
        assertEquals(0, submittedInputs[1].expectedVersion)
        assertNull(vm.uiState.value.pendingRetrySubmission)
        assertFalse(vm.uiState.value.isBusy)

        val turn = vm.uiState.value.messages.single()
        assertEquals("COMPLETED", turn.status)
        assertEquals("Dịch vụ vệ sinh máy lạnh", turn.reply)
        assertEquals(1, turn.uiBlocks.size)
        assertEquals("svc-uuid-1", turn.uiBlocks.first().resourceId)
    }

    @Test
    fun composerBlockedWhileHistoryLoadingAndWhenReconnectExhaustedWithActiveRun() = runTest {
        val historyGate = CompletableDeferred<AiResult<AiConversationMessagesDto>>()
        var createRunCalls = 0
        val repo = object : AiRepository {
            override suspend fun createConversation(): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = "conv-1", version = 0))
            override suspend fun listConversations(limit: Int): AiResult<List<AiConversationDto>> =
                AiResult.Success(emptyList())
            override suspend fun getConversation(conversationId: String): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = conversationId, version = 1))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?): AiResult<AiConversationMessagesDto> =
                historyGate.await()
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto): AiResult<AiTurnViewDto> {
                createRunCalls++
                return AiResult.Success(AiTurnViewDto(runId = "run-1", messageId = input.messageId, version = 1, status = "QUEUED"))
            }
            override suspend fun getRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "msg-1", version = 1, status = "RUNNING"))
            override suspend fun cancelRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "msg-1", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?): Flow<AiStreamEvent> = flow {
                throw IOException("connection dropped")
            }
        }

        val vm = AiChatViewModel(repo)
        vm.openConversation("conv-1")
        // While history is loading, composer must be busy and ignore sends
        assertTrue(vm.uiState.value.isLoadingHistory)
        assertTrue(vm.uiState.value.isBusy)
        vm.onDraftChanged("Xin chào")
        vm.sendTextMessage()
        assertEquals(0, createRunCalls)

        // Complete history load with an active run whose stream drops past MAX_AUTO_RECONNECTS
        historyGate.complete(
            AiResult.Success(
                AiConversationMessagesDto(
                    conversationId = "conv-1",
                    version = 1,
                    busy = true,
                    activeRunId = "run-1",
                    items = listOf(AiMessageTurnDto(messageId = "msg-1", runId = "run-1", version = 1, prompt = "Xin chào", status = "RUNNING"))
                )
            )
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.canReconnect)
        assertEquals("run-1", vm.uiState.value.activeRunId)
        assertTrue(vm.uiState.value.isBusy)
        assertTrue(vm.uiState.value.canStop)
        vm.sendTextMessage()
        assertEquals(0, createRunCalls)
    }

    @Test
    fun stopResponseIgnoredWhenConversationSwitchedAnd409ErrorPreserved() = runTest {
        val cancelGate = CompletableDeferred<AiResult<AiTurnViewDto>>()
        var failConflict = true
        val repo = object : AiRepository {
            override suspend fun createConversation(): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = "conv-1", version = 0))
            override suspend fun listConversations(limit: Int): AiResult<List<AiConversationDto>> =
                AiResult.Success(emptyList())
            override suspend fun getConversation(conversationId: String): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = conversationId, version = 1))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?): AiResult<AiConversationMessagesDto> =
                when (conversationId) {
                    "conv-1" -> AiResult.Success(
                        AiConversationMessagesDto(
                            conversationId = "conv-1",
                            version = 2,
                            busy = false,
                            hasMore = beforeVersion == null,
                            items = if (beforeVersion == 2) {
                                listOf(AiMessageTurnDto(messageId = "m-1", runId = "r-1", version = 1, prompt = "Cũ", reply = "Trả lời cũ", status = "COMPLETED"))
                            } else {
                                listOf(AiMessageTurnDto(messageId = "m-2", runId = "r-2", version = 2, prompt = "Mới", reply = "Trả lời mới", status = "COMPLETED"))
                            }
                        )
                    )
                    else -> AiResult.Success(AiConversationMessagesDto(conversationId = conversationId, version = 0, busy = false))
                }
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto): AiResult<AiTurnViewDto> =
                if (failConflict) {
                    failConflict = false
                    AiResult.Failure(httpCode = 409, isConflict = true, messageVi = "Đang xử lý yêu cầu khác")
                } else {
                    AiResult.Success(AiTurnViewDto(runId = "run-2", messageId = input.messageId, version = 1, status = "QUEUED"))
                }
            override suspend fun getRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m-2", version = 2, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                cancelGate.await()
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?): Flow<AiStreamEvent> = flow {
                awaitCancellation()
            }
        }

        val vm = AiChatViewModel(repo)
        // 1. 409 conflict preserves errorMessage across openConversation reload
        vm.openConversation("conv-1")
        advanceUntilIdle()
        vm.onDraftChanged("Câu hỏi 409")
        vm.sendTextMessage()
        advanceUntilIdle()
        assertEquals("Đang xử lý yêu cầu khác", vm.uiState.value.errorMessage)

        // 2. Pagination loads older history beforeVersion = 2
        assertTrue(vm.uiState.value.hasMoreHistory)
        vm.loadOlderHistory()
        advanceUntilIdle()
        assertEquals(listOf("m-1", "m-2"), vm.uiState.value.messages.map { it.messageId })
        assertFalse(vm.uiState.value.hasMoreHistory)

        // 3. Switching conversation while stopActiveRun is in-flight ignores stale cancel response
        vm.onDraftChanged("Chạy mới")
        vm.sendTextMessage()
        advanceUntilIdle()
        vm.stopActiveRun()
        vm.openConversation("conv-2")
        advanceUntilIdle()
        cancelGate.complete(
            AiResult.Success(AiTurnViewDto(runId = "run-2", messageId = "m-x", version = 99, status = "CANCELLED"))
        )
        advanceUntilIdle()
        assertEquals("conv-2", vm.uiState.value.conversationId)
        assertEquals(0, vm.uiState.value.conversationVersion)
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun v2DeviceContextAddressSelectionAndStudyTelemetryWorkEndToEnd() = runTest {
        val capturedInputs = mutableListOf<AiTurnInputDto>()
        val capturedTelemetry = mutableListOf<AiStudyTelemetryEventDto>()
        var failNextCreateRun = true
        var streamEndsWithoutDone = false
        val repo = object : AiRepository {
            override suspend fun createConversation(): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = "conv-v2", version = 0))
            override suspend fun listConversations(limit: Int): AiResult<List<AiConversationDto>> =
                AiResult.Success(emptyList())
            override suspend fun getConversation(conversationId: String): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = conversationId, version = 0))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?): AiResult<AiConversationMessagesDto> =
                AiResult.Success(AiConversationMessagesDto(conversationId = conversationId, version = 0, busy = false))
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto): AiResult<AiTurnViewDto> {
                capturedInputs += input
                if (failNextCreateRun) {
                    failNextCreateRun = false
                    return AiResult.Failure(httpCode = 422, messageVi = "Tham chiếu không hợp lệ")
                }
                return AiResult.Success(
                    AiTurnViewDto(runId = "run-${capturedInputs.size}", messageId = input.messageId, version = capturedInputs.size, status = "QUEUED")
                )
            }
            override suspend fun getRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(
                    AiTurnViewDto(runId = runId, messageId = "m", version = capturedInputs.size, reply = "Xong qua REST", replyKind = "answer", status = "COMPLETED")
                )
            override suspend fun cancelRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?): Flow<AiStreamEvent> = flow {
                if (streamEndsWithoutDone) {
                    return@flow
                }
                emit(AiStreamEvent.Delta(eventId = "1-0", text = "Đã xác nhận lựa chọn."))
                emit(
                    AiStreamEvent.Done(
                        eventId = "2-0",
                        reply = null,
                        version = capturedInputs.size,
                        replyKind = "answer",
                        requestedFields = emptyList(),
                        uiBlocks = emptyList()
                    )
                )
            }
            override suspend fun recordStudyTelemetry(events: List<AiStudyTelemetryEventDto>): AiResult<Int> {
                capturedTelemetry += events
                return AiResult.Success(events.size)
            }
        }

        val vm = AiChatViewModel(repo)
        vm.configureStudySession(sessionId = "sess-42", taskCode = "T1_BOOK_AC", condition = "AI_ASSISTED")

        // 1. Failed device selection must NOT prematurely set confirmedDeviceId
        vm.sendSelection(selectionKind = "device", selectedRef = "bad-ref", label = "Máy lạnh lỗi", resourceId = "dev-uuid-bad")
        advanceUntilIdle()
        assertNull(vm.uiState.value.confirmedDeviceId)

        // 2. Accepted device selection persists confirmedDeviceId
        vm.sendSelection(selectionKind = "device", selectedRef = "dev-ref-1", label = "Máy lạnh Daikin", resourceId = "dev-uuid-1")
        advanceUntilIdle()
        assertEquals("dev-uuid-1", vm.uiState.value.confirmedDeviceId)
        assertEquals("selection", capturedInputs.last().turnType)
        assertEquals("device", capturedInputs.last().selectionKind)
        assertEquals("dev-ref-1", capturedInputs.last().selectedRef)

        // 3. saved_address selection sends fixed non-PII message (never leaks label) and completes via REST reconciliation
        streamEndsWithoutDone = true
        vm.sendSelection(selectionKind = "saved_address", selectedRef = null, label = "Nhà anh Tuấn 0909123456", addressId = "addr-uuid-9")
        advanceUntilIdle()
        assertEquals("saved_address", capturedInputs.last().selectionKind)
        assertEquals("addr-uuid-9", capturedInputs.last().addressId)
        assertEquals("Đã chọn địa chỉ đã lưu", capturedInputs.last().message)

        // 4. Native handoff + response_kind (NOT reply_kind) + deduped ai_response_completed across SSE & REST
        vm.onNativeHandoffOpened(AiNativeDestination.ServiceBooking(serviceId = "srv-1", providerId = "prov-1", deviceId = "dev-uuid-1"))
        advanceUntilIdle()
        val completedEvents = capturedTelemetry.filter { it.eventType == "ai_response_completed" }
        assertEquals(2, completedEvents.size)
        assertTrue(completedEvents.all { it.metadata["response_kind"] == "answer" && !it.metadata.containsKey("reply_kind") })
        assertTrue(capturedTelemetry.any { it.eventType == "native_handoff_opened" })
        assertTrue(capturedTelemetry.all { it.studyCondition == "AI_ASSISTED" && it.studySessionId == "sess-42" })

        vm.startNewConversation()
        assertNull(vm.uiState.value.confirmedDeviceId)
    }

    @Test
    fun retryAfterNetworkErrorPreservesConfirmedDeviceId() = runTest {
        var failNetworkOnce = true
        val repo = object : AiRepository {
            override suspend fun createConversation(): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = "conv-retry-dev", version = 0))
            override suspend fun listConversations(limit: Int): AiResult<List<AiConversationDto>> =
                AiResult.Success(emptyList())
            override suspend fun getConversation(conversationId: String): AiResult<AiConversationDto> =
                AiResult.Success(AiConversationDto(id = conversationId, version = 0))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?): AiResult<AiConversationMessagesDto> =
                AiResult.Success(AiConversationMessagesDto(conversationId = conversationId, version = 0, busy = false))
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto): AiResult<AiTurnViewDto> =
                if (failNetworkOnce) {
                    failNetworkOnce = false
                    AiResult.Failure(isNetworkError = true, messageVi = "Mất kết nối mạng")
                } else {
                    AiResult.Success(AiTurnViewDto(runId = "run-retry-ok", messageId = input.messageId, version = 1, status = "QUEUED"))
                }
            override suspend fun getRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, reply = "OK", status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?): Flow<AiStreamEvent> = flow {
                emit(
                    AiStreamEvent.Done(
                        eventId = "1-0",
                        reply = "Đã chọn thiết bị.",
                        version = 1,
                        replyKind = "answer",
                        requestedFields = emptyList(),
                        uiBlocks = emptyList()
                    )
                )
            }
        }

        val vm = AiChatViewModel(repo)
        vm.sendSelection(
            selectionKind = "device",
            selectedRef = "dev-ref-net",
            label = "Máy lạnh LG",
            resourceId = "dev-uuid-retry"
        )
        advanceUntilIdle()
        // Network error must NOT prematurely set confirmedDeviceId, but must keep it for retry
        assertNull(vm.uiState.value.confirmedDeviceId)
        assertEquals("dev-uuid-retry", vm.uiState.value.pendingRetrySubmission?.pendingConfirmedDeviceId)

        // Retry succeeds -> confirmedDeviceId is now restored and persisted
        vm.retryPendingSubmission()
        advanceUntilIdle()
        assertEquals("dev-uuid-retry", vm.uiState.value.confirmedDeviceId)
        assertNull(vm.uiState.value.pendingRetrySubmission)
    }

    @Test
    fun studySessionRegistrySyncsManualAndAiAssistedWithAgentCondition() = runTest {
        val captured = mutableListOf<AiStudyTelemetryEventDto>()
        val repo = object : AiRepository {
            override suspend fun createConversation() = AiResult.Success(AiConversationDto(id = "c", version = 0))
            override suspend fun listConversations(limit: Int) = AiResult.Success(emptyList<AiConversationDto>())
            override suspend fun getConversation(conversationId: String) = AiResult.Success(AiConversationDto(id = "c", version = 0))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) =
                AiResult.Success(AiConversationMessagesDto(conversationId = "c", version = 0, busy = false))
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = input.messageId, version = 1, status = "COMPLETED"))
            override suspend fun getRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = "m", version = 1, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = "m", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?) = flow<AiStreamEvent> {}
            override suspend fun recordStudyTelemetry(events: List<AiStudyTelemetryEventDto>): AiResult<Int> {
                captured += events
                return AiResult.Success(events.size)
            }
        }
        try {
            val vm = AiChatViewModel(repo)
            // Inert when no study session is active
            StudySessionRegistry.clear()
            vm.emitStudyEvent(eventType = "screen_viewed", screenName = "Home")
            advanceUntilIdle()
            assertTrue(captured.isEmpty())

            // MANUAL session
            StudySessionRegistry.start("sess-m1", "T1_MANUAL", "MANUAL")
            vm.emitStudyEvent(eventType = "booking_submitted", screenName = "BookingCreateAutoDispatchScreen", success = true)
            advanceUntilIdle()
            assertEquals("MANUAL", captured.last().studyCondition)

            // AI_ASSISTED session (no experimental agent_condition)
            StudySessionRegistry.start("sess-a1", "T1_AI", "AI_ASSISTED")
            vm.emitStudyEvent(eventType = "screen_viewed", screenName = "AiAssistantScreen")
            advanceUntilIdle()
            assertEquals("AI_ASSISTED", captured.last().studyCondition)
            assertFalse(captured.last().metadata.containsKey("agent_condition"))
        } finally {
            StudySessionRegistry.clear()
        }
    }

    @Test
    fun hybridMaintenanceActionDoubleTapNetworkRetryCancelAndHandoffReturn() = runTest {
        val capturedTelemetry = mutableListOf<AiStudyTelemetryEventDto>()
        val repo = object : AiRepository {
            override suspend fun createConversation() = AiResult.Success(AiConversationDto(id = "c", version = 0))
            override suspend fun listConversations(limit: Int) = AiResult.Success(emptyList<AiConversationDto>())
            override suspend fun getConversation(conversationId: String) = AiResult.Success(AiConversationDto(id = "c", version = 0))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) =
                AiResult.Success(AiConversationMessagesDto(conversationId = "c", version = 0, busy = false))
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = input.messageId, version = 1, status = "COMPLETED"))
            override suspend fun getRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = "m", version = 1, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = "m", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?) = flow<AiStreamEvent> {}
            override suspend fun recordStudyTelemetry(events: List<AiStudyTelemetryEventDto>): AiResult<Int> {
                capturedTelemetry += events
                return AiResult.Success(events.size)
            }
        }
        try {
            StudySessionRegistry.start("sess-h1", "T_MAINT", "AI_ASSISTED")
            val vm = AiChatViewModel(repo)
            val key = "msg-1:create_maintenance_schedule:dev-1"
            val seenKeys = mutableListOf<String>()
            var failIoOnce = true

            // 1. Network IOException -> RESULT_UNKNOWN with stable idempotencyKey
            vm.confirmMaintenanceAction(key, "create_maintenance_schedule") { idemKey ->
                seenKeys += idemKey
                if (failIoOnce) {
                    failIoOnce = false
                    Result.failure(IOException("timeout"))
                } else {
                    Result.success("Đã tạo lịch bảo dưỡng.")
                }
            }
            advanceUntilIdle()
            assertEquals(AiActionStatus.RESULT_UNKNOWN, vm.uiState.value.actionStates[key]?.status)
            // Must fix 03: cancelling RESULT_UNKNOWN must NOT claim no changes were made
            vm.cancelMaintenanceAction(key)
            assertEquals(AiActionStatus.RESULT_UNKNOWN, vm.uiState.value.actionStates[key]?.status)
            assertFalse(vm.uiState.value.actionStates[key]?.message?.contains("Không có thay đổi") == true)

            // 2. Retry reuses exact same idempotencyKey -> SUCCEEDED
            vm.confirmMaintenanceAction(key, "create_maintenance_schedule") { idemKey ->
                seenKeys += idemKey
                Result.success("Đã tạo lịch bảo dưỡng.")
            }
            advanceUntilIdle()
            assertEquals(AiActionStatus.SUCCEEDED, vm.uiState.value.actionStates[key]?.status)
            assertEquals(2, seenKeys.size)
            assertEquals(seenKeys[0], seenKeys[1])

            // 3. Double-tap after SUCCEEDED is ignored (no 3rd execution)
            vm.confirmMaintenanceAction(key, "create_maintenance_schedule") {
                seenKeys += "should-not-run"
                Result.success("dup")
            }
            advanceUntilIdle()
            assertEquals(2, seenKeys.size)

            // 4. Cancel another action performs no mutation
            val cancelKey = "msg-2:set_maintenance_reminder:sched-1"
            vm.cancelMaintenanceAction(cancelKey)
            assertEquals(AiActionStatus.CANCELLED, vm.uiState.value.actionStates[cancelKey]?.status)

            // 5. Native handoff opened & returned emits deduplicated telemetry
            vm.onNativeHandoffOpened(AiNativeDestination.ServiceBooking("srv-1"))
            vm.onNativeHandoffReturned()
            vm.onNativeHandoffReturned() // second call must be no-op
            advanceUntilIdle()
            val types = capturedTelemetry.map { it.eventType }
            assertTrue("in_chat_action_confirmed" in types)
            assertTrue("in_chat_action_failed" in types)
            assertTrue("in_chat_action_completed" in types)
            assertEquals(1, types.count { it == "native_handoff_returned" })
            val plainReturn = capturedTelemetry.last { it.eventType == "native_handoff_returned" }
            assertNull(plainReturn.success)

            // 6. RESULT_UNKNOWN blocks changed payload; FAILED rotates idempotencyKey when payload changes
            val rotKey = "msg-3:create_maintenance_schedule:dev-2"
            val rotSeen = mutableListOf<String>()
            vm.confirmMaintenanceAction(rotKey, "create_maintenance_schedule", payloadSignature = "sig-A") { k ->
                rotSeen += k
                Result.failure(IOException("timeout"))
            }
            advanceUntilIdle()
            assertEquals(AiActionStatus.RESULT_UNKNOWN, vm.uiState.value.actionStates[rotKey]?.status)
            // Changed payload while RESULT_UNKNOWN is blocked
            vm.confirmMaintenanceAction(rotKey, "create_maintenance_schedule", payloadSignature = "sig-B") { k ->
                rotSeen += k
                Result.success("should-not-run")
            }
            advanceUntilIdle()
            assertEquals(1, rotSeen.size)

            // Same payload fails with 400 (FAILED) -> changing payload rotates to a fresh idempotencyKey
            vm.confirmMaintenanceAction(rotKey, "create_maintenance_schedule", payloadSignature = "sig-A") { k ->
                rotSeen += k
                Result.failure(IllegalArgumentException("bad date"))
            }
            advanceUntilIdle()
            assertEquals(AiActionStatus.FAILED, vm.uiState.value.actionStates[rotKey]?.status)
            assertEquals(rotSeen[0], rotSeen[1])

            vm.confirmMaintenanceAction(rotKey, "create_maintenance_schedule", payloadSignature = "sig-B") { k ->
                rotSeen += k
                Result.success("ok")
            }
            advanceUntilIdle()
            assertEquals(AiActionStatus.SUCCEEDED, vm.uiState.value.actionStates[rotKey]?.status)
            assertNotEquals(rotSeen[1], rotSeen[2])

            // 7. STALE state and completed handoff outcome
            val staleKey = "msg-4:set_maintenance_reminder:sched-9"
            vm.confirmMaintenanceAction(staleKey, "set_maintenance_reminder") {
                Result.failure(IllegalStateException("STALE:Đã thay đổi"))
            }
            advanceUntilIdle()
            assertEquals(AiActionStatus.STALE, vm.uiState.value.actionStates[staleKey]?.status)

            vm.onNativeHandoffOpened(AiNativeDestination.ServiceBooking("srv-2"))
            vm.markHandoffBookingCompleted("book-12345678")
            advanceUntilIdle()
            assertTrue(vm.uiState.value.handoffOutcomeNote?.contains("book-123") == true)
        } finally {
            StudySessionRegistry.clear()
        }
    }

    @Test
    fun imageAttachmentValidationAndSendUsesDefaultPrompt() = runTest {
        assertEquals("image/jpeg", detectSupportedImageMime(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertEquals("image/png", detectSupportedImageMime(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)))
        assertEquals("image/webp", detectSupportedImageMime("RIFF1234WEBP".toByteArray()))
        assertNull(detectSupportedImageMime("GIF89a".toByteArray()))

        var submitted: AiTurnInputDto? = null
        val repo = object : AiRepository {
            override suspend fun createConversation() = AiResult.Success(AiConversationDto(id = "c-img", version = 0))
            override suspend fun listConversations(limit: Int) = AiResult.Success(emptyList<AiConversationDto>())
            override suspend fun getConversation(conversationId: String) = AiResult.Success(AiConversationDto(id = "c-img", version = 0))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) =
                AiResult.Success(AiConversationMessagesDto(conversationId = "c-img", version = 0, busy = false))
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto): AiResult<AiTurnViewDto> {
                submitted = input
                return AiResult.Success(AiTurnViewDto(runId = "r-img", messageId = input.messageId, version = 1, status = "COMPLETED"))
            }
            override suspend fun getRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = "r-img", messageId = "m", version = 1, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = "r-img", messageId = "m", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?) = flow<AiStreamEvent> {}
            override suspend fun recordStudyTelemetry(events: List<AiStudyTelemetryEventDto>) = AiResult.Success(events.size)
        }
        val vm = AiChatViewModel(repo)
        vm.attachImage("AAAA", "image/gif", "bad.gif", 10)
        assertNull(vm.uiState.value.pendingImage)
        assertNotNull(vm.uiState.value.errorMessage)

        vm.attachImage("AAAA", "image/png", "big.png", AiChatViewModel.MAX_IMAGE_BYTES + 1)
        assertNull(vm.uiState.value.pendingImage)

        vm.attachImage("iVBORw0KGgo=", "image/png", "ac.png", 128)
        assertNotNull(vm.uiState.value.pendingImage)
        assertNull(vm.uiState.value.errorMessage)

        vm.sendTextMessage()
        advanceUntilIdle()
        assertNull(vm.uiState.value.pendingImage)
        assertEquals(AiChatViewModel.DEFAULT_IMAGE_PROMPT, submitted?.message)
        assertEquals("image/png", submitted?.imageMimeType)
        assertEquals("iVBORw0KGgo=", submitted?.imageBase64)
        assertTrue(vm.uiState.value.messages.last().hasImageAttachment)
    }

    @Test
    fun optimisticFirstTurnOfflineFailureSupportsInlineRetryWithoutDuplicate() = runTest {
        var failCreateConversation = true
        val submittedInputs = mutableListOf<AiTurnInputDto>()
        val repo = object : AiRepository {
            override suspend fun createConversation(): AiResult<AiConversationDto> {
                if (failCreateConversation) {
                    failCreateConversation = false
                    return AiResult.Failure(isNetworkError = true, messageVi = "Không có kết nối mạng.")
                }
                return AiResult.Success(AiConversationDto(id = "conv-first", version = 0))
            }
            override suspend fun listConversations(limit: Int) = AiResult.Success(emptyList<AiConversationDto>())
            override suspend fun getConversation(conversationId: String) =
                AiResult.Success(AiConversationDto(id = conversationId, version = 0))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) =
                AiResult.Success(AiConversationMessagesDto(conversationId = conversationId, version = 0, busy = false))
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto): AiResult<AiTurnViewDto> {
                submittedInputs += input
                return AiResult.Success(
                    AiTurnViewDto(
                        runId = "run-first",
                        messageId = input.messageId,
                        version = 1,
                        reply = "Đã kết nối và xử lý xong.",
                        status = "COMPLETED"
                    )
                )
            }
            override suspend fun getRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = submittedInputs.last().messageId, version = 1, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = submittedInputs.last().messageId, version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?) = flow<AiStreamEvent> {}
        }

        val vm = AiChatViewModel(repo)
        vm.onDraftChanged("Máy lạnh nhà tôi không mát")
        vm.sendTextMessage()

        // Immediately optimistic before coroutines finish: draft cleared, bubble shown, SUBMITTING
        assertEquals("", vm.uiState.value.draftText)
        assertEquals(1, vm.uiState.value.messages.size)
        assertEquals("Máy lạnh nhà tôi không mát", vm.uiState.value.messages.single().prompt)
        assertEquals(AiRunPhase.SUBMITTING, vm.uiState.value.runPhase)

        advanceUntilIdle()

        // First-turn offline failure keeps bubble, does NOT restore draft, exposes retry with null conversationId
        assertEquals("", vm.uiState.value.draftText)
        assertEquals(1, vm.uiState.value.messages.size)
        val failedTurn = vm.uiState.value.messages.single()
        assertEquals("FAILED", failedTurn.status)
        assertEquals("Không có kết nối mạng.", failedTurn.errorMessage)
        assertNotNull(vm.uiState.value.pendingRetrySubmission)
        assertNull(vm.uiState.value.pendingRetrySubmission?.conversationId)

        // Retry creates conversation and submits with the EXACT same messageId without duplicating bubble
        vm.retryPendingSubmission()
        assertEquals("QUEUED", vm.uiState.value.messages.single().status)
        assertNull(vm.uiState.value.messages.single().errorMessage)

        advanceUntilIdle()

        assertEquals(1, submittedInputs.size)
        assertEquals(failedTurn.messageId, submittedInputs.single().messageId)
        assertEquals("conv-first", vm.uiState.value.conversationId)
        assertEquals(1, vm.uiState.value.messages.size)
        assertEquals("COMPLETED", vm.uiState.value.messages.single().status)
        assertEquals("Đã kết nối và xử lý xong.", vm.uiState.value.messages.single().reply)
        assertNull(vm.uiState.value.pendingRetrySubmission)
    }

    @Test
    fun multiImageAttachmentsEnforceLimitAndSurviveHistoryReload() = runTest {
        val persistedAttachment = AiTurnAttachmentDto(
            url = "/api/gateway/media/media-42/public",
            mediaId = "media-42",
            name = "ac-filter.jpg",
            mimeType = "image/jpeg"
        )
        val repo = object : AiRepository {
            override suspend fun createConversation() = AiResult.Success(AiConversationDto(id = "c-att", version = 0))
            override suspend fun listConversations(limit: Int) = AiResult.Success(emptyList<AiConversationDto>())
            override suspend fun getConversation(conversationId: String) = AiResult.Success(AiConversationDto(id = "c-att", version = 1))
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) =
                AiResult.Success(
                    AiConversationMessagesDto(
                        conversationId = "c-att",
                        version = 1,
                        busy = false,
                        items = listOf(
                            AiMessageTurnDto(
                                runId = "r-att",
                                messageId = "m-att",
                                version = 1,
                                prompt = "Kiểm tra ảnh máy lạnh",
                                attachments = listOf(persistedAttachment),
                                reply = "Đã xem ảnh.",
                                status = "COMPLETED"
                            )
                        )
                    )
                )
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto) =
                AiResult.Success(AiTurnViewDto(runId = "r-att", messageId = input.messageId, version = 1, status = "COMPLETED"))
            override suspend fun getRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m-att", version = 1, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m-att", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?) = flow<AiStreamEvent> {}
        }

        val vm = AiChatViewModel(repo)
        val sampleBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
        repeat(3) { i ->
            vm.attachImage("AAAA", "image/jpeg", "img-$i.jpg", 128, sampleBytes)
        }
        assertEquals(3, vm.uiState.value.pendingImages.size)
        assertNull(vm.uiState.value.errorMessage)

        // 4th image rejected
        vm.attachImage("AAAA", "image/jpeg", "img-4.jpg", 128, sampleBytes)
        assertEquals(3, vm.uiState.value.pendingImages.size)
        assertNotNull(vm.uiState.value.errorMessage)

        // Remove middle image and send -> optimistic localPreviewBytes populated immediately
        vm.removePendingImage(1)
        assertEquals(2, vm.uiState.value.pendingImages.size)
        vm.sendTextMessage()
        assertEquals(2, vm.uiState.value.messages.single().localPreviewBytes.size)
        assertTrue(vm.uiState.value.pendingImages.isEmpty())
        advanceUntilIdle()

        // Reloading history retains persisted attachments and normalizes /api/gateway/media/ -> /api/v1/media/
        vm.openConversation("c-att")
        advanceUntilIdle()
        val reloaded = vm.uiState.value.messages.single()
        assertEquals(1, reloaded.attachments.size)
        assertEquals("media-42", reloaded.attachments.single().mediaId)
        assertTrue(reloaded.hasImageAttachment)
        assertTrue(resolveAiAttachmentUrl(reloaded.attachments.single().url).contains("/api/v1/media/media-42/public"))
    }

    @Test
    fun conversationCrudSearchPinRenameDeleteAndDraftIsolationWork() = runTest {
        var lastQuery: String? = null
        val store = mutableListOf(
            AiConversationDto(id = "c-1", version = 1, title = "Máy lạnh", pinned = false, updatedAt = "2026-12-28T10:00:00Z"),
            AiConversationDto(id = "c-2", version = 2, title = "Tủ lạnh", pinned = false, updatedAt = "2026-12-28T11:00:00Z")
        )
        val repo = object : AiRepository {
            override suspend fun createConversation() = AiResult.Success(AiConversationDto(id = "c-new", version = 0))
            override suspend fun listConversations(limit: Int) = listConversations(limit, null)
            override suspend fun listConversations(limit: Int, query: String?): AiResult<List<AiConversationDto>> {
                lastQuery = query
                val filtered = if (query.isNullOrBlank()) store.toList() else store.filter {
                    it.title?.contains(query, ignoreCase = true) == true
                }
                return AiResult.Success(filtered)
            }
            override suspend fun updateConversation(conversationId: String, title: String?, pinned: Boolean?): AiResult<AiConversationDto> {
                val idx = store.indexOfFirst { it.id == conversationId }
                val cur = store[idx]
                val next = cur.copy(title = title ?: cur.title, pinned = pinned ?: cur.pinned)
                store[idx] = next
                return AiResult.Success(next)
            }
            override suspend fun deleteConversation(conversationId: String): AiResult<Unit> {
                store.removeAll { it.id == conversationId }
                return AiResult.Success(Unit)
            }
            override suspend fun getConversation(conversationId: String) = AiResult.Success(store.first { it.id == conversationId })
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) =
                AiResult.Success(AiConversationMessagesDto(conversationId = conversationId, version = 1, busy = false))
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = input.messageId, version = 1, status = "COMPLETED"))
            override suspend fun getRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?) = flow<AiStreamEvent> {}
        }

        val vm = AiChatViewModel(repo)
        vm.loadConversations()
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.conversations.size)

        // Pin c-1 -> moves to top
        vm.togglePinConversation("c-1", true)
        advanceUntilIdle()
        assertEquals("c-1", vm.uiState.value.conversations.first().id)
        assertTrue(vm.uiState.value.conversations.first().pinned)

        // Rename c-1
        vm.renameConversation("c-1", "Sửa máy lạnh phòng ngủ")
        advanceUntilIdle()
        assertEquals("Sửa máy lạnh phòng ngủ", vm.uiState.value.conversations.first().title)

        // Search query filters via repository
        vm.onConversationSearchChanged("Tủ lạnh")
        advanceUntilIdle()
        assertEquals("Tủ lạnh", lastQuery)
        assertEquals(listOf("c-2"), vm.uiState.value.conversations.map { it.id })

        // Draft isolation per conversation
        vm.openConversation("c-1")
        advanceUntilIdle()
        vm.onDraftChanged("Nháp cho c-1")
        vm.openConversation("c-2")
        advanceUntilIdle()
        assertEquals("", vm.uiState.value.draftText)
        vm.openConversation("c-1")
        advanceUntilIdle()
        assertEquals("Nháp cho c-1", vm.uiState.value.draftText)

        // Deleting active conversation resets to new conversation
        vm.deleteConversation("c-1")
        advanceUntilIdle()
        assertNull(vm.uiState.value.conversationId)
    }

    @Test
    fun initialLoadAutoResumesBusyConversationAndCrudRollsBackWithoutWipingList() = runTest {
        var failUpdate = false
        val store = mutableListOf(
            AiConversationDto(id = "c-old", version = 1, title = "Cũ", pinned = false, updatedAt = "2026-12-28T09:00:00Z"),
            AiConversationDto(id = "c-busy", version = 2, busy = true, title = "Đang hỏi máy lạnh", activeRunId = "run-live", updatedAt = "2026-12-28T10:00:00Z")
        )
        val repo = object : AiRepository {
            override suspend fun createConversation() = AiResult.Success(AiConversationDto(id = "c-new", version = 0))
            override suspend fun listConversations(limit: Int) = listConversations(limit, null)
            override suspend fun listConversations(limit: Int, query: String?) = AiResult.Success(store.toList())
            override suspend fun updateConversation(conversationId: String, title: String?, pinned: Boolean?): AiResult<AiConversationDto> {
                if (failUpdate) return AiResult.Failure(messageVi = "Lỗi mạng tạm thời")
                val idx = store.indexOfFirst { it.id == conversationId }
                val next = store[idx].copy(title = title ?: store[idx].title, pinned = pinned ?: store[idx].pinned)
                store[idx] = next
                return AiResult.Success(next)
            }
            override suspend fun deleteConversation(conversationId: String) = AiResult.Success(Unit)
            override suspend fun getConversation(conversationId: String) = AiResult.Success(store.first { it.id == conversationId })
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) =
                AiResult.Success(
                    AiConversationMessagesDto(
                        conversationId = conversationId,
                        version = 2,
                        busy = false,
                        items = listOf(
                            AiMessageTurnDto(
                                runId = "run-live",
                                messageId = "msg-live",
                                version = 2,
                                prompt = "Máy lạnh kém lạnh",
                                reply = "Đã kiểm tra.",
                                status = "COMPLETED"
                            )
                        )
                    )
                )
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = input.messageId, version = 1, status = "COMPLETED"))
            override suspend fun getRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?) = flow<AiStreamEvent> {}
        }

        val vm = AiChatViewModel(repo)
        vm.ensureInitialConversationLoaded()
        assertTrue(vm.uiState.value.isInitializing)
        advanceUntilIdle()

        // Auto-resumed the busy conversation and populated TopBar title
        assertFalse(vm.uiState.value.isInitializing)
        assertEquals("c-busy", vm.uiState.value.conversationId)
        assertEquals("Đang hỏi máy lạnh", vm.uiState.value.conversationTitle)

        // Failed rename rolls back title & sets conversationActionError WITHOUT nuking conversations list
        failUpdate = true
        vm.renameConversation("c-busy", "Tên mới sẽ lỗi")
        advanceUntilIdle()
        assertEquals("Đang hỏi máy lạnh", vm.uiState.value.conversationTitle)
        assertEquals(2, vm.uiState.value.conversations.size)
        assertNull(vm.uiState.value.conversationsError)
        assertEquals("Lỗi mạng tạm thời", vm.uiState.value.conversationActionError)
        assertTrue(vm.uiState.value.pendingConversationIds.isEmpty())
    }

    @Test
    fun pinConversationPatchOmitsNullTitleSoBackendNeverWipesTitle() = runTest {
        var capturedBody: kotlinx.serialization.json.JsonObject? = null
        val api = object : AiApiService {
            override suspend fun createConversation() = throw NotImplementedError()
            override suspend fun listConversations(limit: Int, query: String?) = throw NotImplementedError()
            override suspend fun updateConversation(
                conversationId: String,
                body: kotlinx.serialization.json.JsonObject
            ): com.tanh.homecare_mobile.core.network.ApiEnvelope<AiConversationDto> {
                capturedBody = body
                return com.tanh.homecare_mobile.core.network.ApiEnvelope(
                    success = true,
                    code = 200,
                    data = AiConversationDto(id = conversationId, title = "Giữ nguyên tên", pinned = true)
                )
            }
            override suspend fun deleteConversation(conversationId: String) =
                com.tanh.homecare_mobile.core.network.ApiEnvelope(
                    success = true,
                    code = 200,
                    data = AiDeleteConversationResponseDto(deleted = true)
                )
            override suspend fun getConversation(conversationId: String) = throw NotImplementedError()
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) = throw NotImplementedError()
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto) = throw NotImplementedError()
            override suspend fun getRun(conversationId: String, runId: String) = throw NotImplementedError()
            override suspend fun cancelRun(conversationId: String, runId: String) = throw NotImplementedError()
            override suspend fun recordStudyTelemetry(batch: AiStudyTelemetryBatchDto) = throw NotImplementedError()
        }

        val repo = DefaultAiRepository(api)
        val res = repo.updateConversation("c-1", pinned = true)
        assertTrue(res is AiResult.Success)
        val body = capturedBody!!
        assertFalse(body.containsKey("title"))
        assertEquals("true", body["pinned"].toString())

        val delRes = repo.deleteConversation("c-1")
        assertTrue(delRes is AiResult.Success)
    }

    @Test
    fun deleteRacesWithLoadAndConcurrentDeleteRollbackNeverResurrectsSucceededDelete() = runTest {
        val listGate = kotlinx.coroutines.CompletableDeferred<AiResult<List<AiConversationDto>>>()
        val delC1Gate = kotlinx.coroutines.CompletableDeferred<AiResult<Unit>>()
        val delC2Gate = kotlinx.coroutines.CompletableDeferred<AiResult<Unit>>()
        val store = listOf(
            AiConversationDto(id = "c-1", version = 1, title = "Một", updatedAt = "2026-12-28T10:00:00Z"),
            AiConversationDto(id = "c-2", version = 1, title = "Hai", updatedAt = "2026-12-28T09:00:00Z")
        )
        var listCalls = 0
        val repo = object : AiRepository {
            override suspend fun createConversation() = AiResult.Success(AiConversationDto(id = "c-new", version = 0))
            override suspend fun listConversations(limit: Int) = listConversations(limit, null)
            override suspend fun listConversations(limit: Int, query: String?): AiResult<List<AiConversationDto>> {
                listCalls++
                return if (listCalls == 1) AiResult.Success(store) else listGate.await()
            }
            override suspend fun deleteConversation(conversationId: String): AiResult<Unit> = when (conversationId) {
                "c-1" -> delC1Gate.await()
                "c-2" -> delC2Gate.await()
                else -> AiResult.Success(Unit)
            }
            override suspend fun getConversation(conversationId: String) = AiResult.Success(store.first())
            override suspend fun listMessages(conversationId: String, limit: Int, beforeVersion: Int?) =
                AiResult.Success(
                    AiConversationMessagesDto(
                        conversationId = conversationId,
                        version = 1,
                        busy = false,
                        items = listOf(
                            AiMessageTurnDto(
                                runId = "r1",
                                messageId = "m1",
                                version = 1,
                                prompt = "Hỏi c-1",
                                reply = "Đáp c-1",
                                status = "COMPLETED"
                            )
                        )
                    )
                )
            override suspend fun createRun(conversationId: String, input: AiTurnInputDto) =
                AiResult.Success(AiTurnViewDto(runId = "r", messageId = input.messageId, version = 1, status = "COMPLETED"))
            override suspend fun getRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, status = "COMPLETED"))
            override suspend fun cancelRun(conversationId: String, runId: String) =
                AiResult.Success(AiTurnViewDto(runId = runId, messageId = "m", version = 1, status = "CANCELLED"))
            override fun streamRun(conversationId: String, runId: String, lastEventId: String?) = flow<AiStreamEvent> {}
        }

        val vm = AiChatViewModel(repo)
        vm.loadConversations()
        advanceUntilIdle()
        vm.openConversation("c-1")
        advanceUntilIdle()
        vm.onDraftChanged("Nháp c-1")

        // Start stale background loadConversations(), then immediately delete c-1 (will fail) and c-2 (will succeed)
        vm.loadConversations()
        vm.deleteConversation("c-1")
        vm.deleteConversation("c-2")
        // Resolve c-2 delete OK first, then stale listGate, then fail c-1 delete
        delC2Gate.complete(AiResult.Success(Unit))
        listGate.complete(AiResult.Success(store))
        delC1Gate.complete(AiResult.Failure(messageVi = "Không thể xóa c-1"))
        advanceUntilIdle()

        // c-2 MUST stay permanently deleted (never resurrected by c-1 rollback or stale loadConversations)
        assertEquals(listOf("c-1"), vm.uiState.value.conversations.map { it.id })
        // Active c-1 chat + draft MUST be restored since user stayed on the blank new chat
        assertEquals("c-1", vm.uiState.value.conversationId)
        assertEquals("Nháp c-1", vm.uiState.value.draftText)
        assertEquals(1, vm.uiState.value.messages.size)
        assertEquals("Không thể xóa c-1", vm.uiState.value.conversationActionError)
    }
}
