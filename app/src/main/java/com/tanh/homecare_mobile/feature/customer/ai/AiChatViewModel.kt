package com.tanh.homecare_mobile.feature.customer.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class AiChatViewModel(
    private val repository: AiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiChatUiState())
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null
    private var submitJob: Job? = null
    private var lastAppliedEventId: String? = null
    private var activeMessageId: String? = null

    fun onDraftChanged(text: String) {
        if (text.length <= MAX_INPUT_CHARS) {
            _uiState.update { it.copy(draftText = text) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun startNewConversation() {
        cancelLocalJobs()
        lastAppliedEventId = null
        activeMessageId = null
        _uiState.update {
            it.copy(
                conversationId = null,
                conversationVersion = 0,
                messages = emptyList(),
                hasMoreHistory = false,
                isLoadingHistory = false,
                historyError = null,
                runPhase = AiRunPhase.IDLE,
                activeRunId = null,
                pendingRetrySubmission = null,
                errorMessage = null,
                canReconnect = false
            )
        }
    }

    fun loadConversations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingConversations = true, conversationsError = null) }
            when (val res = repository.listConversations(limit = 30)) {
                is AiResult.Success -> _uiState.update {
                    it.copy(
                        conversations = res.data,
                        isLoadingConversations = false,
                        conversationsError = null
                    )
                }
                is AiResult.Failure -> _uiState.update {
                    it.copy(
                        isLoadingConversations = false,
                        conversationsError = res.messageVi
                    )
                }
            }
        }
    }

    fun openConversation(conversationId: String, preserveError: Boolean = false) {
        cancelLocalJobs()
        lastAppliedEventId = null
        activeMessageId = null
        _uiState.update {
            it.copy(
                conversationId = conversationId,
                messages = emptyList(),
                hasMoreHistory = false,
                isLoadingHistory = true,
                isLoadingOlderHistory = false,
                historyError = null,
                runPhase = AiRunPhase.IDLE,
                activeRunId = null,
                pendingRetrySubmission = null,
                errorMessage = if (preserveError) it.errorMessage else null,
                canReconnect = false
            )
        }
        viewModelScope.launch {
            when (val res = repository.listMessages(conversationId, limit = 50)) {
                is AiResult.Success -> {
                    val data = res.data
                    // Ignore stale response if user switched conversations while loading
                    if (_uiState.value.conversationId != conversationId) return@launch
                    val mapped = data.items.map { it.toChatItem() }
                    _uiState.update {
                        it.copy(
                            conversationId = data.conversationId,
                            conversationVersion = data.version,
                            messages = mapped,
                            hasMoreHistory = data.hasMore,
                            isLoadingHistory = false,
                            historyError = null
                        )
                    }
                    val activeRun = data.activeRunId
                    if (!activeRun.isNullOrBlank()) {
                        val activeTurn = mapped.lastOrNull { it.runId == activeRun }
                        activeMessageId = activeTurn?.messageId
                        // Never reuse an old cursor when local accumulated text is empty
                        lastAppliedEventId = null
                        subscribeToRun(conversationId, activeRun, initialPhase = AiRunPhase.RUNNING)
                    }
                }
                is AiResult.Failure -> {
                    if (_uiState.value.conversationId != conversationId) return@launch
                    _uiState.update {
                        it.copy(
                            isLoadingHistory = false,
                            historyError = res.messageVi
                        )
                    }
                }
            }
        }
    }

    fun loadOlderHistory() {
        val state = _uiState.value
        val convId = state.conversationId ?: return
        if (!state.hasMoreHistory || state.isLoadingHistory || state.isLoadingOlderHistory) return
        val oldestVersion = state.messages.firstOrNull()?.version ?: return

        _uiState.update { it.copy(isLoadingOlderHistory = true) }
        viewModelScope.launch {
            when (val res = repository.listMessages(convId, limit = 50, beforeVersion = oldestVersion)) {
                is AiResult.Success -> {
                    if (_uiState.value.conversationId != convId) return@launch
                    val older = res.data.items.map { it.toChatItem() }
                    _uiState.update { current ->
                        val existingIds = current.messages.mapTo(HashSet()) { it.messageId }
                        val merged = older.filterNot { it.messageId in existingIds } + current.messages
                        current.copy(
                            messages = merged,
                            hasMoreHistory = res.data.hasMore,
                            isLoadingOlderHistory = false
                        )
                    }
                }
                is AiResult.Failure -> {
                    if (_uiState.value.conversationId != convId) return@launch
                    _uiState.update {
                        it.copy(
                            isLoadingOlderHistory = false,
                            errorMessage = res.messageVi
                        )
                    }
                }
            }
        }
    }

    fun sendTextMessage(overrideText: String? = null, newTask: Boolean = false) {
        val state = _uiState.value
        if (state.isBusy) return
        val content = (overrideText ?: state.draftText).trim()
        if (content.isEmpty() || content.length > MAX_INPUT_CHARS) return
        submitTurn(
            prompt = content,
            turnType = "text",
            newTask = newTask,
            clearDraft = overrideText == null
        )
    }

    fun sendSelection(selectionKind: String, selectedRef: String?, label: String, addressId: String? = null) {
        val state = _uiState.value
        if (state.isBusy) return
        val prompt = label.trim().ifEmpty { "Chọn mục này" }
        submitTurn(
            prompt = prompt,
            turnType = "selection",
            selectionKind = selectionKind,
            selectedRef = selectedRef,
            addressId = addressId,
            clearDraft = false
        )
    }

    fun retryPendingSubmission() {
        val pending = _uiState.value.pendingRetrySubmission ?: return
        if (_uiState.value.isBusy) return
        executeSubmission(pending.conversationId, pending.input)
    }

    fun reconnectActiveRun() {
        val state = _uiState.value
        val convId = state.conversationId ?: return
        val runId = state.activeRunId ?: return
        if (state.runPhase == AiRunPhase.STREAMING || state.runPhase == AiRunPhase.RUNNING) return
        subscribeToRun(convId, runId, initialPhase = AiRunPhase.RECONNECTING)
    }

    fun stopActiveRun() {
        val state = _uiState.value
        val convId = state.conversationId ?: return
        val runId = state.activeRunId ?: return
        if (!state.canStop) return

        _uiState.update { it.copy(runPhase = AiRunPhase.CANCELLING, errorMessage = null) }
        viewModelScope.launch {
            when (val res = repository.cancelRun(convId, runId)) {
                is AiResult.Success -> {
                    if (_uiState.value.conversationId != convId) return@launch
                    applyAuthoritativeRun(res.data)
                }
                is AiResult.Failure -> {
                    // Reconcile actual status on cancel error
                    reconcileRunStatus(convId, runId, fallbackError = res.messageVi)
                }
            }
        }
    }

    private fun submitTurn(
        prompt: String,
        turnType: String,
        selectionKind: String? = null,
        selectedRef: String? = null,
        addressId: String? = null,
        newTask: Boolean = false,
        clearDraft: Boolean
    ) {
        submitJob?.cancel()
        val messageId = UUID.randomUUID().toString()
        val optimistic = AiChatMessageItem(
            id = messageId,
            messageId = messageId,
            prompt = prompt,
            status = "QUEUED"
        )
        activeMessageId = messageId
        lastAppliedEventId = null

        _uiState.update {
            it.copy(
                draftText = if (clearDraft) "" else it.draftText,
                messages = it.messages + optimistic,
                runPhase = AiRunPhase.SUBMITTING,
                errorMessage = null,
                canReconnect = false,
                pendingRetrySubmission = null
            )
        }

        submitJob = viewModelScope.launch {
            val existingConvId = _uiState.value.conversationId
            val convId: String
            val expectedVersion: Int
            if (existingConvId == null) {
                when (val created = repository.createConversation()) {
                    is AiResult.Success -> {
                        convId = created.data.id
                        expectedVersion = created.data.version
                        _uiState.update {
                            it.copy(
                                conversationId = convId,
                                conversationVersion = expectedVersion
                            )
                        }
                    }
                    is AiResult.Failure -> {
                        failOptimisticTurn(messageId, created.messageVi, restoreDraft = if (clearDraft) prompt else null)
                        return@launch
                    }
                }
            } else {
                convId = existingConvId
                expectedVersion = _uiState.value.conversationVersion
            }

            val frozenInput = AiTurnInputDto(
                messageId = messageId,
                expectedVersion = expectedVersion,
                message = prompt,
                addressId = addressId,
                newTask = newTask,
                turnType = turnType,
                selectionKind = selectionKind,
                selectedRef = selectedRef
            )
            executeSubmission(convId, frozenInput)
        }
    }

    private fun executeSubmission(conversationId: String, frozenInput: AiTurnInputDto) {
        submitJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    runPhase = AiRunPhase.SUBMITTING,
                    errorMessage = null,
                    pendingRetrySubmission = null
                )
            }
            when (val res = repository.createRun(conversationId, frozenInput)) {
                is AiResult.Success -> {
                    val run = res.data
                    if (_uiState.value.conversationId != conversationId) return@launch
                    updateTurnByMessageId(frozenInput.messageId) {
                        it.copy(
                            runId = run.runId,
                            version = run.version,
                            status = run.status,
                            errorMessage = null
                        )
                    }
                    _uiState.update {
                        it.copy(
                            conversationVersion = maxOf(it.conversationVersion, run.version),
                            activeRunId = run.runId,
                            pendingRetrySubmission = null
                        )
                    }
                    if (run.status in TERMINAL_STATUSES) {
                        applyAuthoritativeRun(run)
                    } else {
                        subscribeToRun(conversationId, run.runId, initialPhase = AiRunPhase.QUEUED)
                    }
                }
                is AiResult.Failure -> {
                    if (_uiState.value.conversationId != conversationId) return@launch
                    if (res.isConflict) {
                        // Do not blindly retry HTTP 409; reconcile authoritative conversation state.
                        _uiState.update {
                            it.copy(runPhase = AiRunPhase.IDLE, errorMessage = res.messageVi)
                        }
                        openConversation(conversationId, preserveError = true)
                    } else if (res.isNetworkError) {
                        // Preserve exact message_id and frozen payload for idempotent retry
                        updateTurnByMessageId(frozenInput.messageId) {
                            it.copy(status = "FAILED", errorMessage = res.messageVi)
                        }
                        _uiState.update {
                            it.copy(
                                runPhase = AiRunPhase.IDLE,
                                errorMessage = res.messageVi,
                                pendingRetrySubmission = AiPendingSubmission(conversationId, frozenInput)
                            )
                        }
                    } else {
                        failOptimisticTurn(frozenInput.messageId, res.messageVi, restoreDraft = null)
                    }
                }
            }
        }
    }

    private fun subscribeToRun(
        conversationId: String,
        runId: String,
        initialPhase: AiRunPhase
    ) {
        streamJob?.cancel()
        _uiState.update {
            it.copy(
                activeRunId = runId,
                runPhase = initialPhase,
                canReconnect = false,
                errorMessage = null
            )
        }
        streamJob = viewModelScope.launch {
            var attempt = 0
            while (attempt <= MAX_AUTO_RECONNECTS) {
                var reachedTerminal = false
                try {
                    // Only send Last-Event-ID when we still have accumulated local text for this run
                    val currentReply = findTurnByRunOrMessage(runId)?.reply.orEmpty()
                    val cursor = if (currentReply.isNotEmpty()) lastAppliedEventId else null
                    repository.streamRun(conversationId, runId, cursor).collect { event ->
                        if (_uiState.value.conversationId != conversationId) return@collect
                        if (event.eventId != null) {
                            lastAppliedEventId = event.eventId
                        }
                        when (event) {
                            is AiStreamEvent.Status -> {
                                val nextPhase = when (event.status.uppercase()) {
                                    "QUEUED" -> AiRunPhase.QUEUED
                                    "STREAMING" -> AiRunPhase.STREAMING
                                    else -> AiRunPhase.RUNNING
                                }
                                _uiState.update {
                                    if (it.runPhase == AiRunPhase.CANCELLING) it else it.copy(runPhase = nextPhase)
                                }
                            }
                            is AiStreamEvent.Delta -> {
                                if (event.text.isNotEmpty()) {
                                    updateTurnByRunOrMessage(runId) {
                                        it.copy(
                                            runId = runId,
                                            reply = it.reply + event.text,
                                            status = "STREAMING"
                                        )
                                    }
                                    _uiState.update {
                                        if (it.runPhase == AiRunPhase.CANCELLING) it
                                        else it.copy(runPhase = AiRunPhase.STREAMING)
                                    }
                                }
                            }
                            is AiStreamEvent.Done -> {
                                reachedTerminal = true
                                val isSnapshotReplacement = event.eventId == null && !event.reply.isNullOrEmpty()
                                updateTurnByRunOrMessage(runId) { turn ->
                                    val finalReply = when {
                                        isSnapshotReplacement -> event.reply.orEmpty()
                                        turn.reply.isNotEmpty() -> turn.reply
                                        else -> event.reply.orEmpty()
                                    }
                                    turn.copy(
                                        runId = runId,
                                        version = event.version ?: turn.version,
                                        reply = finalReply,
                                        replyKind = event.replyKind ?: turn.replyKind,
                                        requestedFields = event.requestedFields.ifEmpty { turn.requestedFields },
                                        uiBlocks = event.uiBlocks.ifEmpty { turn.uiBlocks },
                                        status = "COMPLETED",
                                        isPartial = false,
                                        errorMessage = null
                                    )
                                }
                                _uiState.update {
                                    it.copy(
                                        conversationVersion = maxOf(
                                            it.conversationVersion,
                                            event.version ?: it.conversationVersion
                                        ),
                                        runPhase = AiRunPhase.IDLE,
                                        activeRunId = null,
                                        canReconnect = false
                                    )
                                }
                                // Reconcile durable PostgreSQL reply when stream done carried no reply text
                                val latestTurn = findTurnByRunOrMessage(runId)
                                if (latestTurn == null || latestTurn.reply.isBlank()) {
                                    reconcileRunStatus(conversationId, runId)
                                }
                            }
                            is AiStreamEvent.Error -> {
                                reachedTerminal = true
                                updateTurnByRunOrMessage(runId) { turn ->
                                    turn.copy(
                                        runId = runId,
                                        status = "FAILED",
                                        isPartial = turn.reply.isNotBlank(),
                                        errorMessage = "Không thể hoàn tất phản hồi. Vui lòng thử lại."
                                    )
                                }
                                _uiState.update {
                                    it.copy(
                                        runPhase = AiRunPhase.IDLE,
                                        activeRunId = null,
                                        canReconnect = false,
                                        errorMessage = "Không thể hoàn tất phản hồi. Vui lòng thử lại."
                                    )
                                }
                            }
                            is AiStreamEvent.Cancelled -> {
                                reachedTerminal = true
                                updateTurnByRunOrMessage(runId) { turn ->
                                    turn.copy(
                                        runId = runId,
                                        status = "CANCELLED",
                                        isPartial = turn.reply.isNotBlank(),
                                        errorMessage = null
                                    )
                                }
                                _uiState.update {
                                    it.copy(
                                        runPhase = AiRunPhase.IDLE,
                                        activeRunId = null,
                                        canReconnect = false
                                    )
                                }
                            }
                        }
                    }
                    if (reachedTerminal) return@launch
                    // Stream ended cleanly without terminal frame -> reconcile authoritative status
                    if (reconcileRunStatus(conversationId, runId)) return@launch
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    if (reconcileRunStatus(conversationId, runId)) return@launch
                }

                attempt++
                if (attempt <= MAX_AUTO_RECONNECTS) {
                    _uiState.update { it.copy(runPhase = AiRunPhase.RECONNECTING) }
                    delay(1200L * attempt)
                }
            }
            // Bounded retries exhausted -> expose manual reconnect without looping forever
            _uiState.update {
                it.copy(
                    runPhase = AiRunPhase.IDLE,
                    canReconnect = true,
                    errorMessage = "Mất kết nối luồng phản hồi. Bạn có thể bấm kết nối lại."
                )
            }
        }
    }

    private suspend fun reconcileRunStatus(
        conversationId: String,
        runId: String,
        fallbackError: String? = null
    ): Boolean {
        if (_uiState.value.conversationId != conversationId) return false
        return when (val res = repository.getRun(conversationId, runId)) {
            is AiResult.Success -> {
                if (_uiState.value.conversationId != conversationId) return false
                if (res.data.status in TERMINAL_STATUSES) {
                    applyAuthoritativeRun(res.data)
                    true
                } else {
                    false
                }
            }
            is AiResult.Failure -> {
                if (_uiState.value.conversationId != conversationId) return false
                if (fallbackError != null) {
                    _uiState.update { it.copy(errorMessage = fallbackError) }
                }
                false
            }
        }
    }

    private fun applyAuthoritativeRun(run: AiTurnViewDto) {
        if (run.status in TERMINAL_STATUSES) {
            streamJob?.cancel()
            updateTurnByRunOrMessage(run.runId) { turn ->
                val durableReply = run.reply?.takeIf { it.isNotBlank() } ?: turn.reply
                turn.copy(
                    runId = run.runId,
                    version = run.version,
                    reply = durableReply,
                    replyKind = run.replyKind ?: turn.replyKind,
                    requestedFields = run.requestedFields.ifEmpty { turn.requestedFields },
                    uiBlocks = run.uiBlocks.ifEmpty { turn.uiBlocks },
                    status = run.status,
                    isPartial = run.status != "COMPLETED" && durableReply.isNotBlank(),
                    errorMessage = if (run.status == "FAILED") "Không thể hoàn tất phản hồi." else null
                )
            }
            _uiState.update {
                it.copy(
                    conversationVersion = maxOf(it.conversationVersion, run.version),
                    runPhase = AiRunPhase.IDLE,
                    activeRunId = null,
                    canReconnect = false
                )
            }
        }
    }

    private fun failOptimisticTurn(messageId: String, error: String, restoreDraft: String?) {
        updateTurnByMessageId(messageId) {
            it.copy(status = "FAILED", errorMessage = error)
        }
        _uiState.update {
            it.copy(
                draftText = restoreDraft ?: it.draftText,
                runPhase = AiRunPhase.IDLE,
                errorMessage = error
            )
        }
    }

    private fun findTurnByRunOrMessage(runId: String): AiChatMessageItem? {
        val list = _uiState.value.messages
        return list.lastOrNull { it.runId == runId }
            ?: activeMessageId?.let { mid -> list.lastOrNull { it.messageId == mid } }
    }

    private fun updateTurnByMessageId(
        messageId: String,
        transform: (AiChatMessageItem) -> AiChatMessageItem
    ) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { if (it.messageId == messageId) transform(it) else it }
            )
        }
    }

    private fun updateTurnByRunOrMessage(
        runId: String,
        transform: (AiChatMessageItem) -> AiChatMessageItem
    ) {
        val targetMsgId = activeMessageId
        _uiState.update { state ->
            var matched = false
            val updated = state.messages.map { item ->
                if (item.runId == runId || (item.runId == null && targetMsgId != null && item.messageId == targetMsgId)) {
                    matched = true
                    transform(item)
                } else {
                    item
                }
            }
            if (matched) state.copy(messages = updated) else state
        }
    }

    private fun cancelLocalJobs() {
        streamJob?.cancel()
        streamJob = null
        submitJob?.cancel()
        submitJob = null
    }

    override fun onCleared() {
        cancelLocalJobs()
        super.onCleared()
    }

    companion object {
        const val MAX_INPUT_CHARS = 4000
        private const val MAX_AUTO_RECONNECTS = 2
        private val TERMINAL_STATUSES = setOf("COMPLETED", "FAILED", "CANCELLED")
    }
}

private fun AiMessageTurnDto.toChatItem(): AiChatMessageItem = AiChatMessageItem(
    id = messageId,
    messageId = messageId,
    runId = runId,
    version = version,
    prompt = prompt,
    reply = reply.orEmpty(),
    replyKind = replyKind,
    requestedFields = requestedFields,
    uiBlocks = uiBlocks,
    status = status,
    isPartial = status != "COMPLETED" && !reply.isNullOrBlank(),
    errorMessage = if (status == "FAILED") "Không thể hoàn tất phản hồi." else null
)
