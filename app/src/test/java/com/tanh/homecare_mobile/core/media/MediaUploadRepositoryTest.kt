package com.tanh.homecare_mobile.core.media

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response as RetrofitResponse
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private class ByteSource(
    override val fileName: String,
    override val contentType: String,
    private val payload: ByteArray,
    override val sizeBytes: Long? = payload.size.toLong()
) : MediaContentSource {
    val openCount = AtomicInteger(0)
    override fun openInputStream(): InputStream {
        openCount.incrementAndGet()
        return ByteArrayInputStream(payload)
    }
}

private class FakeMediaUploadApiService(
    var uploadUrl: String = "https://storage.example.com/signed-put?token=secret",
    var confirmShouldFail: Boolean = false
) : MediaUploadApiService {
    var initCalls = 0
    var confirmCalls = 0
    val cancelledIds = mutableListOf<String>()
    var lastInitRequest: MediaUploadInitRequest? = null

    override suspend fun initUpload(request: MediaUploadInitRequest): RetrofitResponse<ApiEnvelope<MediaUploadInitResponse>> {
        initCalls++
        lastInitRequest = request
        return RetrofitResponse.success(
            ApiEnvelope(
                success = true,
                code = 201,
                data = MediaUploadInitResponse(
                    mediaId = "media-uuid-1",
                    purpose = request.purpose,
                    bucket = "booking-evidence",
                    objectKey = "booking/2026/media-uuid-1.jpg",
                    uploadUrl = uploadUrl,
                    method = "PUT"
                )
            )
        )
    }

    override suspend fun confirmUpload(mediaId: String): RetrofitResponse<ApiEnvelope<MediaAssetResponse>> {
        confirmCalls++
        if (confirmShouldFail) {
            return RetrofitResponse.error(
                422,
                "{\"success\":false}".toResponseBody("application/json".toMediaType())
            )
        }
        return RetrofitResponse.success(
            ApiEnvelope(
                success = true,
                code = 200,
                data = MediaAssetResponse(
                    mediaId = mediaId,
                    purpose = "PRIVATE_IMAGE",
                    status = "VERIFIED",
                    bucket = "booking-evidence",
                    objectKey = "booking/2026/media-uuid-1.jpg",
                    originalFileName = lastInitRequest?.fileName ?: "photo.jpg",
                    contentType = lastInitRequest?.contentType ?: "image/jpeg",
                    sizeBytes = lastInitRequest?.expectedSizeBytes
                )
            )
        )
    }

    override suspend fun cancelUpload(mediaId: String): RetrofitResponse<Unit> {
        cancelledIds += mediaId
        return RetrofitResponse.success(204, Unit)
    }

    override suspend fun getReadUrl(mediaId: String): RetrofitResponse<ApiEnvelope<MediaReadUrlResponse>> {
        return RetrofitResponse.success(
            ApiEnvelope(
                success = true,
                code = 200,
                data = MediaReadUrlResponse(
                    mediaId = mediaId,
                    readUrl = "https://storage.example.com/signed-read/$mediaId"
                )
            )
        )
    }
}

class MediaUploadRepositoryTest {

    private fun clientWithInterceptor(interceptor: Interceptor): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()

    @Test
    fun `uploadMedia streams chunks through init put confirm without auth header on direct upload`() = runBlocking {
        val api = FakeMediaUploadApiService()
        val payload = ByteArray(24 * 1024) { (it % 127).toByte() }
        val source = ByteSource("work-photo.jpg", "image/jpeg", payload)
        var capturedRequest: Request? = null
        var uploadedBytes = ByteArray(0)

        val directClient = clientWithInterceptor { chain ->
            val req = chain.request()
            capturedRequest = req
            val buf = Buffer()
            req.body?.writeTo(buf)
            uploadedBytes = buf.readByteArray()
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("".toResponseBody(null))
                .build()
        }

        val repo = MediaUploadRepository(api, directClient, "http://10.0.2.2:8080/api/v1/")
        val progress = mutableListOf<Int>()
        val result = repo.uploadMedia(MediaPurpose.PRIVATE_IMAGE, source) { pct ->
            progress += pct
        }

        assertTrue(result.isSuccess)
        val media = result.getOrThrow()
        assertEquals("media-uuid-1", media.mediaId)
        assertEquals("booking/2026/media-uuid-1.jpg", media.objectKey)
        assertEquals(1, api.initCalls)
        assertEquals(1, api.confirmCalls)
        assertEquals(0, api.cancelledIds.size)
        assertEquals(1, source.openCount.get())
        assertArrayEquals(payload, uploadedBytes)
        assertNull(capturedRequest?.header("Authorization"))
        assertTrue(progress.contains(100))
    }

    @Test
    fun `resolves relative local fallback path against api base origin`() = runBlocking {
        val api = FakeMediaUploadApiService(uploadUrl = "/api/v1/media/local/media-uuid-1?token=dev")
        var requestedUrl = ""
        val directClient = clientWithInterceptor { chain ->
            requestedUrl = chain.request().url.toString()
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("".toResponseBody(null))
                .build()
        }

        val repo = MediaUploadRepository(api, directClient, "http://10.0.2.2:8080/api/v1/")
        val result = repo.uploadMedia(
            MediaPurpose.PRIVATE_IMAGE,
            ByteSource("noshow.png", "image/png", byteArrayOf(1, 2, 3))
        )

        assertTrue(result.isSuccess)
        assertEquals("http://10.0.2.2:8080/api/v1/media/local/media-uuid-1?token=dev", requestedUrl)
    }

    @Test
    fun `rejects invalid mime type, empty file, and oversized file before init`() = runBlocking {
        val api = FakeMediaUploadApiService()
        val repo = MediaUploadRepository(api, clientWithInterceptor { error("Should not send HTTP") })

        val badMime = repo.uploadMedia(
            MediaPurpose.PRIVATE_IMAGE,
            ByteSource("doc.pdf", "application/pdf", byteArrayOf(1, 2, 3))
        )
        assertTrue(badMime.isFailure)

        val emptyFile = repo.uploadMedia(
            MediaPurpose.PRIVATE_IMAGE,
            ByteSource("empty.jpg", "image/jpeg", ByteArray(0), sizeBytes = 0L)
        )
        assertTrue(emptyFile.isFailure)

        val tooBig = repo.uploadMedia(
            MediaPurpose.PRIVATE_IMAGE,
            ByteSource("huge.jpg", "image/jpeg", byteArrayOf(1), sizeBytes = 6L * 1024L * 1024L)
        )
        assertTrue(tooBig.isFailure)
        assertEquals(0, api.initCalls)
    }

    @Test
    fun `cancels session when storage PUT or confirm fails`() = runBlocking {
        val apiPutFail = FakeMediaUploadApiService()
        val failingPutClient = clientWithInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(500)
                .message("Storage Error")
                .body("".toResponseBody(null))
                .build()
        }

        val repo1 = MediaUploadRepository(apiPutFail, failingPutClient)
        val res1 = repo1.uploadMedia(
            MediaPurpose.PRIVATE_IMAGE,
            ByteSource("a.jpg", "image/jpeg", byteArrayOf(1, 2))
        )
        assertTrue(res1.isFailure)
        assertEquals(listOf("media-uuid-1"), apiPutFail.cancelledIds)
        assertEquals(0, apiPutFail.confirmCalls)

        val apiConfirmFail = FakeMediaUploadApiService(confirmShouldFail = true)
        val okPutClient = clientWithInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("".toResponseBody(null))
                .build()
        }
        val repo2 = MediaUploadRepository(apiConfirmFail, okPutClient)
        val res2 = repo2.uploadMedia(
            MediaPurpose.PRIVATE_IMAGE,
            ByteSource("a.jpg", "image/jpeg", byteArrayOf(1, 2))
        )
        assertTrue(res2.isFailure)
        assertEquals(listOf("media-uuid-1"), apiConfirmFail.cancelledIds)
    }

    @Test
    fun `coroutine cancellation aborts in-flight upload and cleans up remote session`() = runBlocking {
        val api = FakeMediaUploadApiService()
        val startedLatch = CountDownLatch(1)
        val blockingClient = clientWithInterceptor { chain ->
            startedLatch.countDown()
            try {
                Thread.sleep(5_000)
            } catch (_: InterruptedException) {
            }
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("".toResponseBody(null))
                .build()
        }
        val repo = MediaUploadRepository(api, blockingClient)

        val job = async(Dispatchers.Default) {
            repo.uploadMedia(
                MediaPurpose.PRIVATE_IMAGE,
                ByteSource("slow.jpg", "image/jpeg", byteArrayOf(1, 2, 3))
            )
        }

        assertTrue(startedLatch.await(2, TimeUnit.SECONDS))
        job.cancel()
        var caughtCancel = false
        try {
            job.await()
        } catch (_: CancellationException) {
            caughtCancel = true
        }
        delay(100)
        assertTrue(caughtCancel)
        assertEquals(listOf("media-uuid-1"), api.cancelledIds)
    }
}
