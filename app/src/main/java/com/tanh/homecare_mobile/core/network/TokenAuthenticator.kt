package com.tanh.homecare_mobile.core.network

import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(
    private val tokenSessionManager: TokenSessionManager,
    private val baseUrl: String,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : Authenticator {

    @Serializable
    private data class RefreshRequest(val refreshToken: String)

    @Serializable
    private data class TokenData(
        val accessToken: String,
        val refreshToken: String? = null
    )

    override fun authenticate(route: Route?, response: Response): Request? {
        // Prevent infinite loops if refresh request itself failed with 401
        if (response.request.url.encodedPath.contains("/auth/refresh")) {
            runBlocking { tokenSessionManager.clearSession() }
            return null
        }

        // Avoid multiple concurrent refreshes
        synchronized(this) {
            val currentToken = tokenSessionManager.getAccessToken()
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

            // If token has already been refreshed by another thread, retry with currentToken
            if (currentToken != null && currentToken != requestToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val refreshToken = tokenSessionManager.getRefreshToken() ?: return null

            val refreshClient = OkHttpClient.Builder().build()
            val requestBody = json.encodeToString(
                RefreshRequest.serializer(),
                RefreshRequest(refreshToken)
            ).toRequestBody("application/json".toMediaType())

            val refreshRequest = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/auth/refresh")
                .post(requestBody)
                .build()

            try {
                val refreshResponse = refreshClient.newCall(refreshRequest).execute()
                if (refreshResponse.isSuccessful) {
                    val responseBody = refreshResponse.body?.string() ?: return null
                    val envelope = json.decodeFromString<ApiEnvelope<TokenData>>(responseBody)
                    val newTokens = envelope.data

                    if (newTokens != null) {
                        runBlocking {
                            tokenSessionManager.saveTokens(
                                accessToken = newTokens.accessToken,
                                refreshToken = newTokens.refreshToken ?: refreshToken
                            )
                        }
                        return response.request.newBuilder()
                            .header("Authorization", "Bearer ${newTokens.accessToken}")
                            .build()
                    }
                } else {
                    runBlocking { tokenSessionManager.clearSession() }
                }
            } catch (e: Exception) {
                // Network error during refresh
                return null
            }

            return null
        }
    }
}
