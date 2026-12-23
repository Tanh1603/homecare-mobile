package com.tanh.homecare_mobile.core.network

import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.JwtRoleParser
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator internal constructor(
    private val getAccessToken: () -> String?,
    private val getRefreshToken: () -> String?,
    private val refreshWithSupabase: suspend (savedRefreshToken: String?) -> Pair<String, String>?,
    private val saveTokens: suspend (accessToken: String, refreshToken: String, roles: List<String>) -> Unit,
    private val clearSession: suspend () -> Unit,
    private val extractRoles: (String) -> List<String> = { JwtRoleParser.extractRoles(it) }
) : Authenticator {

    constructor(tokenSessionManager: TokenSessionManager) : this(
        getAccessToken = { tokenSessionManager.getAccessToken() },
        getRefreshToken = { tokenSessionManager.getRefreshToken() },
        refreshWithSupabase = { savedRefreshToken -> defaultRefreshWithSupabase(savedRefreshToken) },
        saveTokens = { access, refresh, roles ->
            tokenSessionManager.saveTokens(
                accessToken = access,
                refreshToken = refresh,
                roles = roles
            )
        },
        clearSession = { tokenSessionManager.clearSession() }
    )

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= MAX_AUTH_RETRIES) {
            return null
        }

        synchronized(this) {
            val currentToken = getAccessToken()
            val requestToken = response.request.header("Authorization")
                ?.removePrefix("Bearer ")
                ?.trim()

            // Another thread already refreshed the token while we were waiting.
            if (!currentToken.isNullOrBlank() && currentToken != requestToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val savedRefreshToken = getRefreshToken()
            return try {
                runBlocking {
                    val refreshed = refreshWithSupabase(savedRefreshToken)
                    if (refreshed != null && refreshed.first.isNotBlank()) {
                        val (newAccessToken, newRefreshToken) = refreshed
                        val roles = extractRoles(newAccessToken)
                        saveTokens(newAccessToken, newRefreshToken, roles)
                        response.request.newBuilder()
                            .header("Authorization", "Bearer $newAccessToken")
                            .build()
                    } else {
                        clearSession()
                        null
                    }
                }
            } catch (_: Exception) {
                runCatching { runBlocking { clearSession() } }
                null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    private companion object {
        const val MAX_AUTH_RETRIES = 2

        suspend fun defaultRefreshWithSupabase(savedRefreshToken: String?): Pair<String, String>? {
            val auth = HomeCareSupabaseClient.auth
            val session = if (auth.currentSessionOrNull() != null) {
                runCatching {
                    auth.refreshCurrentSession()
                    auth.currentSessionOrNull()
                }.getOrNull()
            } else {
                null
            } ?: if (!savedRefreshToken.isNullOrBlank()) {
                runCatching {
                    auth.refreshSession(savedRefreshToken)
                    auth.currentSessionOrNull()
                }.getOrNull()
            } else {
                null
            }
            val newAccess = session?.accessToken
            return if (!newAccess.isNullOrBlank()) {
                newAccess to (session.refreshToken.ifBlank { savedRefreshToken.orEmpty() })
            } else {
                null
            }
        }
    }
}
