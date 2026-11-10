package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.feature.technician.jobs.TechnicianJobViewModel
import com.tanh.homecare_mobile.feature.technician.schedule.TechnicianScheduleViewModel

object TechnicianDependencies {

    val technicianRepository: TechnicianRepository by lazy {
        TechnicianRepository(HomeCareApiClient.createService<TechnicianApiService>())
    }

    fun provideJobViewModel(): TechnicianJobViewModel = TechnicianJobViewModel(technicianRepository)

    fun provideScheduleViewModel(): TechnicianScheduleViewModel = TechnicianScheduleViewModel(technicianRepository)
}
