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
    val user_roles: List<String>? = null,
    val roles: List<String>? = null,
    val permissions: List<String>? = null,
    val app_metadata: AppMetadata? = null,
    val realm_access: RealmAccess? = null
)

@Serializable
private data class AppMetadata(
    val user_roles: List<String>? = null,
    val roles: List<String>? = null,
    val permissions: List<String>? = null
)

@Serializable
private data class RealmAccess(
    val roles: List<String> = emptyList()
)

object JwtRoleParser {

    private val json = Json { ignoreUnknownKeys = true }

    internal fun sessionSubject(flavor: String, token: String?): String? {
        if (!isAllowedForFlavor(flavor, token)) return null
        return runCatching {
            val payload = Base64.getUrlDecoder().decode(requireNotNull(token).split(".")[1])
            json.decodeFromString<JwtPayload>(payload.toString(Charsets.UTF_8)).sub
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun extractRoles(token: String?): List<String> {
        if (token.isNullOrBlank()) return emptyList()
        val parts = token.split(".")
        if (parts.size < 2) return emptyList()

        return try {
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payloadString = String(payloadBytes, Charsets.UTF_8)
            val parsed = json.decodeFromString<JwtPayload>(payloadString)

            val roles = LinkedHashSet<String>()
            parsed.user_roles?.let { roles.addAll(it) }
            parsed.roles?.let { roles.addAll(it) }
            parsed.app_metadata?.user_roles?.let { roles.addAll(it) }
            parsed.app_metadata?.roles?.let { roles.addAll(it) }
            parsed.realm_access?.roles?.let { roles.addAll(it) }
            roles.toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun extractPermissions(token: String?): List<String> {
        if (token.isNullOrBlank()) return emptyList()
        val parts = token.split(".")
        if (parts.size < 2) return emptyList()

        return try {
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payloadString = String(payloadBytes, Charsets.UTF_8)
            val parsed = json.decodeFromString<JwtPayload>(payloadString)

            val permissions = LinkedHashSet<String>()
            parsed.permissions?.let { permissions.addAll(it) }
            parsed.app_metadata?.permissions?.let { permissions.addAll(it) }
            permissions.toList()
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

        // If only web roles (ADMIN, ORGANIZATION, PROVIDER, MERCHANT)
        val webRoles = setOf("ADMIN", "ORGANIZATION", "PROVIDER", "MERCHANT")
        if (roles.any { it in webRoles }) {
            return RoleDestination.WEB_ONLY_GATE
        }

        // Fail closed rather than exposing Customer app routes to unknown/unrecognized roles
        return RoleDestination.WEB_ONLY_GATE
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
