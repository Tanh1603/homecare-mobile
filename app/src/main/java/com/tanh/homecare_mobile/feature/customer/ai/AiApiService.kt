package com.tanh.homecare_mobile.feature.customer.ai

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AiApiService {

    @POST("ai/conversations")
    suspend fun createConversation(): ApiEnvelope<AiConversationDto>

    @GET("ai/conversations")
    suspend fun listConversations(
        @Query("limit") limit: Int = 20,
        @Query("q") query: String? = null
    ): ApiEnvelope<List<AiConversationDto>>

    @PATCH("ai/conversations/{conversationId}")
    suspend fun updateConversation(
        @Path("conversationId") conversationId: String,
        @Body body: JsonObject
    ): ApiEnvelope<AiConversationDto>

    @DELETE("ai/conversations/{conversationId}")
    suspend fun deleteConversation(
        @Path("conversationId") conversationId: String
    ): ApiEnvelope<AiDeleteConversationResponseDto>

    @GET("ai/conversations/{conversationId}")
    suspend fun getConversation(
        @Path("conversationId") conversationId: String
    ): ApiEnvelope<AiConversationDto>

    @GET("ai/conversations/{conversationId}/messages")
    suspend fun listMessages(
        @Path("conversationId") conversationId: String,
        @Query("limit") limit: Int = 50,
        @Query("before_version") beforeVersion: Int? = null
    ): ApiEnvelope<AiConversationMessagesDto>

    @POST("ai/conversations/{conversationId}/runs")
    suspend fun createRun(
        @Path("conversationId") conversationId: String,
        @Body input: AiTurnInputDto
    ): ApiEnvelope<AiTurnViewDto>

    @GET("ai/conversations/{conversationId}/runs/{runId}")
    suspend fun getRun(
        @Path("conversationId") conversationId: String,
        @Path("runId") runId: String
    ): ApiEnvelope<AiTurnViewDto>

    @POST("ai/conversations/{conversationId}/runs/{runId}/cancel")
    suspend fun cancelRun(
        @Path("conversationId") conversationId: String,
        @Path("runId") runId: String
    ): ApiEnvelope<AiTurnViewDto>

    @POST("ai/telemetry/events")
    suspend fun recordStudyTelemetry(
        @Body batch: AiStudyTelemetryBatchDto
    ): ApiEnvelope<AiStudyTelemetryAckDto>
}
