package com.tanh.homecare_mobile.feature.customer.ai

import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * Numeric Redis Stream ID (e.g. "1734220000000-0") comparator.
 * Compares timestamp and sequence numerically, never lexicographically.
 */
data class RedisStreamId(val timestampMs: Long, val sequence: Long) : Comparable<RedisStreamId> {
    override fun compareTo(other: RedisStreamId): Int {
        val tsCmp = timestampMs.compareTo(other.timestampMs)
        return if (tsCmp != 0) tsCmp else sequence.compareTo(other.sequence)
    }

    companion object {
        fun parseOrNull(raw: String?): RedisStreamId? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.trim().split('-')
            if (parts.size != 2) return null
            val ts = parts[0].toLongOrNull() ?: return null
            val seq = parts[1].toLongOrNull() ?: return null
            if (ts < 0L || seq < 0L) return null
            return RedisStreamId(ts, seq)
        }
    }
}

@Serializable
data class AiSsePayloadDto(
    val status: String? = null,
    val step: String? = null,
    val label: String? = null,
    val text: String? = null,
    @SerialName("run_id") val runId: String? = null,
    val version: Int? = null,
    val reply: String? = null,
    @SerialName("reply_kind") val replyKind: String? = null,
    @SerialName("requested_fields") val requestedFields: List<String> = emptyList(),
    @SerialName("ui_blocks") val uiBlocks: List<AiUiBlockDto> = emptyList()
)

sealed interface AiStreamEvent {
    val eventId: String?

    data class Status(
        override val eventId: String?,
        val status: String,
        val step: String? = null,
        val label: String? = null
    ) : AiStreamEvent
    data class Delta(override val eventId: String?, val text: String) : AiStreamEvent
    data class Done(
        override val eventId: String?,
        val version: Int?,
        val reply: String?,
        val replyKind: String?,
        val requestedFields: List<String>,
        val uiBlocks: List<AiUiBlockDto>
    ) : AiStreamEvent

    data class Error(override val eventId: String?, val status: String) : AiStreamEvent
    data class Cancelled(override val eventId: String?, val status: String) : AiStreamEvent
}

/**
 * WHATWG-compliant incremental SSE frame parser for HomeCare AI run streams.
 * Handles UTF-8 chunks, multi-line data fields, heartbeat comments (": keepalive"),
 * numeric Redis Stream ID ordering/dedup, and terminal snapshots without an event ID.
 */
class AiSseFrameParser(
    private val json: Json = HomeCareApiClient.json
) {
    private var currentEvent: String = "message"
    private var currentId: String? = null
    private val dataLines = mutableListOf<String>()
    private var lastAppliedId: RedisStreamId? = null

    fun seedCursor(cursor: String?) {
        lastAppliedId = RedisStreamId.parseOrNull(cursor)
    }

    fun feedLine(rawLine: String): AiStreamEvent? {
        val line = rawLine.removeSuffix("\r")
        if (line.isEmpty()) {
            return dispatch()
        }
        if (line.startsWith(":")) {
            return null // Heartbeat / comment frame
        }
        val colonIndex = line.indexOf(':')
        val field = if (colonIndex >= 0) line.substring(0, colonIndex) else line
        val rawValue = if (colonIndex >= 0) line.substring(colonIndex + 1) else ""
        val value = if (rawValue.startsWith(" ")) rawValue.substring(1) else rawValue
        when (field) {
            "event" -> currentEvent = value
            "id" -> if (!value.contains('\u0000')) currentId = value
            "data" -> dataLines.add(value)
        }
        return null
    }

    fun finish(): AiStreamEvent? = if (dataLines.isNotEmpty()) dispatch() else null

    private fun dispatch(): AiStreamEvent? {
        val eventName = currentEvent
        val eventId = currentId?.takeIf { it.isNotBlank() }
        val data = dataLines.joinToString("\n")
        currentEvent = "message"
        currentId = null
        dataLines.clear()

        if (data.isBlank()) return null

        if (eventId != null) {
            val parsedId = RedisStreamId.parseOrNull(eventId)
            val prev = lastAppliedId
            if (parsedId != null) {
                if (prev != null && parsedId <= prev) {
                    return null // Deduplicate already-applied event
                }
                lastAppliedId = parsedId
            }
        }

        val payload = runCatching {
            json.decodeFromString(AiSsePayloadDto.serializer(), data)
        }.getOrNull() ?: return null

        return when (eventName) {
            "status" -> AiStreamEvent.Status(
                eventId = eventId,
                status = payload.status.orEmpty(),
                step = payload.step,
                label = payload.label
            )
            "delta" -> AiStreamEvent.Delta(eventId, payload.text.orEmpty())
            "done" -> AiStreamEvent.Done(
                eventId = eventId,
                version = payload.version,
                reply = payload.reply,
                replyKind = payload.replyKind,
                requestedFields = payload.requestedFields,
                uiBlocks = payload.uiBlocks
            )
            "error" -> AiStreamEvent.Error(eventId, payload.status ?: "FAILED")
            "cancelled" -> AiStreamEvent.Cancelled(eventId, payload.status ?: "CANCELLED")
            else -> null
        }
    }
}

class AiRunStreamClient(
    private val clientProvider: () -> OkHttpClient = { HomeCareApiClient.getAiSseClient() },
    private val baseUrlProvider: () -> String = { HomeCareApiClient.getBaseUrl() },
    private val json: Json = HomeCareApiClient.json
) {
    fun streamRun(
        conversationId: String,
        runId: String,
        lastEventId: String? = null
    ): Flow<AiStreamEvent> = flow {
        val base = baseUrlProvider().trimEnd('/')
        val url = "$base/ai/conversations/$conversationId/runs/$runId/stream"
        val requestBuilder = Request.Builder()
            .url(url)
            .header("Accept", "text/event-stream")
            .header("Cache-Control", "no-cache")
            .get()
        if (!lastEventId.isNullOrBlank()) {
            requestBuilder.header("Last-Event-ID", lastEventId)
        }

        val call = clientProvider().newCall(requestBuilder.build())
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
            call.cancel()
        }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    throw AiHttpStatusException(response.code, response.message)
                }
                val body = response.body ?: throw IllegalStateException("Empty SSE body")
                val parser = AiSseFrameParser(json).apply { seedCursor(lastEventId) }
                BufferedReader(InputStreamReader(body.byteStream(), StandardCharsets.UTF_8)).use { reader ->
                    while (currentCoroutineContext().isActive) {
                        val line = reader.readLine() ?: break
                        val event = parser.feedLine(line)
                        if (event != null) {
                            emit(event)
                            if (event is AiStreamEvent.Done ||
                                event is AiStreamEvent.Error ||
                                event is AiStreamEvent.Cancelled
                            ) {
                                return@use
                            }
                        }
                    }
                    parser.finish()?.let { emit(it) }
                }
            }
        } catch (ioe: IOException) {
            if (!currentCoroutineContext().isActive) {
                throw CancellationException("SSE stream cancelled", ioe)
            }
            throw ioe
        } finally {
            cancelHandle?.dispose()
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)
}

class AiHttpStatusException(val httpCode: Int, message: String) : RuntimeException(message)
