package com.tanh.homecare_mobile.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ErrorCodeMapperTest {

    @Test
    fun mapsEmbeddedSupabaseInvalidCredentialsWithoutLeakingHeaders() {
        val rawSupabaseError =
            "invalid_credentials (Invalid login credentials: invalid_credentials)\n" +
                "URL: https://example.supabase.co/auth/v1/token?grant_type=password\n" +
                "Headers: [Authorization=[Bearer secret.jwt.token], apikey=[sb_publishable_123]]"

        val mapped = ErrorCodeMapper.mapCodeToMessage(rawSupabaseError, fallback = "Đăng nhập thất bại.")

        assertEquals("Email hoặc mật khẩu không chính xác.", mapped)
        assertFalse(mapped.contains("Bearer"))
    }
}
