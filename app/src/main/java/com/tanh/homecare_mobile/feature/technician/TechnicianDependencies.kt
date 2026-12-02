package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.core.media.MediaUploadApiService
import com.tanh.homecare_mobile.core.media.MediaUploadRepository
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.feature.technician.jobs.TechnicianJobViewModel
import com.tanh.homecare_mobile.feature.technician.schedule.TechnicianScheduleViewModel

object TechnicianDependencies {

    val technicianRepository: TechnicianRepository by lazy {
        TechnicianRepository(HomeCareApiClient.createService<TechnicianApiService>())
    }

    val mediaUploadRepository: MediaUploadRepository by lazy {
        MediaUploadRepository(
            apiService = HomeCareApiClient.createService<MediaUploadApiService>(),
            directUploadClient = HomeCareApiClient.createDirectUploadClient()
        )
    }

    fun provideJobViewModel(): TechnicianJobViewModel =
        TechnicianJobViewModel(technicianRepository, mediaUploadRepository)

    fun provideScheduleViewModel(): TechnicianScheduleViewModel =
        TechnicianScheduleViewModel(technicianRepository)
}
