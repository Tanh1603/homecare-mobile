package com.tanh.homecare_mobile.core.media

import java.net.URI

internal fun resolveMediaUrl(rawUrl: String, apiBaseUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank() || trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    if (!trimmed.startsWith("/")) return trimmed
    val origin = runCatching {
        val uri = URI(apiBaseUrl)
        val authority = uri.rawAuthority ?: return@runCatching ""
        val scheme = uri.scheme ?: "https"
        "$scheme://$authority"
    }.getOrDefault("")
    return if (origin.isNotBlank()) "$origin$trimmed" else trimmed
}
