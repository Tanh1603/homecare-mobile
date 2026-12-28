package com.tanh.homecare_mobile.core.media

import com.tanh.homecare_mobile.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MediaUploadRepository(
    private val apiService: MediaUploadApiService,
    private val directUploadClient: OkHttpClient,
    private val apiBaseUrl: String = BuildConfig.API_BASE_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend fun uploadMedia(
        purpose: MediaPurpose,
        source: MediaContentSource,
        organizationId: String? = null,
        maxSizeBytes: Long = DEFAULT_MAX_IMAGE_BYTES,
        allowedMimeTypes: Set<String> = DEFAULT_IMAGE_MIME_TYPES,
        onProgress: (Int) -> Unit = {}
    ): Result<UploadedMediaResult> = withContext(ioDispatcher) {
        val normalizedType = source.contentType.trim().lowercase()
        if (allowedMimeTypes.isNotEmpty() && normalizedType !in allowedMimeTypes) {
            return@withContext Result.failure(
                IllegalArgumentException("Định dạng ảnh \"$normalizedType\" chưa được hỗ trợ.")
            )
        }
        val size = source.sizeBytes
        if (size != null) {
            if (size <= 0L) {
                return@withContext Result.failure(
                    IllegalArgumentException("Tệp ảnh trống hoặc không đọc được kích thước.")
                )
            }
            if (size > maxSizeBytes) {
                val maxMb = (maxSizeBytes / (1024L * 1024L)).coerceAtLeast(1L)
                return@withContext Result.failure(
                    IllegalArgumentException("Ảnh vượt quá giới hạn tối đa ${maxMb}MB.")
                )
            }
        }

        val initResponse = try {
            apiService.initUpload(
                MediaUploadInitRequest(
                    purpose = purpose.wireName,
                    fileName = source.fileName,
                    contentType = normalizedType,
                    expectedSizeBytes = size?.takeIf { true },
                    organizationId = organizationId
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        }

        val initData = initResponse.body()?.data
        if (!initResponse.isSuccessful || initData == null) {
            return@withContext Result.failure(
                IllegalStateException("Không thể khởi tạo phiên tải ảnh (${initResponse.code()}).")
            )
        }

        val targetUrl = resolveUploadUrl(initData.uploadUrl)
        try {
            val requestBody = StreamingMediaRequestBody(source, onProgress)
            val putRequest = Request.Builder()
                .url(targetUrl)
                .method(initData.method.ifBlank { "PUT" }, requestBody)
                .header("Content-Type", normalizedType)
                .build()

            executeStreamingCall(putRequest)
            onProgress(97)

            val confirmResponse = apiService.confirmUpload(initData.mediaId)
            val confirmed = confirmResponse.body()?.data
            if (!confirmResponse.isSuccessful || confirmed == null) {
                throw IllegalStateException("Xác nhận tệp ảnh thất bại (${confirmResponse.code()}).")
            }

            onProgress(100)
            Result.success(
                UploadedMediaResult(
                    mediaId = confirmed.mediaId,
                    objectKey = confirmed.objectKey,
                    bucket = confirmed.bucket,
                    fileName = confirmed.originalFileName.ifBlank { source.fileName },
                    contentType = confirmed.contentType.ifBlank { normalizedType },
                    publicUrl = confirmed.publicUrl
                )
            )
        } catch (ce: CancellationException) {
            withContext(NonCancellable) {
                cancelUploadBestEffort(initData.mediaId)
            }
            throw ce
        } catch (e: Exception) {
            cancelUploadBestEffort(initData.mediaId)
            Result.failure(e)
        }
    }

    suspend fun getReadUrl(mediaId: String): Result<String> = withContext(ioDispatcher) {
        if (mediaId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("mediaId is blank"))
        }
        try {
            val response = apiService.getReadUrl(mediaId)
            val data = response.body()?.data
            val raw = data?.readUrl?.takeIf { it.isNotBlank() }
                ?: data?.url?.takeIf { it.isNotBlank() }
            if (response.isSuccessful && raw != null) {
                Result.success(resolveUploadUrl(raw))
            } else {
                Result.failure(IllegalStateException("Không thể lấy đường dẫn ảnh (${response.code()})."))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelUploadBestEffort(mediaId: String) {
        if (mediaId.isBlank()) return
        runCatching { apiService.cancelUpload(mediaId) }
    }

    internal fun resolveUploadUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val base = apiBaseUrl.toHttpUrlOrNull() ?: return trimmed
        return if (trimmed.startsWith("/")) {
            "${base.scheme}://${base.host}" +
                (if (base.port != 80 && base.port != 443) ":${base.port}" else "") +
                trimmed
        } else {
            "${apiBaseUrl.trimEnd('/')}/$trimmed"
        }
    }

    private suspend fun executeStreamingCall(request: Request) {
        suspendCancellableCoroutine<Unit> { continuation ->
            val call = directUploadClient.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        if (!continuation.isActive) return
                        if (res.isSuccessful) {
                            continuation.resume(Unit)
                        } else {
                            continuation.resumeWithException(
                                IOException("Tải ảnh lên kho lưu trữ thất bại (${res.code}).")
                            )
                        }
                    }
                }
            })
        }
    }

    companion object {
        const val DEFAULT_MAX_IMAGE_BYTES: Long = 5L * 1024L * 1024L
        val DEFAULT_IMAGE_MIME_TYPES: Set<String> = setOf(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
        )
    }
}
