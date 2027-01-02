package com.tanh.homecare_mobile.feature.customer.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

sealed interface AiResult<out T> {
    data class Success<T>(val data: T) : AiResult<T>
    data class Failure(
        val httpCode: Int? = null,
        val isNetworkError: Boolean = false,
        val isConflict: Boolean = false,
        val messageVi: String
    ) : AiResult<Nothing>
}

interface AiRepository {
    suspend fun createConversation(): AiResult<AiConversationDto>
    suspend fun listConversations(limit: Int = 20, query: String? = null): AiResult<List<AiConversationDto>> =
        listConversations(limit)
    suspend fun listConversations(limit: Int = 20): AiResult<List<AiConversationDto>>
    suspend fun updateConversation(
        conversationId: String,
        title: String? = null,
        pinned: Boolean? = null
    ): AiResult<AiConversationDto> = AiResult.Failure(messageVi = "Chưa hỗ trợ cập nhật cuộc trò chuyện.")
    suspend fun deleteConversation(conversationId: String): AiResult<Unit> =
        AiResult.Failure(messageVi = "Chưa hỗ trợ xóa cuộc trò chuyện.")
    suspend fun getConversation(conversationId: String): AiResult<AiConversationDto>
    suspend fun listMessages(
        conversationId: String,
        limit: Int = 50,
        beforeVersion: Int? = null
    ): AiResult<AiConversationMessagesDto>

    suspend fun createRun(conversationId: String, input: AiTurnInputDto): AiResult<AiTurnViewDto>
    suspend fun getRun(conversationId: String, runId: String): AiResult<AiTurnViewDto>
    suspend fun cancelRun(conversationId: String, runId: String): AiResult<AiTurnViewDto>
    fun streamRun(conversationId: String, runId: String, lastEventId: String? = null): Flow<AiStreamEvent>
    suspend fun recordStudyTelemetry(events: List<AiStudyTelemetryEventDto>): AiResult<Int> =
        AiResult.Success(0)
}

class DefaultAiRepository(
    private val api: AiApiService,
    private val streamClient: AiRunStreamClient = AiRunStreamClient()
) : AiRepository {

    override suspend fun createConversation(): AiResult<AiConversationDto> = safeCall {
        val env = api.createConversation()
        env.data ?: error(env.message?.takeIf { it.isNotBlank() } ?: "Không thể tạo cuộc trò chuyện mới.")
    }

    override suspend fun listConversations(limit: Int, query: String?): AiResult<List<AiConversationDto>> = safeCall {
        api.listConversations(limit = limit, query = query?.trim()?.takeIf { it.isNotEmpty() }).data.orEmpty()
    }

    override suspend fun listConversations(limit: Int): AiResult<List<AiConversationDto>> =
        listConversations(limit, null)

    override suspend fun updateConversation(
        conversationId: String,
        title: String?,
        pinned: Boolean?
    ): AiResult<AiConversationDto> = safeCall {
        // Send ONLY explicitly provided fields so HomeCareApiClient.json's encodeDefaults=true
        // never serializes `"title": null` and wipes the conversation title when toggling pin.
        val patchBody = buildJsonObject {
            if (title != null) put("title", title)
            if (pinned != null) put("pinned", pinned)
        }
        val env = api.updateConversation(conversationId, patchBody)
        env.data ?: error("Không thể cập nhật cuộc trò chuyện.")
    }

    override suspend fun deleteConversation(conversationId: String): AiResult<Unit> = safeCall {
        api.deleteConversation(conversationId)
        Unit
    }

    override suspend fun getConversation(conversationId: String): AiResult<AiConversationDto> = safeCall {
        val env = api.getConversation(conversationId)
        env.data ?: error("Không tìm thấy cuộc trò chuyện.")
    }

    override suspend fun listMessages(
        conversationId: String,
        limit: Int,
        beforeVersion: Int?
    ): AiResult<AiConversationMessagesDto> = safeCall {
        val env = api.listMessages(conversationId, limit, beforeVersion)
        env.data ?: error("Không thể tải lịch sử trò chuyện.")
    }

    override suspend fun createRun(
        conversationId: String,
        input: AiTurnInputDto
    ): AiResult<AiTurnViewDto> = safeCall {
        val env = api.createRun(conversationId, input)
        env.data ?: error("Không thể gửi yêu cầu tới trợ lý AI.")
    }

    override suspend fun getRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> = safeCall {
        val env = api.getRun(conversationId, runId)
        env.data ?: error("Không tìm thấy trạng thái phản hồi.")
    }

    override suspend fun cancelRun(conversationId: String, runId: String): AiResult<AiTurnViewDto> = safeCall {
        val env = api.cancelRun(conversationId, runId)
        env.data ?: error("Không thể gửi yêu cầu dừng phản hồi.")
    }

    override fun streamRun(
        conversationId: String,
        runId: String,
        lastEventId: String?
    ): Flow<AiStreamEvent> = streamClient.streamRun(conversationId, runId, lastEventId)

    override suspend fun recordStudyTelemetry(events: List<AiStudyTelemetryEventDto>): AiResult<Int> {
        if (events.isEmpty()) return AiResult.Success(0)
        return safeCall {
            api.recordStudyTelemetry(AiStudyTelemetryBatchDto(events)).data?.accepted ?: events.size
        }
    }

    private suspend fun <T> safeCall(block: suspend () -> T): AiResult<T> {
        return try {
            AiResult.Success(block())
        } catch (ce: CancellationException) {
            throw ce
        } catch (he: HttpException) {
            mapHttpFailure(he.code())
        } catch (se: AiHttpStatusException) {
            mapHttpFailure(se.httpCode)
        } catch (_: SocketTimeoutException) {
            AiResult.Failure(
                isNetworkError = true,
                messageVi = "Kết nối quá thời gian chờ. Bạn có thể thử gửi lại."
            )
        } catch (_: IOException) {
            AiResult.Failure(
                isNetworkError = true,
                messageVi = "Không có kết nối mạng. Vui lòng kiểm tra kết nối và thử lại."
            )
        } catch (e: Exception) {
            AiResult.Failure(
                messageVi = e.message?.takeIf { it.isNotBlank() }
                    ?: "Đã xảy ra lỗi khi kết nối trợ lý AI."
            )
        }
    }

    companion object {
        fun mapHttpFailure(code: Int): AiResult.Failure = when (code) {
            400, 422 -> AiResult.Failure(
                httpCode = code,
                messageVi = "Nội dung hoặc lựa chọn không hợp lệ. Vui lòng kiểm tra lại."
            )
            401 -> AiResult.Failure(
                httpCode = code,
                messageVi = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
            )
            403 -> AiResult.Failure(
                httpCode = code,
                messageVi = "Bạn không có quyền truy cập trợ lý AI trong chế độ này."
            )
            404 -> AiResult.Failure(
                httpCode = code,
                messageVi = "Cuộc trò chuyện hoặc dữ liệu không còn tồn tại."
            )
            409 -> AiResult.Failure(
                httpCode = code,
                isConflict = true,
                messageVi = "Cuộc trò chuyện đang bận hoặc đã thay đổi. Đang đồng bộ lại…"
            )
            429 -> AiResult.Failure(
                httpCode = code,
                messageVi = "Bạn gửi yêu cầu quá nhanh. Vui lòng chờ một chút rồi thử lại."
            )
            503 -> AiResult.Failure(
                httpCode = code,
                messageVi = "Trợ lý AI tạm thời quá tải hoặc đang bảo trì. Bạn vẫn có thể đặt dịch vụ thủ công."
            )
            else -> AiResult.Failure(
                httpCode = code,
                messageVi = "Không thể kết nối trợ lý AI (mã lỗi $code)."
            )
        }
    }
}
