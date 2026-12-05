package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.core.media.MediaDependencies
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.feature.technician.jobs.TechnicianJobViewModel
import com.tanh.homecare_mobile.feature.technician.schedule.TechnicianScheduleViewModel

object TechnicianDependencies {

    val technicianRepository: TechnicianRepository by lazy {
        TechnicianRepository(HomeCareApiClient.createService<TechnicianApiService>())
    }

    val mediaUploadRepository by lazy { MediaDependencies.uploadRepository }

    fun provideJobViewModel(): TechnicianJobViewModel =
        TechnicianJobViewModel(technicianRepository, mediaUploadRepository)

    fun provideScheduleViewModel(): TechnicianScheduleViewModel =
        TechnicianScheduleViewModel(technicianRepository)
}
