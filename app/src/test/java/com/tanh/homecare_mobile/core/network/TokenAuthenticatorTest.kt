package com.tanh.homecare_mobile.core.network

import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenAuthenticatorTest {

    private fun unauthorizedResponse(url: String, bearer: String, prior: Response? = null): Response {
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $bearer")
            .build()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .priorResponse(prior)
            .build()
    }

    @Test
    fun `falls back to saved refresh token and preserves extracted roles`() {
        var savedAccess: String? = null
        var savedRefresh: String? = null
        var savedRoles: List<String> = emptyList()
        var cleared = false

        val authenticator = TokenAuthenticator(
            getAccessToken = { "expired-jwt" },
            getRefreshToken = { "persisted-refresh-token" },
            refreshWithSupabase = { token ->
                assertEquals("persisted-refresh-token", token)
                "new-access-jwt" to "new-refresh-token"
            },
            saveTokens = { access, refresh, roles ->
                savedAccess = access
                savedRefresh = refresh
                savedRoles = roles
            },
            clearSession = { cleared = true },
            extractRoles = { listOf("CUSTOMER", "TECHNICIAN") }
        )

        val retry = authenticator.authenticate(null, unauthorizedResponse("http://localhost/api/v1/bookings", "expired-jwt"))

        assertNotNull(retry)
        assertEquals("Bearer new-access-jwt", retry?.header("Authorization"))
        assertEquals("new-access-jwt", savedAccess)
        assertEquals("new-refresh-token", savedRefresh)
        assertEquals(listOf("CUSTOMER", "TECHNICIAN"), savedRoles)
        assertEquals(false, cleared)
    }

    @Test
    fun `reuses already refreshed token without calling supabase again`() {
        var refreshCalled = false
        val authenticator = TokenAuthenticator(
            getAccessToken = { "fresh-jwt" },
            getRefreshToken = { "refresh-token" },
            refreshWithSupabase = {
                refreshCalled = true
                "should-not-happen" to "x"
            },
            saveTokens = { _, _, _ -> },
            clearSession = {}
        )

        val retry = authenticator.authenticate(null, unauthorizedResponse("http://localhost/api/v1/devices", "stale-jwt"))

        assertNotNull(retry)
        assertEquals("Bearer fresh-jwt", retry?.header("Authorization"))
        assertEquals(false, refreshCalled)
    }

    @Test
    fun `clears session when refresh fails`() {
        var cleared = false
        val authenticator = TokenAuthenticator(
            getAccessToken = { "expired-jwt" },
            getRefreshToken = { "dead-refresh-token" },
            refreshWithSupabase = { null },
            saveTokens = { _, _, _ -> },
            clearSession = { cleared = true }
        )

        val retry = authenticator.authenticate(null, unauthorizedResponse("http://localhost/api/v1/bookings", "expired-jwt"))

        assertNull(retry)
        assertTrue(cleared)
    }

    @Test
    fun `stops retrying after max auth attempts`() {
        var refreshCalled = false
        val authenticator = TokenAuthenticator(
            getAccessToken = { "still-bad" },
            getRefreshToken = { "refresh-token" },
            refreshWithSupabase = {
                refreshCalled = true
                "new-jwt" to "new-refresh"
            },
            saveTokens = { _, _, _ -> },
            clearSession = {}
        )

        val first = unauthorizedResponse("http://localhost/api/v1/bookings", "bad-1")
        val second = unauthorizedResponse("http://localhost/api/v1/bookings", "still-bad", prior = first)

        assertNull(authenticator.authenticate(null, second))
        assertEquals(false, refreshCalled)
    }
}
