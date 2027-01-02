package com.tanh.homecare_mobile.feature.customer.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.core.media.MediaContentSource
import com.tanh.homecare_mobile.core.media.MediaPurpose
import com.tanh.homecare_mobile.core.media.MediaUploadRepository
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class AiChatViewModel(
    private val repository: AiRepository,
    private val mediaUploadRepository: MediaUploadRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiChatUiState())
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null
    private var submitJob: Job? = null
    private var searchConversationsJob: Job? = null
    private var loadConversationsJob: Job? = null
    private var initialLoadJob: Job? = null
    private var initialLoadAttempted = false
    private val draftsByConversation = mutableMapOf<String, Pair<String, List<AiPendingImageAttachment>>>()
    private var lastAppliedEventId: String? = null
    private var activeMessageId: String? = null
    private var activeStudySessionId: String? = null
    private var activeStudyTaskCode: String? = null
    private var activeStudyCondition: String = "AI_ASSISTED"
    private var turnStartedAtMs: Long? = null
    private val completedTelemetryRunIds = HashSet<String>()

    fun configureStudySession(
        sessionId: String?,
        taskCode: String?,
        condition: String = "AI_ASSISTED"
    ) {
        activeStudySessionId = sessionId?.trim()?.ifEmpty { null }
        activeStudyTaskCode = taskCode?.trim()?.ifEmpty { null }
        activeStudyCondition = if (condition == "MANUAL") "MANUAL" else "AI_ASSISTED"
    }

    fun onNativeHandoffOpened(destination: AiNativeDestination) {
        val actionName = when (destination) {
            is AiNativeDestination.DeviceDetail -> "open_device_detail"
            is AiNativeDestination.ServiceDetail -> "open_service_detail"
            is AiNativeDestination.ServiceBooking -> "open_service_booking"
            is AiNativeDestination.ProviderDetail -> "open_provider_detail"
            is AiNativeDestination.ProductDetail -> "open_product_detail"
            is AiNativeDestination.BookingDetail -> "open_booking_detail"
            is AiNativeDestination.QuotationReview -> "open_quotation_review"
            AiNativeDestination.ActivityOrders -> "open_activity_orders"
            AiNativeDestination.AddressBook -> "open_address_book"
        }
        _uiState.update { it.copy(pendingHandoffTarget = actionName) }
        emitStudyEvent(
            eventType = "native_handoff_opened",
            actionName = actionName,
            success = true
        )
    }

    fun markHandoffOutcome(
        actionName: String,
        summaryNote: String,
        success: Boolean? = true
    ) {
        val target = _uiState.value.pendingHandoffTarget ?: return
        _uiState.update {
            it.copy(
                pendingHandoffTarget = null,
                handoffOutcomeNote = summaryNote
            )
        }
        emitStudyEvent(
            eventType = "native_handoff_returned",
            actionName = actionName,
            success = success,
            metadata = mapOf("handoff_target" to target)
        )
    }

    fun markHandoffBookingCompleted(bookingId: String) {
        markHandoffOutcome(
            actionName = "return_completed_booking",
            summaryNote = "Đã tạo lịch hẹn thành công (${bookingId.take(8)}).",
            success = true
        )
    }

    fun onNativeHandoffReturned() {
        val target = _uiState.value.pendingHandoffTarget ?: return
        _uiState.update {
            it.copy(
                pendingHandoffTarget = null,
                handoffOutcomeNote = "Đã quay lại cuộc trò chuyện."
            )
        }
        // Keep success = null on plain navigation return so business outcome is never
        // falsely recorded as failure when a user approved a quote, paid, or simply peeked.
        emitStudyEvent(
            eventType = "native_handoff_returned",
            actionName = "return_navigated_back_$target",
            success = null,
            metadata = mapOf("handoff_target" to target)
        )
    }

    fun setMaintenanceActionEditing(actionKey: String, editing: Boolean) {
        _uiState.update { state ->
            val current = state.actionStates[actionKey] ?: AiActionExecutionState()
            if (current.status == AiActionStatus.EXECUTING || current.status == AiActionStatus.SUCCEEDED) {
                return@update state
            }
            state.copy(
                actionStates = state.actionStates + (
                    actionKey to current.copy(
                        status = if (editing) AiActionStatus.EDITING else AiActionStatus.AWAITING_CONFIRMATION
                    )
                )
            )
        }
    }

    fun cancelMaintenanceAction(actionKey: String) {
        _uiState.update { state ->
            val current = state.actionStates[actionKey] ?: AiActionExecutionState()
            if (current.status == AiActionStatus.EXECUTING || current.status == AiActionStatus.SUCCEEDED) {
                return@update state
            }
            if (current.status == AiActionStatus.RESULT_UNKNOWN) {
                return@update state.copy(
                    actionStates = state.actionStates + (
                        actionKey to current.copy(
                            message = "Chưa thể hủy vì kết quả thao tác trước chưa xác định. Hãy bấm Thử lại để đối chiếu an toàn với cùng dữ liệu, hoặc kiểm tra trong mục Thiết bị."
                        )
                    )
                )
            }
            state.copy(
                actionStates = state.actionStates + (
                    actionKey to current.copy(
                        status = AiActionStatus.CANCELLED,
                        message = "Đã hủy thao tác. Không có thay đổi nào được thực hiện."
                    )
                )
            )
        }
    }

    fun confirmMaintenanceAction(
        actionKey: String,
        actionType: String,
        payloadSignature: String? = null,
        executor: suspend (idempotencyKey: String) -> Result<String>
    ) {
        val existing = _uiState.value.actionStates[actionKey]
        if (existing?.status == AiActionStatus.EXECUTING || existing?.status == AiActionStatus.SUCCEEDED) {
            return
        }
        val payloadChanged = payloadSignature != null &&
            existing?.submittedPayloadSignature != null &&
            payloadSignature != existing.submittedPayloadSignature
        if (existing?.status == AiActionStatus.RESULT_UNKNOWN && payloadChanged) {
            _uiState.update { state ->
                state.copy(
                    actionStates = state.actionStates + (
                        actionKey to existing.copy(
                            message = "Không thể đổi nội dung khi yêu cầu trước chưa rõ kết quả. Vui lòng thử lại đúng dữ liệu cũ."
                        )
                    )
                )
            }
            return
        }
        val stableKey = when {
            existing?.status == AiActionStatus.FAILED && payloadChanged ->
                "ai-maint-$actionKey-${UUID.randomUUID().toString().take(8)}".take(128)
            !existing?.idempotencyKey.isNullOrBlank() -> existing!!.idempotencyKey!!
            else -> "ai-maint-$actionKey".take(128)
        }
        val frozenSignature = payloadSignature ?: existing?.submittedPayloadSignature
        _uiState.update { state ->
            state.copy(
                actionStates = state.actionStates + (
                    actionKey to AiActionExecutionState(
                        status = AiActionStatus.EXECUTING,
                        message = "Đang thực hiện…",
                        idempotencyKey = stableKey,
                        submittedPayloadSignature = frozenSignature
                    )
                )
            )
        }
        emitStudyEvent(
            eventType = "in_chat_action_confirmed",
            actionName = actionType,
            metadata = mapOf("action_type" to actionType)
        )
        val startedAt = System.currentTimeMillis()
        viewModelScope.launch {
            val result = runCatching { executor(stableKey) }.getOrElse { Result.failure(it) }
            val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
            result.onSuccess { verifiedSummary ->
                _uiState.update { state ->
                    state.copy(
                        actionStates = state.actionStates + (
                            actionKey to AiActionExecutionState(
                                status = AiActionStatus.SUCCEEDED,
                                message = verifiedSummary,
                                idempotencyKey = stableKey,
                                submittedPayloadSignature = frozenSignature
                            )
                        )
                    )
                }
                emitStudyEvent(
                    eventType = "in_chat_action_completed",
                    actionName = actionType,
                    durationMs = elapsed,
                    success = true,
                    metadata = mapOf("action_type" to actionType)
                )
            }.onFailure { err ->
                val isNetwork = err is IOException
                val isStale = err is IllegalStateException && err.message?.startsWith("STALE:") == true
                _uiState.update { state ->
                    state.copy(
                        actionStates = state.actionStates + (
                            actionKey to AiActionExecutionState(
                                status = when {
                                    isStale -> AiActionStatus.STALE
                                    isNetwork -> AiActionStatus.RESULT_UNKNOWN
                                    else -> AiActionStatus.FAILED
                                },
                                message = when {
                                    isStale -> err.message?.removePrefix("STALE:").orEmpty().trim()
                                    isNetwork -> "Mất kết nối khi xác nhận. Bạn có thể bấm thử lại an toàn với đúng dữ liệu cũ."
                                    else -> err.message?.takeIf { it.isNotBlank() } ?: "Không thể thực hiện thao tác."
                                },
                                idempotencyKey = stableKey,
                                submittedPayloadSignature = frozenSignature
                            )
                        )
                    )
                }
                emitStudyEvent(
                    eventType = "in_chat_action_failed",
                    actionName = actionType,
                    durationMs = elapsed,
                    success = false,
                    metadata = mapOf("action_type" to actionType)
                )
            }
        }
    }

    fun emitStudyEvent(
        eventType: String,
        screenName: String? = "AiAssistantScreen",
        actionName: String? = null,
        runId: String? = null,
        durationMs: Long? = null,
        success: Boolean? = null,
        metadata: Map<String, String> = emptyMap()
    ) {
        val global = StudySessionRegistry.activeSession.value
        val sessionId = activeStudySessionId ?: global?.sessionId ?: return
        val taskCode = activeStudyTaskCode ?: global?.taskCode ?: return
        val condition = if (activeStudySessionId != null) activeStudyCondition else (global?.studyCondition ?: "AI_ASSISTED")
        val convId = _uiState.value.conversationId
        val event = AiStudyTelemetryEventDto(
            eventType = eventType,
            studyCondition = condition,
            studySessionId = sessionId,
            taskCode = taskCode,
            screenName = screenName,
            actionName = actionName,
            conversationId = convId,
            runId = runId,
            durationMs = durationMs,
            success = success,
            clientTimestampMs = System.currentTimeMillis(),
            metadata = metadata
        )
        viewModelScope.launch {
            runCatching { repository.recordStudyTelemetry(listOf(event)) }
        }
    }

    fun onDraftChanged(text: String) {
        if (text.length <= MAX_INPUT_CHARS) {
            _uiState.update { it.copy(draftText = text) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearConversationActionError() {
        _uiState.update { it.copy(conversationActionError = null) }
    }

    /**
     * Auto-resume the active/running or most recent conversation on first AI screen open.
     * Shows chat shimmer skeleton instead of flashing Welcome -> jumping to history.
     */
    fun ensureInitialConversationLoaded() {
        val current = _uiState.value
        if (initialLoadAttempted || current.conversationId != null || current.messages.isNotEmpty()) {
            return
        }
        initialLoadAttempted = true
        _uiState.update { it.copy(isInitializing = true) }
        initialLoadJob?.cancel()
        initialLoadJob = viewModelScope.launch {
            when (val res = repository.listConversations(limit = 50, query = null)) {
                is AiResult.Success -> {
                    val list = res.data
                    // Guard BEFORE touching conversations so a slow boot never clobbers History search/CRUD.
                    val latest = _uiState.value
                    if (!latest.isInitializing || latest.conversationId != null || latest.messages.isNotEmpty()) {
                        return@launch
                    }
                    _uiState.update {
                        it.copy(
                            conversations = list,
                            conversationsError = null
                        )
                    }
                    val target = list.firstOrNull { it.busy || !it.activeRunId.isNullOrBlank() }
                        ?: list.firstOrNull()
                    if (target != null) {
                        openConversation(target.id)
                    } else {
                        _uiState.update { it.copy(isInitializing = false) }
                    }
                }
                is AiResult.Failure -> {
                    _uiState.update { it.copy(isInitializing = false) }
                }
            }
        }
    }

    fun startNewConversation(saveDraft: Boolean = true) {
        initialLoadAttempted = true
        initialLoadJob?.cancel()
        initialLoadJob = null
        if (saveDraft) {
            saveCurrentDraft()
        }
        cancelLocalJobs()
        lastAppliedEventId = null
        activeMessageId = null
        completedTelemetryRunIds.clear()
        val restored = draftsByConversation["__new__"]
        _uiState.update {
            it.copy(
                conversationId = null,
                conversationTitle = null,
                conversationVersion = 0,
                messages = emptyList(),
                hasMoreHistory = false,
                isInitializing = false,
                isLoadingHistory = false,
                historyError = null,
                draftText = restored?.first ?: "",
                pendingImages = restored?.second ?: emptyList(),
                runPhase = AiRunPhase.IDLE,
                runStatusLabel = null,
                activeRunId = null,
                pendingRetrySubmission = null,
                errorMessage = null,
                canReconnect = false,
                confirmedDeviceId = null,
                actionStates = emptyMap(),
                pendingHandoffTarget = null
            )
        }
    }

    private fun saveCurrentDraft() {
        val state = _uiState.value
        val key = state.conversationId ?: "__new__"
        draftsByConversation[key] = state.draftText to state.pendingImages
    }

    private fun sortConversations(list: List<AiConversationDto>): List<AiConversationDto> =
        list.sortedWith(
            compareByDescending<AiConversationDto> { it.pinned }
                .thenByDescending { it.updatedAt ?: "" }
        )

    fun onConversationSearchChanged(query: String) {
        initialLoadAttempted = true
        initialLoadJob?.cancel()
        initialLoadJob = null
        _uiState.update { it.copy(conversationSearchQuery = query, isInitializing = false) }
        searchConversationsJob?.cancel()
        searchConversationsJob = viewModelScope.launch {
            delay(250L)
            loadConversations(query = query)
        }
    }

    fun loadConversations(query: String? = null) {
        initialLoadAttempted = true
        initialLoadJob?.cancel()
        initialLoadJob = null
        val effectiveQuery = (query ?: _uiState.value.conversationSearchQuery).trim().takeIf { it.isNotEmpty() }
        loadConversationsJob?.cancel()
        loadConversationsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isInitializing = false,
                    isLoadingConversations = true,
                    conversationsError = null
                )
            }
            when (val res = repository.listConversations(limit = 50, query = effectiveQuery)) {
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
                        conversationsError = if (it.conversations.isEmpty()) res.messageVi else null,
                        conversationActionError = if (it.conversations.isNotEmpty()) res.messageVi else it.conversationActionError
                    )
                }
            }
        }
    }

    fun togglePinConversation(conversationId: String, pinned: Boolean) {
        val currentState = _uiState.value
        if (conversationId in currentState.pendingConversationIds) return
        val previousItem = currentState.conversations.firstOrNull { it.id == conversationId }
        searchConversationsJob?.cancel()
        loadConversationsJob?.cancel()
        _uiState.update { state ->
            val replaced = state.conversations.map {
                if (it.id == conversationId) it.copy(pinned = pinned) else it
            }
            state.copy(
                conversations = sortConversations(replaced),
                isLoadingConversations = false,
                pendingConversationIds = state.pendingConversationIds + conversationId,
                conversationActionError = null
            )
        }
        viewModelScope.launch {
            when (val res = repository.updateConversation(conversationId, pinned = pinned)) {
                is AiResult.Success -> {
                    val updated = res.data
                    _uiState.update { state ->
                        val replaced = state.conversations.map { if (it.id == conversationId) updated else it }
                        state.copy(
                            conversations = sortConversations(replaced),
                            pendingConversationIds = state.pendingConversationIds - conversationId
                        )
                    }
                }
                is AiResult.Failure -> _uiState.update { state ->
                    val rolledBack = if (previousItem != null) {
                        sortConversations(
                            state.conversations.map { if (it.id == conversationId) previousItem else it }
                        )
                    } else {
                        state.conversations
                    }
                    state.copy(
                        conversations = rolledBack,
                        pendingConversationIds = state.pendingConversationIds - conversationId,
                        conversationActionError = res.messageVi
                    )
                }
            }
        }
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        val trimmed = newTitle.trim().take(120)
        if (trimmed.isEmpty()) return
        val currentState = _uiState.value
        if (conversationId in currentState.pendingConversationIds) return
        val previousItem = currentState.conversations.firstOrNull { it.id == conversationId }
        if (previousItem?.title?.trim() == trimmed) return
        val previousTitle = currentState.conversationTitle
        val isActive = currentState.conversationId == conversationId
        searchConversationsJob?.cancel()
        loadConversationsJob?.cancel()
        _uiState.update { state ->
            state.copy(
                conversations = state.conversations.map {
                    if (it.id == conversationId) it.copy(title = trimmed) else it
                },
                conversationTitle = if (isActive) trimmed else state.conversationTitle,
                isLoadingConversations = false,
                pendingConversationIds = state.pendingConversationIds + conversationId,
                conversationActionError = null
            )
        }
        viewModelScope.launch {
            when (val res = repository.updateConversation(conversationId, title = trimmed)) {
                is AiResult.Success -> {
                    val updated = res.data
                    _uiState.update { state ->
                        state.copy(
                            conversations = state.conversations.map { if (it.id == conversationId) updated else it },
                            conversationTitle = if (state.conversationId == conversationId) {
                                updated.title?.takeIf { t -> t.isNotBlank() } ?: trimmed
                            } else {
                                state.conversationTitle
                            },
                            pendingConversationIds = state.pendingConversationIds - conversationId
                        )
                    }
                }
                is AiResult.Failure -> _uiState.update { state ->
                    val rolledBack = if (previousItem != null) {
                        state.conversations.map { if (it.id == conversationId) previousItem else it }
                    } else {
                        state.conversations
                    }
                    state.copy(
                        conversations = rolledBack,
                        conversationTitle = if (state.conversationId == conversationId) previousTitle else state.conversationTitle,
                        pendingConversationIds = state.pendingConversationIds - conversationId,
                        conversationActionError = res.messageVi
                    )
                }
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        val currentState = _uiState.value
        if (conversationId in currentState.pendingConversationIds) return
        val deletedItem = currentState.conversations.firstOrNull { it.id == conversationId }
        val wasActive = currentState.conversationId == conversationId
        val previousDraft = if (wasActive) {
            currentState.draftText to currentState.pendingImages
        } else {
            draftsByConversation[conversationId]
        }
        val activeSnapshot = if (wasActive) currentState else null
        searchConversationsJob?.cancel()
        loadConversationsJob?.cancel()
        draftsByConversation.remove(conversationId)
        _uiState.update { state ->
            state.copy(
                conversations = state.conversations.filterNot { it.id == conversationId },
                isLoadingConversations = false,
                pendingConversationIds = state.pendingConversationIds + conversationId,
                conversationActionError = null
            )
        }
        if (wasActive) {
            // Pass saveDraft = false so deleted active draft/image bytes never re-enter draftsByConversation.
            startNewConversation(saveDraft = false)
        }
        viewModelScope.launch {
            when (val res = repository.deleteConversation(conversationId)) {
                is AiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            conversations = state.conversations.filterNot { it.id == conversationId },
                            pendingConversationIds = state.pendingConversationIds - conversationId
                        )
                    }
                }
                is AiResult.Failure -> {
                    _uiState.update { state ->
                        val restoredList = if (deletedItem != null && state.conversations.none { it.id == conversationId }) {
                            sortConversations(state.conversations + deletedItem)
                        } else {
                            state.conversations
                        }
                        val canRestoreActive = activeSnapshot != null &&
                            state.conversationId == null &&
                            state.messages.isEmpty() &&
                            state.draftText.isEmpty() &&
                            state.pendingImages.isEmpty()
                        if (!canRestoreActive && previousDraft != null &&
                            (previousDraft.first.isNotEmpty() || previousDraft.second.isNotEmpty())
                        ) {
                            draftsByConversation[conversationId] = previousDraft
                        }
                        if (canRestoreActive) {
                            state.copy(
                                conversations = restoredList,
                                conversationId = activeSnapshot.conversationId,
                                conversationTitle = activeSnapshot.conversationTitle,
                                conversationVersion = activeSnapshot.conversationVersion,
                                messages = activeSnapshot.messages,
                                hasMoreHistory = activeSnapshot.hasMoreHistory,
                                draftText = activeSnapshot.draftText,
                                pendingImages = activeSnapshot.pendingImages,
                                pendingConversationIds = state.pendingConversationIds - conversationId,
                                conversationActionError = res.messageVi
                            )
                        } else {
                            state.copy(
                                conversations = restoredList,
                                pendingConversationIds = state.pendingConversationIds - conversationId,
                                conversationActionError = res.messageVi
                            )
                        }
                    }
                }
            }
        }
    }

    fun openConversation(conversationId: String, preserveError: Boolean = false) {
        initialLoadAttempted = true
        initialLoadJob?.cancel()
        initialLoadJob = null
        if (_uiState.value.conversationId != conversationId) {
            saveCurrentDraft()
        }
        cancelLocalJobs()
        lastAppliedEventId = null
        activeMessageId = null
        completedTelemetryRunIds.clear()
        val restored = draftsByConversation[conversationId]
        val knownTitle = _uiState.value.conversations
            .firstOrNull { it.id == conversationId }
            ?.let { conv ->
                conv.title?.takeIf { it.isNotBlank() } ?: conv.preview?.takeIf { it.isNotBlank() }
            }
        _uiState.update {
            it.copy(
                conversationId = conversationId,
                conversationTitle = knownTitle ?: it.conversationTitle?.takeIf { _ -> it.conversationId == conversationId },
                messages = emptyList(),
                hasMoreHistory = false,
                isInitializing = false,
                isLoadingHistory = true,
                isLoadingOlderHistory = false,
                historyError = null,
                draftText = restored?.first ?: "",
                pendingImages = restored?.second ?: emptyList(),
                runPhase = AiRunPhase.IDLE,
                runStatusLabel = null,
                activeRunId = null,
                pendingRetrySubmission = null,
                errorMessage = if (preserveError) it.errorMessage else null,
                canReconnect = false,
                confirmedDeviceId = null,
                actionStates = emptyMap(),
                pendingHandoffTarget = null
            )
        }
        viewModelScope.launch {
            when (val res = repository.listMessages(conversationId, limit = 50)) {
                is AiResult.Success -> {
                    val data = res.data
                    // Ignore stale response if user switched conversations while loading
                    if (_uiState.value.conversationId != conversationId) return@launch
                    val mapped = data.items.map { it.toChatItem() }
                    val derivedTitle = mapped.firstOrNull()?.prompt?.trim()?.take(80)?.takeIf { it.isNotBlank() }
                    _uiState.update {
                        it.copy(
                            conversationId = data.conversationId,
                            conversationTitle = it.conversationTitle?.takeIf { t -> t.isNotBlank() } ?: derivedTitle,
                            conversationVersion = data.version,
                            messages = mapped,
                            hasMoreHistory = data.hasMore,
                            isInitializing = false,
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

    fun attachImage(
        base64: String,
        mimeType: String,
        displayName: String,
        sizeBytes: Int,
        rawBytes: ByteArray = ByteArray(0)
    ) {
        if (mimeType !in SUPPORTED_IMAGE_MIME_TYPES) {
            onImageAttachError("Chỉ hỗ trợ ảnh định dạng JPEG, PNG hoặc WEBP.")
            return
        }
        if (sizeBytes <= 0 || sizeBytes > MAX_IMAGE_BYTES || base64.isBlank()) {
            onImageAttachError("Ảnh vượt quá giới hạn 5 MB hoặc không hợp lệ.")
            return
        }
        val current = _uiState.value.pendingImages
        if (current.size >= MAX_IMAGES_PER_TURN) {
            onImageAttachError("Mỗi lượt chỉ đính kèm tối đa $MAX_IMAGES_PER_TURN ảnh.")
            return
        }
        _uiState.update {
            it.copy(
                pendingImages = (it.pendingImages + AiPendingImageAttachment(
                    base64 = base64,
                    mimeType = mimeType,
                    displayName = displayName.ifBlank { "anh-chan-doan" },
                    sizeBytes = sizeBytes,
                    rawBytes = rawBytes
                )).take(MAX_IMAGES_PER_TURN),
                errorMessage = null
            )
        }
    }

    fun removePendingImage(index: Int) {
        _uiState.update { state ->
            if (index !in state.pendingImages.indices) state
            else state.copy(pendingImages = state.pendingImages.filterIndexed { i, _ -> i != index })
        }
    }

    fun clearPendingImage() {
        _uiState.update { it.copy(pendingImages = emptyList()) }
    }

    fun onImageAttachError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun sendTextMessage(overrideText: String? = null, newTask: Boolean = false) {
        val state = _uiState.value
        if (state.isBusy) return
        val images = if (overrideText == null) state.pendingImages.take(MAX_IMAGES_PER_TURN) else emptyList()
        val rawContent = (overrideText ?: state.draftText).trim()
        val content = rawContent.ifEmpty {
            if (images.isNotEmpty()) DEFAULT_IMAGE_PROMPT else ""
        }
        if (content.isEmpty() || content.length > MAX_INPUT_CHARS) return
        turnStartedAtMs = System.currentTimeMillis()
        emitStudyEvent(
            eventType = "ai_message_sent",
            actionName = when {
                images.isNotEmpty() -> "send_image"
                overrideText != null -> "send_suggestion"
                else -> "send_text"
            }
        )
        submitTurn(
            prompt = content,
            turnType = "text",
            pendingImages = images,
            newTask = newTask,
            clearDraft = overrideText == null
        )
    }

    fun sendSelection(
        selectionKind: String,
        selectedRef: String?,
        label: String,
        addressId: String? = null,
        resourceId: String? = null
    ) {
        val state = _uiState.value
        if (state.isBusy) return
        turnStartedAtMs = System.currentTimeMillis()
        emitStudyEvent(
            eventType = "clarification_selected",
            actionName = "select_$selectionKind",
            metadata = mapOf("selection_kind" to selectionKind)
        )
        val prompt = if (selectionKind == "saved_address") {
            "Đã chọn địa chỉ đã lưu"
        } else {
            label.trim().ifEmpty { "Chọn mục này" }
        }
        val pendingDeviceId = if (selectionKind == "device") resourceId?.takeIf { it.isNotBlank() } else null
        submitTurn(
            prompt = prompt,
            turnType = "selection",
            selectionKind = selectionKind,
            selectedRef = selectedRef,
            addressId = addressId,
            pendingConfirmedDeviceId = pendingDeviceId,
            clearDraft = false
        )
    }

    fun retryPendingSubmission() {
        val pending = _uiState.value.pendingRetrySubmission ?: return
        if (_uiState.value.isBusy) return
        val existingConvId = pending.conversationId ?: _uiState.value.conversationId
        if (existingConvId != null) {
            executeSubmission(
                existingConvId,
                pending.input,
                pendingConfirmedDeviceId = pending.pendingConfirmedDeviceId
            )
            return
        }
        submitJob?.cancel()
        updateTurnByMessageId(pending.input.messageId) {
            it.copy(status = "QUEUED", errorMessage = null)
        }
        _uiState.update {
            it.copy(
                runPhase = AiRunPhase.SUBMITTING,
                errorMessage = null,
                pendingRetrySubmission = null
            )
        }
        submitJob = viewModelScope.launch {
            when (val created = repository.createConversation()) {
                is AiResult.Success -> {
                    val convId = created.data.id
                    val version = created.data.version
                    _uiState.update {
                        it.copy(
                            conversationId = convId,
                            conversationTitle = it.conversationTitle ?: pending.input.message.trim().take(80),
                            conversationVersion = version
                        )
                    }
                    executeSubmission(
                        convId,
                        pending.input.copy(expectedVersion = version),
                        pendingConfirmedDeviceId = pending.pendingConfirmedDeviceId
                    )
                }
                is AiResult.Failure -> {
                    if (created.isNetworkError) {
                        updateTurnByMessageId(pending.input.messageId) {
                            it.copy(status = "FAILED", errorMessage = created.messageVi)
                        }
                        _uiState.update {
                            it.copy(
                                runPhase = AiRunPhase.IDLE,
                                errorMessage = created.messageVi,
                                pendingRetrySubmission = pending
                            )
                        }
                    } else {
                        failOptimisticTurn(pending.input.messageId, created.messageVi, restoreDraft = null)
                    }
                }
            }
        }
    }

    fun retryFailedTurn(turn: AiChatMessageItem) {
        val state = _uiState.value
        if (state.isBusy) return
        val convId = state.conversationId ?: return
        val input = AiTurnInputDto(
            messageId = turn.messageId,
            expectedVersion = state.conversationVersion,
            message = turn.prompt,
            retryFailed = true,
            attachments = turn.attachments
        )
        updateTurnByMessageId(turn.messageId) {
            it.copy(
                status = "QUEUED",
                reply = "",
                uiBlocks = emptyList(),
                isPartial = false,
                errorMessage = null
            )
        }
        _uiState.update {
            it.copy(
                runPhase = AiRunPhase.SUBMITTING,
                errorMessage = null,
                pendingRetrySubmission = null
            )
        }
        executeSubmission(convId, input)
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
        pendingImages: List<AiPendingImageAttachment> = emptyList(),
        pendingConfirmedDeviceId: String? = null,
        newTask: Boolean = false,
        clearDraft: Boolean
    ) {
        submitJob?.cancel()
        val messageId = UUID.randomUUID().toString()
        val primaryImage = pendingImages.firstOrNull()
        val localPreviews = pendingImages.mapNotNull { it.rawBytes.takeIf { b -> b.isNotEmpty() } }
        val optimistic = AiChatMessageItem(
            id = messageId,
            messageId = messageId,
            prompt = prompt,
            localPreviewBytes = localPreviews,
            status = "QUEUED",
            hasImageAttachment = pendingImages.isNotEmpty()
        )
        activeMessageId = messageId
        lastAppliedEventId = null

        _uiState.update {
            it.copy(
                draftText = if (clearDraft) "" else it.draftText,
                pendingImages = if (clearDraft) emptyList() else it.pendingImages,
                messages = it.messages + optimistic,
                runPhase = AiRunPhase.SUBMITTING,
                runStatusLabel = null,
                errorMessage = null,
                canReconnect = false,
                pendingRetrySubmission = null
            )
        }

        submitJob = viewModelScope.launch {
            val uploadedAttachments = uploadPendingAttachments(pendingImages)
            if (uploadedAttachments.isNotEmpty()) {
                updateTurnByMessageId(messageId) {
                    it.copy(attachments = uploadedAttachments)
                }
            }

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
                                conversationTitle = it.conversationTitle ?: prompt.trim().take(80),
                                conversationVersion = expectedVersion
                            )
                        }
                    }
                    is AiResult.Failure -> {
                        if (created.isNetworkError) {
                            val retryInput = AiTurnInputDto(
                                messageId = messageId,
                                expectedVersion = 0,
                                message = prompt,
                                addressId = addressId,
                                newTask = newTask,
                                turnType = turnType,
                                selectionKind = selectionKind,
                                selectedRef = selectedRef,
                                imageBase64 = primaryImage?.base64,
                                imageMimeType = primaryImage?.mimeType,
                                attachments = uploadedAttachments
                            )
                            updateTurnByMessageId(messageId) {
                                it.copy(status = "FAILED", errorMessage = created.messageVi)
                            }
                            _uiState.update {
                                it.copy(
                                    runPhase = AiRunPhase.IDLE,
                                    errorMessage = created.messageVi,
                                    pendingRetrySubmission = AiPendingSubmission(
                                        conversationId = null,
                                        input = retryInput,
                                        pendingConfirmedDeviceId = pendingConfirmedDeviceId
                                    )
                                )
                            }
                        } else {
                            failOptimisticTurn(messageId, created.messageVi, restoreDraft = if (clearDraft) prompt else null)
                        }
                        return@launch
                    }
                }
            } else {
                convId = existingConvId
                expectedVersion = _uiState.value.conversationVersion
            }

            val fallbackImage = if (uploadedAttachments.isEmpty()) primaryImage else null
            val frozenInput = AiTurnInputDto(
                messageId = messageId,
                expectedVersion = expectedVersion,
                message = prompt,
                addressId = addressId,
                newTask = newTask,
                turnType = turnType,
                selectionKind = selectionKind,
                selectedRef = selectedRef,
                imageBase64 = fallbackImage?.base64,
                imageMimeType = fallbackImage?.mimeType,
                attachments = uploadedAttachments
            )
            executeSubmission(convId, frozenInput, pendingConfirmedDeviceId = pendingConfirmedDeviceId)
        }
    }

    private suspend fun uploadPendingAttachments(
        images: List<AiPendingImageAttachment>
    ): List<AiTurnAttachmentDto> {
        val uploader = mediaUploadRepository ?: return emptyList()
        if (images.isEmpty()) return emptyList()
        val uploaded = mutableListOf<AiTurnAttachmentDto>()
        for (img in images.take(MAX_IMAGES_PER_TURN)) {
            val bytes = img.rawBytes
            if (bytes.isEmpty()) continue
            val source = object : MediaContentSource {
                override val fileName: String = img.displayName.ifBlank { "ai-image.jpg" }
                override val contentType: String = img.mimeType
                override val sizeBytes: Long = bytes.size.toLong()
                override fun openInputStream(): InputStream = ByteArrayInputStream(bytes)
            }
            val result = withTimeoutOrNull(12_000L) {
                runCatching {
                    uploader.uploadMedia(
                        purpose = MediaPurpose.PRIVATE_IMAGE,
                        source = source,
                        maxSizeBytes = MAX_IMAGE_BYTES.toLong()
                    )
                }.getOrNull()
            }
            result?.onSuccess { media ->
                val url = "/api/v1/media/${media.mediaId}/read-url"
                uploaded += AiTurnAttachmentDto(
                    url = url,
                    mediaId = media.mediaId,
                    name = img.displayName.take(160),
                    mimeType = img.mimeType
                )
            }
        }
        return uploaded
    }

    private fun executeSubmission(
        conversationId: String,
        frozenInput: AiTurnInputDto,
        pendingConfirmedDeviceId: String? = null
    ) {
        submitJob = viewModelScope.launch {
            updateTurnByMessageId(frozenInput.messageId) {
                it.copy(status = "QUEUED", errorMessage = null)
            }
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
                            pendingRetrySubmission = null,
                            confirmedDeviceId = pendingConfirmedDeviceId ?: it.confirmedDeviceId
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
                                pendingRetrySubmission = AiPendingSubmission(
                                    conversationId = conversationId,
                                    input = frozenInput,
                                    pendingConfirmedDeviceId = pendingConfirmedDeviceId
                                )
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
                                    if (it.runPhase == AiRunPhase.CANCELLING) it
                                    else it.copy(
                                        runPhase = nextPhase,
                                        runStatusLabel = event.label?.takeIf { l -> l.isNotBlank() } ?: it.runStatusLabel
                                    )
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
                                        else it.copy(runPhase = AiRunPhase.STREAMING, runStatusLabel = null)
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
                                emitResponseCompletedIfNeeded(
                                    runId = runId,
                                    replyKind = event.replyKind,
                                    uiBlockCount = event.uiBlocks.size
                                )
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
                    leadText = run.leadText ?: turn.leadText,
                    replyKind = run.replyKind ?: turn.replyKind,
                    requestedFields = run.requestedFields.ifEmpty { turn.requestedFields },
                    uiBlocks = run.uiBlocks.ifEmpty { turn.uiBlocks },
                    status = run.status,
                    isPartial = run.status != "COMPLETED" && durableReply.isNotBlank(),
                    errorMessage = when (run.status) {
                        "FAILED" -> run.reply?.takeIf { it.isNotBlank() } ?: "Không thể hoàn tất phản hồi."
                        "TIMED_OUT" -> run.reply?.takeIf { it.isNotBlank() } ?: "Lượt xử lý đã quá thời gian chờ. Bạn có thể thử gửi lại."
                        else -> null
                    }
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
            if (run.status == "COMPLETED") {
                emitResponseCompletedIfNeeded(
                    runId = run.runId,
                    replyKind = run.replyKind,
                    uiBlockCount = run.uiBlocks.size
                )
            }
        }
    }

    private fun emitResponseCompletedIfNeeded(
        runId: String,
        replyKind: String?,
        uiBlockCount: Int
    ) {
        if (!completedTelemetryRunIds.add(runId)) return
        val elapsedMs = turnStartedAtMs?.let { (System.currentTimeMillis() - it).coerceAtLeast(0L) }
        turnStartedAtMs = null
        emitStudyEvent(
            eventType = "ai_response_completed",
            runId = runId,
            durationMs = elapsedMs,
            success = true,
            metadata = buildMap {
                replyKind?.let { put("response_kind", it) }
                put("ui_block_count", uiBlockCount.toString())
            }
        )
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
        initialLoadJob?.cancel()
        loadConversationsJob?.cancel()
        searchConversationsJob?.cancel()
        cancelLocalJobs()
        super.onCleared()
    }

    companion object {
        const val MAX_INPUT_CHARS = 4000
        const val MAX_IMAGE_BYTES = 5 * 1024 * 1024
        const val MAX_IMAGES_PER_TURN = 3
        val SUPPORTED_IMAGE_MIME_TYPES = setOf("image/jpeg", "image/png", "image/webp")
        const val DEFAULT_IMAGE_PROMPT = "Hãy giúp tôi chẩn đoán sự cố qua hình ảnh này."
        private const val MAX_AUTO_RECONNECTS = 2
        private val TERMINAL_STATUSES = setOf("COMPLETED", "FAILED", "CANCELLED", "TIMED_OUT")
    }
}

private fun AiMessageTurnDto.toChatItem(): AiChatMessageItem = AiChatMessageItem(
    id = messageId,
    messageId = messageId,
    runId = runId,
    version = version,
    prompt = prompt,
    attachments = attachments,
    reply = reply.orEmpty(),
    leadText = leadText,
    replyKind = replyKind,
    requestedFields = requestedFields,
    uiBlocks = uiBlocks,
    status = status,
    isPartial = status != "COMPLETED" && !reply.isNullOrBlank(),
    errorMessage = when (status) {
        "FAILED" -> reply?.takeIf { it.isNotBlank() } ?: "Không thể hoàn tất phản hồi."
        "TIMED_OUT" -> reply?.takeIf { it.isNotBlank() } ?: "Lượt xử lý đã quá thời gian chờ. Bạn có thể thử gửi lại."
        else -> null
    },
    hasImageAttachment = attachments.isNotEmpty()
)
