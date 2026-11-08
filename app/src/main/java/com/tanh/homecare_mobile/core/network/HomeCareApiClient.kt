package com.tanh.homecare_mobile.core.network

import android.content.Context
import com.tanh.homecare_mobile.BuildConfig
import com.tanh.homecare_mobile.core.auth.TokenSessionManager
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object HomeCareApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private var retrofit: Retrofit? = null

    fun initialize(context: Context, baseUrl: String = BuildConfig.API_BASE_URL) {
        if (retrofit != null) return

        val tokenSessionManager = TokenSessionManager.getInstance(context)

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(CorrelationAndIdempotencyInterceptor(tokenSessionManager))
            .addInterceptor(loggingInterceptor)
            .authenticator(TokenAuthenticator(tokenSessionManager, baseUrl, json))
            .build()

        val contentType = "application/json".toMediaType()

        retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    fun getRetrofit(): Retrofit {
        return retrofit ?: throw IllegalStateException(
            "HomeCareApiClient must be initialized with Context before use"
        )
    }

    inline fun <reified T> createService(): T {
        return getRetrofit().create(T::class.java)
    }
}
