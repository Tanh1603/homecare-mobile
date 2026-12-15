package com.tanh.homecare_mobile.feature.customer.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
}
