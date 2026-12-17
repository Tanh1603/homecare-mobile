package com.tanh.homecare_mobile.feature.customer.ai

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Active Phase 08/09 usability study session configuration.
 * Completely inert (null) for ordinary production users.
 */
data class StudySessionConfig(
    val sessionId: String,
    val taskCode: String,
    val studyCondition: String = "MANUAL",
    val agentCondition: String? = null,
    val startedAtMs: Long = System.currentTimeMillis()
)

/**
 * Process-scoped holder shared between Manual native screens and [AiChatViewModel]
 * so both study arms emit events with identical session/task metadata.
 */
object StudySessionRegistry {
    private val _activeSession = MutableStateFlow<StudySessionConfig?>(null)
    val activeSession: StateFlow<StudySessionConfig?> = _activeSession.asStateFlow()

    fun start(
        sessionId: String,
        taskCode: String,
        studyCondition: String = "MANUAL",
        agentCondition: String? = null
    ): StudySessionConfig {
        val normalizedCondition = if (studyCondition == "AI_ASSISTED") "AI_ASSISTED" else "MANUAL"
        val normalizedAgent = if (normalizedCondition == "AI_ASSISTED") {
            agentCondition?.trim()?.takeIf { it in setOf("B", "C", "D") }
        } else {
            null
        }
        val config = StudySessionConfig(
            sessionId = sessionId.trim(),
            taskCode = taskCode.trim(),
            studyCondition = normalizedCondition,
            agentCondition = normalizedAgent,
            startedAtMs = System.currentTimeMillis()
        )
        _activeSession.value = config
        return config
    }

    fun clear() {
        _activeSession.value = null
    }
}
