package com.tanh.homecare_mobile.core.auth

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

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

    @OptIn(ExperimentalEncodingApi::class)
    private val jwtUrlDecoder = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

    @OptIn(ExperimentalEncodingApi::class)
    private fun decodePayload(token: String?): JwtPayload? {
        if (token.isNullOrBlank()) return null
        val parts = token.split(".")
        if (parts.size < 2) return null
        return runCatching {
            val payloadBytes = jwtUrlDecoder.decode(parts[1])
            json.decodeFromString<JwtPayload>(payloadBytes.decodeToString())
        }.getOrNull()
    }

    internal fun sessionSubject(flavor: String, token: String?): String? {
        if (!isAllowedForFlavor(flavor, token)) return null
        return decodePayload(token)?.sub?.takeIf { it.isNotBlank() }
    }

    fun extractRoles(token: String?): List<String> {
        val parsed = decodePayload(token) ?: return emptyList()
        val roles = LinkedHashSet<String>()
        parsed.user_roles?.let { roles.addAll(it) }
        parsed.roles?.let { roles.addAll(it) }
        parsed.app_metadata?.user_roles?.let { roles.addAll(it) }
        parsed.app_metadata?.roles?.let { roles.addAll(it) }
        parsed.realm_access?.roles?.let { roles.addAll(it) }
        return roles.toList()
    }

    fun extractPermissions(token: String?): List<String> {
        val parsed = decodePayload(token) ?: return emptyList()
        val permissions = LinkedHashSet<String>()
        parsed.permissions?.let { permissions.addAll(it) }
        parsed.app_metadata?.permissions?.let { permissions.addAll(it) }
        return permissions.toList()
    }

    fun resolveDestination(token: String?): RoleDestination {
        val roles = extractRoles(token)
        if (roles.isEmpty()) return RoleDestination.UNAUTHENTICATED

        // Check mobile-supported roles first
        if (roles.contains("TECHNICIAN")) return RoleDestination.TECHNICIAN_APP
        if (roles.contains("CUSTOMER")) return RoleDestination.CUSTOMER_APP

        // Web-only and unrecognized non-empty roles route to the web gate (fail closed).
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
