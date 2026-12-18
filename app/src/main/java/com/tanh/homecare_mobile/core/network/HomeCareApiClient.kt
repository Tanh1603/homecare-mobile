package com.tanh.homecare_mobile.core.network

import android.content.Context
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object HomeCareApiClient {

    internal val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private var retrofit: Retrofit? = null
    private var aiRetrofit: Retrofit? = null
    private var aiSseClient: OkHttpClient? = null
    private var initializedBaseUrl: String = BuildConfig.API_BASE_URL

    fun initialize(context: Context, baseUrl: String = BuildConfig.API_BASE_URL) {
        if (retrofit != null) return
        initializedBaseUrl = baseUrl

        val tokenSessionManager = TokenSessionManager.getInstance(context)

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            redactHeader("Authorization")
            redactHeader("X-Internal-Secret")
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(HostFallbackInterceptor())
            .addInterceptor(CorrelationAndIdempotencyInterceptor(tokenSessionManager))
            .addInterceptor(loggingInterceptor)
            .authenticator(TokenAuthenticator(tokenSessionManager))
            .build()

        val aiHttpClient = okHttpClient.newBuilder()
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()

        aiSseClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(HostFallbackInterceptor())
            .addInterceptor(CorrelationAndIdempotencyInterceptor(tokenSessionManager))
            .authenticator(TokenAuthenticator(tokenSessionManager))
            .build()

        val contentType = "application/json".toMediaType()

        retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()

        aiRetrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(aiHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    fun getRetrofit(): Retrofit {
        return retrofit ?: throw IllegalStateException(
            "HomeCareApiClient must be initialized with Context before use"
        )
    }

    fun getBaseUrl(): String = initializedBaseUrl

    inline fun <reified T> createService(): T {
        return getRetrofit().create(T::class.java)
    }

    fun getAiRetrofit(): Retrofit = aiRetrofit ?: getRetrofit()

    inline fun <reified T> createAiService(): T {
        return getAiRetrofit().create(T::class.java)
    }

    fun getAiSseClient(): OkHttpClient {
        return aiSseClient ?: throw IllegalStateException(
            "HomeCareApiClient must be initialized with Context before use"
        )
    }

    /**
     * Clean HTTP client for presigned external storage PUT uploads.
     * Deliberately omits auth interceptors and body/URL logging to prevent signed URL or credential leaks.
     */
    fun createDirectUploadClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(HostFallbackInterceptor())
            .build()
    }
}

private class HostFallbackInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val originalUrl = request.url
        try {
            return chain.proceed(request)
        } catch (e: Exception) {
            val isConnectionProblem = e is SocketTimeoutException ||
                    e is ConnectException ||
                    e is UnknownHostException
            if (isConnectionProblem) {
                val currentHost = originalUrl.host
                val fallbackHost = when (currentHost) {
                    "10.0.2.2" -> "127.0.0.1"
                    "127.0.0.1", "localhost" -> "10.0.2.2"
                    else -> null
                }
                if (fallbackHost != null) {
                    val fallbackUrl = originalUrl.newBuilder()
                        .host(fallbackHost)
                        .build()
                    val fallbackRequest = request.newBuilder()
                        .url(fallbackUrl)
                        .build()
                    return chain.proceed(fallbackRequest)
                }
            }
            throw e
        }
    }
}
