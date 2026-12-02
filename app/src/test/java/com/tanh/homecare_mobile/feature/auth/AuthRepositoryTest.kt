package com.tanh.homecare_mobile.feature.auth

import com.tanh.homecare_mobile.core.auth.RoleDestination
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class AuthRepositoryTest {

    private fun createJwt(roles: List<String>): String {
        val header = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val rolesJson = if (roles.isEmpty()) {
            "[]"
        } else {
            roles.joinToString(prefix = "[\"", separator = "\",\"", postfix = "\"]")
        }
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":"user-1","user_roles":$rolesJson}""".toByteArray())
        return "$header.$payload.sig"
    }

    @Test
    fun loginRejectsEmptyRolesClearsSessionWithoutPersistingTokens() = runTest {
        var signedOut = false
        var cleared = false
        var saved = false
        val repo = AuthRepository(
            hasCurrentSession = { false },
            signInWithEmail = { _, _ -> createJwt(emptyList()) to "refresh-1" },
            signOutAuth = { signedOut = true },
            saveTokensFn = { _, _, _ -> saved = true },
            clearSessionFn = { cleared = true }
        )

        val result = repo.login("staff@homecare.vn", "secret")

        assertTrue(result is AuthResult.Error)
        assertTrue(signedOut)
        assertTrue(cleared)
        assertFalse(saved)
    }

    @Test
    fun loginPersistsTokensAndRoutesTechnician() = runTest {
        var savedRoles: List<String> = emptyList()
        var cleared = false
        val repo = AuthRepository(
            hasCurrentSession = { false },
            signInWithEmail = { _, _ -> createJwt(listOf("TECHNICIAN")) to "refresh-tech" },
            signOutAuth = {},
            saveTokensFn = { _, _, roles -> savedRoles = roles },
            clearSessionFn = { cleared = true }
        )

        val result = repo.login("tech@homecare.vn", "secret")

        assertEquals(AuthResult.Success(RoleDestination.TECHNICIAN_APP), result)
        assertEquals(listOf("TECHNICIAN"), savedRoles)
        assertFalse(cleared)
    }

    @Test
    fun loginPersistsTokensAndRoutesOrganizationToWebGate() = runTest {
        var savedToken: String? = null
        val token = createJwt(listOf("ORGANIZATION"))
        val repo = AuthRepository(
            hasCurrentSession = { false },
            signInWithEmail = { _, _ -> token to "refresh-org" },
            signOutAuth = {},
            saveTokensFn = { access, _, _ -> savedToken = access },
            clearSessionFn = {}
        )

        val result = repo.login("org@homecare.vn", "secret")

        assertEquals(AuthResult.Success(RoleDestination.WEB_ONLY_GATE), result)
        assertEquals(token, savedToken)
    }
}
