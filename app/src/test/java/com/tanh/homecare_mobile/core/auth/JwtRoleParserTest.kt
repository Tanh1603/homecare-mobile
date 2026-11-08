package com.tanh.homecare_mobile.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class JwtRoleParserTest {

    private fun createFakeJwt(roles: List<String>): String {
        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"alg":"RS256","typ":"JWT"}""".toByteArray())
        val rolesJson = roles.joinToString(prefix = "[\"", separator = "\",\"", postfix = "\"]")
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString(
            """{"sub":"user-123","realm_access":{"roles":$rolesJson},"email":"test@homecare.vn"}""".toByteArray()
        )
        val signature = Base64.getUrlEncoder().withoutPadding().encodeToString("fake-sig".toByteArray())
        return "$header.$payload.$signature"
    }

    @Test
    fun extractsRolesCorrectlyFromJwt() {
        val jwt = createFakeJwt(listOf("CUSTOMER", "default-roles-homecare"))
        val roles = JwtRoleParser.extractRoles(jwt)
        assertTrue(roles.contains("CUSTOMER"))
        assertTrue(roles.contains("default-roles-homecare"))
    }

    @Test
    fun customerRoleResolvesToCustomerDestination() {
        val jwt = createFakeJwt(listOf("CUSTOMER"))
        val destination = JwtRoleParser.resolveDestination(jwt)
        assertEquals(RoleDestination.CUSTOMER_APP, destination)
    }

    @Test
    fun technicianRoleResolvesToTechnicianDestination() {
        val jwt = createFakeJwt(listOf("TECHNICIAN"))
        val destination = JwtRoleParser.resolveDestination(jwt)
        assertEquals(RoleDestination.TECHNICIAN_APP, destination)
    }

    @Test
    fun webOnlyRolesResolveToWebOnlyGate() {
        val adminJwt = createFakeJwt(listOf("ADMIN"))
        assertEquals(RoleDestination.WEB_ONLY_GATE, JwtRoleParser.resolveDestination(adminJwt))

        val providerJwt = createFakeJwt(listOf("PROVIDER"))
        assertEquals(RoleDestination.WEB_ONLY_GATE, JwtRoleParser.resolveDestination(providerJwt))

        val merchantJwt = createFakeJwt(listOf("MERCHANT"))
        assertEquals(RoleDestination.WEB_ONLY_GATE, JwtRoleParser.resolveDestination(merchantJwt))
    }

    @Test
    fun flavorRoleGateValidationEnforcesRoleIsolation() {
        // Customer flavor allows only CUSTOMER role
        val customerJwt = createFakeJwt(listOf("CUSTOMER"))
        val technicianJwt = createFakeJwt(listOf("TECHNICIAN"))
        val providerJwt = createFakeJwt(listOf("PROVIDER"))

        assertTrue(JwtRoleParser.isAllowedForFlavor("CUSTOMER", customerJwt))
        org.junit.Assert.assertFalse(JwtRoleParser.isAllowedForFlavor("CUSTOMER", technicianJwt))
        org.junit.Assert.assertFalse(JwtRoleParser.isAllowedForFlavor("CUSTOMER", providerJwt))

        // Technician flavor allows only TECHNICIAN role
        assertTrue(JwtRoleParser.isAllowedForFlavor("TECHNICIAN", technicianJwt))
        org.junit.Assert.assertFalse(JwtRoleParser.isAllowedForFlavor("TECHNICIAN", customerJwt))
    }
}
