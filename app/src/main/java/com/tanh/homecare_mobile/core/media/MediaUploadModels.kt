package com.tanh.homecare_mobile.core.media

import kotlinx.serialization.Serializable
import java.io.InputStream

enum class MediaPurpose(val wireName: String) {
    PRIVATE_DOCUMENT("PRIVATE_DOCUMENT"),
    PRIVATE_EVIDENCE("PRIVATE_EVIDENCE"),
    PRIVATE_IMAGE("PRIVATE_IMAGE"),
    PUBLIC_IMAGE("PUBLIC_IMAGE"),
    PUBLIC_AVATAR("PUBLIC_AVATAR")
}

@Serializable
data class MediaUploadInitRequest(
    val purpose: String,
    val fileName: String,
    val contentType: String,
    val expectedSizeBytes: Long? = null,
    val organizationId: String? = null
)

@Serializable
data class MediaUploadInitResponse(
    val mediaId: String,
    val purpose: String,
    val visibility: String = "PRIVATE",
    val immutable: Boolean = true,
    val bucket: String,
    val objectKey: String,
    val uploadUrl: String,
    val method: String = "PUT",
    val expiresInSeconds: Long = 900,
    val localFallback: Boolean = false
)

@Serializable
data class MediaAssetResponse(
    val mediaId: String,
    val purpose: String,
    val visibility: String = "PRIVATE",
    val status: String,
    val bucket: String,
    val objectKey: String,
    val originalFileName: String = "",
    val contentType: String = "",
    val sizeBytes: Long? = null,
    val publicUrl: String? = null
)

@Serializable
data class MediaReadUrlResponse(
    val mediaId: String? = null,
    val readUrl: String? = null,
    val url: String? = null,
    val expiresInSeconds: Int? = null
)

data class UploadedMediaResult(
    val mediaId: String,
    val objectKey: String,
    val bucket: String,
    val fileName: String,
    val contentType: String,
    val publicUrl: String? = null
)

interface MediaContentSource {
    val fileName: String
    val contentType: String
    val sizeBytes: Long?
    fun openInputStream(): InputStream?
}
