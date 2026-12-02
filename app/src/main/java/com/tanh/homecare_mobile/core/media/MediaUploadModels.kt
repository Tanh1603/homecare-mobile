package com.tanh.homecare_mobile.core.media

import kotlinx.serialization.Serializable
import java.io.InputStream

enum class MediaPurpose(val wireName: String) {
    ORG_LEGAL_EVIDENCE("ORG_LEGAL_EVIDENCE"),
    ORG_APPEAL_EVIDENCE("ORG_APPEAL_EVIDENCE"),
    PROVIDER_QUALIFICATION("PROVIDER_QUALIFICATION"),
    BOOKING_WORK_EVIDENCE("BOOKING_WORK_EVIDENCE"),
    BOOKING_NO_SHOW_EVIDENCE("BOOKING_NO_SHOW_EVIDENCE"),
    CATALOG_PRODUCT_IMAGE("CATALOG_PRODUCT_IMAGE"),
    WARRANTY_EVIDENCE("WARRANTY_EVIDENCE"),
    USER_AVATAR("USER_AVATAR"),
    SERVICE_REQUEST_ATTACHMENT("SERVICE_REQUEST_ATTACHMENT")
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
