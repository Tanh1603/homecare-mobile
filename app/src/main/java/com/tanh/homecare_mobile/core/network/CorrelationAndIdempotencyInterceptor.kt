package com.tanh.homecare_mobile.core.network

import com.tanh.homecare_mobile.core.auth.HomeCareSupabaseClient
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import okhttp3.Interceptor
import okhttp3.Response
import java.util.UUID

class CorrelationAndIdempotencyInterceptor(
    private val tokenSessionManager: TokenSessionManager? = null
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()

        // 1. Attach X-Correlation-Id
        if (originalRequest.header("X-Correlation-Id").isNullOrBlank()) {
            requestBuilder.header("X-Correlation-Id", UUID.randomUUID().toString())
        }

        // 2. Attach Authorization Bearer token from Supabase Session or fallback TokenSessionManager
        if (originalRequest.header("Authorization").isNullOrBlank()) {
            val token = runCatching { HomeCareSupabaseClient.auth.currentAccessTokenOrNull() }.getOrNull()
                ?: tokenSessionManager?.getAccessToken()
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
        }

        // 3. Attach ETag / If-Match for PUT / PATCH if not provided
        val method = originalRequest.method.uppercase()
        val path = originalRequest.url.encodedPath
        if ((method == "PUT" || method == "PATCH") && originalRequest.header("If-Match").isNullOrBlank()) {
            val cachedEtag = EtagStore.get(path)
            if (!cachedEtag.isNullOrBlank()) {
                requestBuilder.header("If-Match", cachedEtag)
            }
        }

        val request = requestBuilder.build()
        val response = chain.proceed(request)

        // 4. Capture ETag from response
        val etag = response.header("ETag")
        if (!etag.isNullOrBlank()) {
            EtagStore.save(path, etag)
        }

        return response
    }
}
