package com.tanh.homecare_mobile.core.media

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.io.InputStream

class ContentUriMediaSource(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
    fallbackNamePrefix: String = "evidence"
) : MediaContentSource {

    private val resolvedMetadata: Pair<String, Long?> by lazy {
        var displayName: String? = null
        var size: Long? = null
        contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx)
                }
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx)
                }
            }
        }
        val cleanName = displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: "${fallbackNamePrefix}_${System.currentTimeMillis()}.jpg"
        cleanName to size
    }

    override val fileName: String
        get() = resolvedMetadata.first

    override val contentType: String
        get() = contentResolver.getType(uri)?.trim()?.takeIf { it.isNotBlank() } ?: "image/jpeg"

    override val sizeBytes: Long?
        get() = resolvedMetadata.second

    override fun openInputStream(): InputStream? = contentResolver.openInputStream(uri)
}

/**
 * Streams media content in 8 KB chunks to OkHttp without materializing the payload in RAM.
 */
class StreamingMediaRequestBody(
    private val source: MediaContentSource,
    private val onProgress: (Int) -> Unit = {}
) : RequestBody() {

    override fun contentType(): MediaType? =
        source.contentType.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()

    override fun contentLength(): Long = source.sizeBytes?.takeIf { it >= 0L } ?: -1L

    override fun writeTo(sink: BufferedSink) {
        val stream = source.openInputStream()
            ?: throw IOException("Không thể mở luồng đọc tệp \"${source.fileName}\".")
        val total = contentLength()
        val buffer = ByteArray(DEFAULT_CHUNK_BYTES)
        var uploaded = 0L
        var lastPercent = -1

        stream.use { input ->
            while (true) {
                if (Thread.currentThread().isInterrupted) {
                    throw IOException("Upload interrupted")
                }
                val read = input.read(buffer)
                if (read == -1) break
                if (read > 0) {
                    sink.write(buffer, 0, read)
                    uploaded += read
                    if (total > 0L) {
                        val percent = ((uploaded * 95L) / total).toInt().coerceIn(0, 95)
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent)
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val DEFAULT_CHUNK_BYTES = 8 * 1024
    }
}
