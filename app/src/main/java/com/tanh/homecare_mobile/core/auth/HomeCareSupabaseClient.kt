package com.tanh.homecare_mobile.core.auth

import com.tanh.homecare_mobile.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.okhttp.OkHttp

object HomeCareSupabaseClient {

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        ) {
            install(Auth) {
                scheme = "homecare"
                host = "auth-callback"
            }
            httpEngine = OkHttp.create()
        }
    }

    val auth: Auth
        get() = client.auth
}
