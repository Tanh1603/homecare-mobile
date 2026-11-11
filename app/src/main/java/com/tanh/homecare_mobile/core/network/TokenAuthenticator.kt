package com.tanh.homecare_mobile.core.network

import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(
    private val tokenSessionManager: TokenSessionManager
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        synchronized(this) {
            val currentToken = tokenSessionManager.getAccessToken()
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

            // If token has already been refreshed by another thread, retry with currentToken
            if (currentToken != null && currentToken != requestToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            return try {
                runBlocking {
                    HomeCareSupabaseClient.auth.refreshCurrentSession()
                    val newSession = HomeCareSupabaseClient.auth.currentSessionOrNull()
                    val newAccessToken = newSession?.accessToken

                    if (!newAccessToken.isNullOrBlank()) {
                        tokenSessionManager.saveTokens(
                            accessToken = newAccessToken,
                            refreshToken = newSession.refreshToken
                        )
                        response.request.newBuilder()
                            .header("Authorization", "Bearer $newAccessToken")
                            .build()
                    } else {
                        null
                    }
                }
            } catch (e: Exception) {
                null
            }
        }
    }
}
