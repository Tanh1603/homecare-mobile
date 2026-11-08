package com.tanh.homecare_mobile.core.auth

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Base64

enum class RoleDestination {
    CUSTOMER_APP,
    TECHNICIAN_APP,
    WEB_ONLY_GATE,
    UNAUTHENTICATED
}

@Serializable
private data class JwtPayload(
    val sub: String? = null,
    val email: String? = null,
    val realm_access: RealmAccess? = null
)

@Serializable
private data class RealmAccess(
    val roles: List<String> = emptyList()
)

object JwtRoleParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun extractRoles(token: String?): List<String> {
        if (token.isNullOrBlank()) return emptyList()
        val parts = token.split(".")
        if (parts.size < 2) return emptyList()

        return try {
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payloadString = String(payloadBytes, Charsets.UTF_8)
            val parsed = json.decodeFromString<JwtPayload>(payloadString)
            parsed.realm_access?.roles ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun resolveDestination(token: String?): RoleDestination {
        val roles = extractRoles(token)
        if (roles.isEmpty()) return RoleDestination.UNAUTHENTICATED

        // Check mobile-supported roles first
        if (roles.contains("TECHNICIAN")) return RoleDestination.TECHNICIAN_APP
        if (roles.contains("CUSTOMER")) return RoleDestination.CUSTOMER_APP

        // If only web roles (ADMIN, PROVIDER, MERCHANT)
        val webRoles = setOf("ADMIN", "PROVIDER", "MERCHANT")
        if (roles.any { it in webRoles }) {
            return RoleDestination.WEB_ONLY_GATE
        }

        return RoleDestination.CUSTOMER_APP
    }

    fun isAllowedForFlavor(flavor: String, token: String?): Boolean {
        val roles = extractRoles(token)
        return when (flavor.uppercase()) {
            "CUSTOMER" -> roles.contains("CUSTOMER")
            "TECHNICIAN" -> roles.contains("TECHNICIAN")
            else -> false
        }
    }
}
