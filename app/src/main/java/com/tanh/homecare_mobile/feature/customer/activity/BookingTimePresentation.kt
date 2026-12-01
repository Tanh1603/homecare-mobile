package com.tanh.homecare_mobile.feature.customer.activity

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal fun formatLocalBookingTime(value: String?): String? {
    if (value.isNullOrBlank()) return null
    val instant = runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT).apply {
            isLenient = false
        }.parse(value.replace(Regex("""\.\d+(?=Z|[+-])"""), ""))
    }.getOrNull() ?: return null
    return SimpleDateFormat("HH:mm · dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).apply {
        timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    }.format(instant)
}
