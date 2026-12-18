package com.tanh.homecare_mobile.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class JwtRoleParserTest {

    private fun createLegacyJwt(roles: List<String>): String {
        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"alg":"RS256","typ":"JWT"}""".toByteArray())
        val rolesJson = roles.joinToString(prefix = "[\"", separator = "\",\"", postfix = "\"]")
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString(
            """{"sub":"user-123","realm_access":{"roles":$rolesJson},"email":"test@homecare.vn"}""".toByteArray()
        )
        val signature = Base64.getUrlEncoder().withoutPadding().encodeToString("fake-sig".toByteArray())
        return "$header.$payload.$signature"
    }

    private fun createSupabaseJwt(userRoles: List<String>, permissions: List<String> = emptyList()): String {
        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val rolesJson = userRoles.joinToString(prefix = "[\"", separator = "\",\"", postfix = "\"]")
        val permissionsJson = permissions.joinToString(prefix = "[\"", separator = "\",\"", postfix = "\"]")
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString(
            """{"sub":"b2f67a21-1234-5678-90ab-cdef12345678","email":"customer@homecare.com","user_roles":$rolesJson,"permissions":$permissionsJson}""".toByteArray()
        )
        val signature = Base64.getUrlEncoder().withoutPadding().encodeToString("fake-sig".toByteArray())
        return "$header.$payload.$signature"
    }

    @Test
    fun navigationSessionRequiresMatchingRoleAndIsKeyedByAccount() {
        val customer = createLegacyJwt(listOf("CUSTOMER"))
        val technician = createSupabaseJwt(listOf("TECHNICIAN"))
        assertEquals("user-123", JwtRoleParser.sessionSubject("CUSTOMER", customer))
        assertEquals(null, JwtRoleParser.sessionSubject("TECHNICIAN", customer))
        assertEquals(null, JwtRoleParser.sessionSubject("CUSTOMER", technician))
        assertEquals(null, JwtRoleParser.sessionSubject("TECHNICIAN", null))
        assertEquals("b2f67a21-1234-5678-90ab-cdef12345678", JwtRoleParser.sessionSubject("TECHNICIAN", technician))
    }

    @Test
    fun extractsRolesCorrectlyFromSupabaseJwt() {
        val jwt = createSupabaseJwt(listOf("CUSTOMER"), listOf("booking:read", "household:read"))
        val roles = JwtRoleParser.extractRoles(jwt)
        assertTrue(roles.contains("CUSTOMER"))

        val permissions = JwtRoleParser.extractPermissions(jwt)
        assertTrue(permissions.contains("booking:read"))
        assertTrue(permissions.contains("household:read"))
    }

    @Test
    fun extractsRolesCorrectlyFromLegacyJwt() {
        val jwt = createLegacyJwt(listOf("CUSTOMER", "default-roles-homecare"))
        val roles = JwtRoleParser.extractRoles(jwt)
        assertTrue(roles.contains("CUSTOMER"))
        assertTrue(roles.contains("default-roles-homecare"))
    }

    @Test
    fun customerRoleResolvesToCustomerDestination() {
        val jwt = createSupabaseJwt(listOf("CUSTOMER"))
        val destination = JwtRoleParser.resolveDestination(jwt)
        assertEquals(RoleDestination.CUSTOMER_APP, destination)
    }

    @Test
    fun technicianRoleResolvesToTechnicianDestination() {
        val jwt = createSupabaseJwt(listOf("TECHNICIAN"))
        val destination = JwtRoleParser.resolveDestination(jwt)
        assertEquals(RoleDestination.TECHNICIAN_APP, destination)
    }

    @Test
    fun webOnlyRolesResolveToWebOnlyGate() {
        val adminJwt = createSupabaseJwt(listOf("ADMIN"))
        assertEquals(RoleDestination.WEB_ONLY_GATE, JwtRoleParser.resolveDestination(adminJwt))

        val orgJwt = createSupabaseJwt(listOf("ORGANIZATION"))
        assertEquals(RoleDestination.WEB_ONLY_GATE, JwtRoleParser.resolveDestination(orgJwt))

        val providerJwt = createLegacyJwt(listOf("PROVIDER"))
        assertEquals(RoleDestination.WEB_ONLY_GATE, JwtRoleParser.resolveDestination(providerJwt))

        val merchantJwt = createLegacyJwt(listOf("MERCHANT"))
        assertEquals(RoleDestination.WEB_ONLY_GATE, JwtRoleParser.resolveDestination(merchantJwt))
    }

    @Test
    fun flavorRoleGateValidationEnforcesRoleIsolation() {
        // Customer flavor allows only CUSTOMER role
        val customerJwt = createSupabaseJwt(listOf("CUSTOMER"))
        val technicianJwt = createSupabaseJwt(listOf("TECHNICIAN"))
        val orgJwt = createSupabaseJwt(listOf("ORGANIZATION"))

        assertTrue(JwtRoleParser.isAllowedForFlavor("CUSTOMER", customerJwt))
        assertFalse(JwtRoleParser.isAllowedForFlavor("CUSTOMER", technicianJwt))
        assertFalse(JwtRoleParser.isAllowedForFlavor("CUSTOMER", orgJwt))

        // Technician flavor allows only TECHNICIAN role
        assertTrue(JwtRoleParser.isAllowedForFlavor("TECHNICIAN", technicianJwt))
        assertFalse(JwtRoleParser.isAllowedForFlavor("TECHNICIAN", customerJwt))
    }

    @Test
    fun unrecognizedOrManagedOnlyRolesFailClosedFromCustomerApp() {
        val unknownJwt = createSupabaseJwt(listOf("UNASSIGNED"))
        assertEquals(RoleDestination.WEB_ONLY_GATE, JwtRoleParser.resolveDestination(unknownJwt))
        assertFalse(JwtRoleParser.isAllowedForFlavor("CUSTOMER", unknownJwt))
        assertFalse(JwtRoleParser.isAllowedForFlavor("TECHNICIAN", unknownJwt))
    }

    @Test
    fun emptyRolesResolveToUnauthenticated() {
        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"sub":"b2f67a21-1234-5678-90ab-cdef12345678","user_roles":[]}""".toByteArray())
        val emptyRolesJwt = "$header.$payload.sig"
        assertEquals(RoleDestination.UNAUTHENTICATED, JwtRoleParser.resolveDestination(emptyRolesJwt))
    }
}
