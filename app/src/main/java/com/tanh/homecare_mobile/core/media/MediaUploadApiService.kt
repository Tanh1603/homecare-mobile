package com.tanh.homecare_mobile.core.media

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface MediaUploadApiService {

    @POST("media/uploads/init")
    suspend fun initUpload(
        @Body request: MediaUploadInitRequest
    ): Response<ApiEnvelope<MediaUploadInitResponse>>

    @POST("media/uploads/{mediaId}/confirm")
    suspend fun confirmUpload(
        @Path("mediaId") mediaId: String
    ): Response<ApiEnvelope<MediaAssetResponse>>

    @DELETE("media/uploads/{mediaId}")
    suspend fun cancelUpload(
        @Path("mediaId") mediaId: String
    ): Response<Unit>

    @GET("media/{mediaId}/read-url")
    suspend fun getReadUrl(
        @Path("mediaId") mediaId: String
    ): Response<ApiEnvelope<MediaReadUrlResponse>>
}
