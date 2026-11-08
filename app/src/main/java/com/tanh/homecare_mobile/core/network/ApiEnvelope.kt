package com.tanh.homecare_mobile.core.network

import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    val data: T? = null,
    val meta: ApiMeta? = null,
    val error: ApiError? = null
)

@Serializable
data class ApiMeta(
    val page: Int? = null,
    val size: Int? = null,
    val total: Long? = null,
    val totalPages: Int? = null,
    val correlationId: String? = null,
    val timestamp: String? = null
)

@Serializable
data class ApiError(
    val code: String,
    val message: String? = null,
    val details: List<FieldError> = emptyList()
)

@Serializable
data class FieldError(
    val field: String,
    val code: String? = null,
    val message: String? = null
)

@Serializable
data class PageResponse<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val size: Int = 20,
    val total: Long = 0L,
    val totalPages: Int = 0
)
