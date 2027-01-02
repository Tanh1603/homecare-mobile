package com.tanh.homecare_mobile.feature.customer.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AiTurnAttachmentDto(
    val url: String,
    @SerialName("media_id") val mediaId: String? = null,
    val name: String? = null,
    @SerialName("mime_type") val mimeType: String? = null
)

@Serializable
data class AiTurnInputDto(
    @SerialName("message_id") val messageId: String,
    @SerialName("expected_version") val expectedVersion: Int,
    val message: String,
    @SerialName("address_id") val addressId: String? = null,
    @SerialName("new_task") val newTask: Boolean = false,
    @SerialName("retry_failed") val retryFailed: Boolean = false,
    @SerialName("turn_type") val turnType: String = "text",
    @SerialName("selection_kind") val selectionKind: String? = null,
    @SerialName("selected_ref") val selectedRef: String? = null,
    @SerialName("control_action") val controlAction: String? = null,
    @SerialName("image_base64") val imageBase64: String? = null,
    @SerialName("image_mime_type") val imageMimeType: String? = null,
    val attachments: List<AiTurnAttachmentDto> = emptyList()
)

@Serializable
data class AiDiagnosticSourceDto(
    val title: String = "",
    val url: String = "",
    val publisher: String? = null,
    val excerpt: String? = null,
    @SerialName("retrieved_at") val retrievedAt: String? = null,
    @SerialName("applicable_models") val applicableModels: String? = null,
    @SerialName("official_source") val officialSource: Boolean = false
)

@Serializable
data class AiUiBlockDto(
    val type: String,
    @SerialName("selection_ref") val selectionRef: String? = null,
    @SerialName("resource_id") val resourceId: String? = null,
    @SerialName("request_id") val requestId: String? = null,
    @SerialName("provider_id") val providerId: String? = null,
    @SerialName("device_id") val deviceId: String? = null,
    val action: String? = null,
    @SerialName("device_label") val deviceLabel: String? = null,
    @SerialName("current_enabled") val currentEnabled: Boolean? = null,
    @SerialName("desired_enabled") val desiredEnabled: Boolean? = null,
    @SerialName("reminder_lead_time_days") val reminderLeadTimeDays: Int? = null,
    @SerialName("requires_confirmation") val requiresConfirmation: Boolean? = null,
    val observations: List<String> = emptyList(),
    @SerialName("possible_causes") val possibleCauses: List<String> = emptyList(),
    val uncertainty: String? = null,
    @SerialName("safety_status") val safetyStatus: String? = null,
    @SerialName("missing_information") val missingInformation: List<String> = emptyList(),
    @SerialName("recommended_next_step") val recommendedNextStep: String? = null,
    val sources: List<AiDiagnosticSourceDto> = emptyList(),
    val title: String = "",
    val subtitle: String? = null,
    val category: String? = null,
    val status: String? = null,
    @SerialName("price_type") val priceType: String? = null,
    @SerialName("price_vnd") val priceVnd: Long? = null,
    @SerialName("inspection_fee") val inspectionFee: Long? = null,
    @SerialName("rating_avg") val ratingAvg: Double? = null,
    @SerialName("review_count") val reviewCount: Int? = null,
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    @SerialName("available_qty") val availableQty: Int? = null,
    val installable: Boolean? = null,
    @SerialName("due_on") val dueOn: String? = null,
    @SerialName("ends_on") val endsOn: String? = null,
    @SerialName("cadence_months") val cadenceMonths: Int? = null,
    @SerialName("scheduled_start") val scheduledStart: String? = null,
    @SerialName("coverage_matched") val coverageMatched: Boolean? = null,
    val bookable: Boolean? = null,
    @SerialName("slot_verified") val slotVerified: Boolean? = null,
    @SerialName("badge_variant") val badgeVariant: String? = null,
    val items: List<String> = emptyList()
)

@Serializable
data class AiConversationDto(
    val id: String,
    val version: Int = 0,
    val busy: Boolean = false,
    val title: String? = null,
    val pinned: Boolean = false,
    val preview: String? = null,
    @SerialName("active_run_id") val activeRunId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class AiConversationUpdateDto(
    val title: String? = null,
    val pinned: Boolean? = null
)

@Serializable
data class AiDeleteConversationResponseDto(
    val deleted: Boolean = true
)

@Serializable
data class AiTurnViewDto(
    @SerialName("run_id") val runId: String,
    @SerialName("message_id") val messageId: String,
    val version: Int,
    val reply: String? = null,
    @SerialName("lead_text") val leadText: String? = null,
    @SerialName("reply_kind") val replyKind: String? = null,
    @SerialName("requested_fields") val requestedFields: List<String> = emptyList(),
    @SerialName("evidence_refs") val evidenceRefs: List<String> = emptyList(),
    @SerialName("ui_blocks") val uiBlocks: List<AiUiBlockDto> = emptyList(),
    val status: String
)

@Serializable
data class AiMessageTurnDto(
    @SerialName("run_id") val runId: String,
    @SerialName("message_id") val messageId: String,
    val version: Int,
    val prompt: String,
    val attachments: List<AiTurnAttachmentDto> = emptyList(),
    val reply: String? = null,
    @SerialName("lead_text") val leadText: String? = null,
    @SerialName("reply_kind") val replyKind: String? = null,
    @SerialName("requested_fields") val requestedFields: List<String> = emptyList(),
    @SerialName("ui_blocks") val uiBlocks: List<AiUiBlockDto> = emptyList(),
    val status: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("completed_at") val completedAt: String? = null
)

@Serializable
data class AiConversationMessagesDto(
    @SerialName("conversation_id") val conversationId: String,
    val version: Int,
    val busy: Boolean,
    @SerialName("active_run_id") val activeRunId: String? = null,
    val items: List<AiMessageTurnDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false
)

@Serializable
data class AiStudyTelemetryEventDto(
    @SerialName("event_type") val eventType: String,
    @SerialName("study_condition") val studyCondition: String = "AI_ASSISTED",
    @SerialName("study_session_id") val studySessionId: String,
    @SerialName("task_code") val taskCode: String,
    @SerialName("screen_name") val screenName: String? = null,
    @SerialName("action_name") val actionName: String? = null,
    @SerialName("conversation_id") val conversationId: String? = null,
    @SerialName("run_id") val runId: String? = null,
    @SerialName("duration_ms") val durationMs: Long? = null,
    val success: Boolean? = null,
    @SerialName("client_timestamp_ms") val clientTimestampMs: Long? = null,
    val metadata: Map<String, String> = emptyMap()
)

@Serializable
data class AiStudyTelemetryBatchDto(
    val events: List<AiStudyTelemetryEventDto>
)

@Serializable
data class AiStudyTelemetryAckDto(
    val accepted: Int = 0
)

enum class AiActionStatus {
    AWAITING_CONFIRMATION,
    EDITING,
    EXECUTING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    RESULT_UNKNOWN,
    STALE
}

data class AiActionExecutionState(
    val status: AiActionStatus = AiActionStatus.AWAITING_CONFIRMATION,
    val message: String? = null,
    val idempotencyKey: String? = null,
    val submittedPayloadSignature: String? = null
)

enum class AiRunPhase {
    IDLE,
    SUBMITTING,
    QUEUED,
    RUNNING,
    STREAMING,
    RECONNECTING,
    CANCELLING
}

data class AiChatMessageItem(
    val id: String,
    val messageId: String,
    val runId: String? = null,
    val version: Int = 0,
    val prompt: String,
    val attachments: List<AiTurnAttachmentDto> = emptyList(),
    val localPreviewBytes: List<ByteArray> = emptyList(),
    val reply: String = "",
    val leadText: String? = null,
    val replyKind: String? = null,
    val requestedFields: List<String> = emptyList(),
    val uiBlocks: List<AiUiBlockDto> = emptyList(),
    val status: String = "COMPLETED",
    val isPartial: Boolean = false,
    val errorMessage: String? = null,
    val hasImageAttachment: Boolean = false
)

/** Transient in-memory image attachment for multimodal diagnostics; never persisted locally. */
data class AiPendingImageAttachment(
    val base64: String,
    val mimeType: String,
    val displayName: String,
    val sizeBytes: Int,
    val rawBytes: ByteArray = ByteArray(0)
)

data class AiPendingSubmission(
    val conversationId: String?,
    val input: AiTurnInputDto,
    val pendingConfirmedDeviceId: String? = null
)

data class AiChatUiState(
    val conversationId: String? = null,
    val conversationTitle: String? = null,
    val conversationVersion: Int = 0,
    val messages: List<AiChatMessageItem> = emptyList(),
    val hasMoreHistory: Boolean = false,
    val isInitializing: Boolean = false,
    val isLoadingHistory: Boolean = false,
    val isLoadingOlderHistory: Boolean = false,
    val historyError: String? = null,
    val draftText: String = "",
    val pendingImages: List<AiPendingImageAttachment> = emptyList(),
    val runPhase: AiRunPhase = AiRunPhase.IDLE,
    val runStatusLabel: String? = null,
    val activeRunId: String? = null,
    val pendingRetrySubmission: AiPendingSubmission? = null,
    val errorMessage: String? = null,
    val canReconnect: Boolean = false,
    val conversations: List<AiConversationDto> = emptyList(),
    val conversationSearchQuery: String = "",
    val isLoadingConversations: Boolean = false,
    val conversationsError: String? = null,
    val conversationActionError: String? = null,
    val pendingConversationIds: Set<String> = emptySet(),
    val confirmedDeviceId: String? = null,
    val actionStates: Map<String, AiActionExecutionState> = emptyMap(),
    val pendingHandoffTarget: String? = null,
    val handoffOutcomeNote: String? = null
) {
    val pendingImage: AiPendingImageAttachment?
        get() = pendingImages.firstOrNull()

    val isBusy: Boolean
        get() = runPhase != AiRunPhase.IDLE || isInitializing || isLoadingHistory || activeRunId != null

    val canStop: Boolean
        get() = activeRunId != null && (
            runPhase in setOf(AiRunPhase.QUEUED, AiRunPhase.RUNNING, AiRunPhase.STREAMING, AiRunPhase.RECONNECTING) ||
                canReconnect
            )
}

/**
 * Closed whitelist of native Android destinations reachable from validated AI cards.
 * Never accepts arbitrary model-supplied routes or external URLs.
 */
sealed interface AiNativeDestination {
    data class DeviceDetail(val deviceId: String) : AiNativeDestination
    data class ServiceDetail(val serviceId: String) : AiNativeDestination
    data class ServiceBooking(
        val serviceId: String,
        val providerId: String? = null,
        val deviceId: String? = null
    ) : AiNativeDestination
    data class ProviderDetail(val providerId: String) : AiNativeDestination
    data class ProductDetail(val productId: String) : AiNativeDestination
    data class BookingDetail(val bookingId: String) : AiNativeDestination
    data class QuotationReview(val requestId: String) : AiNativeDestination
    data object ActivityOrders : AiNativeDestination
    data object AddressBook : AiNativeDestination
}
