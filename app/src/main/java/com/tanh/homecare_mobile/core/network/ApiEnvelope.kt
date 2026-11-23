package com.tanh.homecare_mobile.core.network

import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    val success: Boolean? = null,
    val code: Int? = null,
    val errorCode: String? = null,
    val message: String? = null,
    val data: T? = null,
    val meta: ApiMeta? = null,
    val error: ApiError? = null,
    val errors: List<FieldError> = emptyList(),
    val timestamp: String? = null,
    val traceId: String? = null
) {
    fun resolveErrorCode(): String? = errorCode ?: error?.code

    fun resolveErrorMessage(): String? = message ?: error?.message
}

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
data class Pagination(
    val page: Int = 1,
    val size: Int = 20,
    val totalItems: Long = 0L,
    val totalPages: Int = 0
)

@Serializable
data class PageResponse<T>(
    val items: List<T> = emptyList(),
    val pagination: Pagination? = null,
    val page: Int = 1,
    val size: Int = 20,
    val total: Long = 0L,
    val totalPages: Int = 0
) {
    fun toPagedResult(): PagedResult<T> {
        val currentPage = pagination?.page ?: page
        val currentSize = pagination?.size ?: size
        val totalCount = pagination?.totalItems ?: total
        val pages = pagination?.totalPages ?: totalPages
        return PagedResult(
            items = items,
            page = currentPage,
            size = currentSize,
            totalItems = totalCount,
            totalPages = pages
        )
    }
}

data class PagedResult<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val totalItems: Long,
    val totalPages: Int
) {
    val hasNextPage: Boolean get() = page < totalPages
}
