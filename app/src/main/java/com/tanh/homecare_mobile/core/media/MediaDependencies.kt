package com.tanh.homecare_mobile.core.media

import com.tanh.homecare_mobile.core.network.HomeCareApiClient

object MediaDependencies {
    val uploadRepository: MediaUploadRepository by lazy {
        MediaUploadRepository(
            apiService = HomeCareApiClient.createService<MediaUploadApiService>(),
            directUploadClient = HomeCareApiClient.createDirectUploadClient()
        )
    }
}
