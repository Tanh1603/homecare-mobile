package com.tanh.homecare_mobile.feature.customer

import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.core.media.MediaDependencies
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityViewModel
import com.tanh.homecare_mobile.feature.customer.commerce.CartManager
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceApiService
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceCheckoutViewModel
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.DefaultCommerceRepository
import com.tanh.homecare_mobile.feature.customer.home.SuperAppHomeViewModel
import com.tanh.homecare_mobile.feature.customer.household.DefaultHouseholdRepository
import com.tanh.homecare_mobile.feature.customer.household.HouseholdApiService
import com.tanh.homecare_mobile.feature.customer.household.HouseholdRepository
import com.tanh.homecare_mobile.feature.customer.household.HouseholdViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingApiService
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.DefaultBookingRepository

object CustomerDependencies {

    val cartManager: CartManager by lazy { CartManager() }

    val commerceRepository: CommerceRepository by lazy {
        DefaultCommerceRepository(HomeCareApiClient.createService<CommerceApiService>())
    }

    val householdRepository: HouseholdRepository by lazy {
        DefaultHouseholdRepository(HomeCareApiClient.createService<HouseholdApiService>())
    }

    val bookingRepository: BookingRepository by lazy {
        DefaultBookingRepository(HomeCareApiClient.createService<BookingApiService>())
    }

    val mediaUploadRepository by lazy { MediaDependencies.uploadRepository }

    fun provideHomeViewModel(): SuperAppHomeViewModel = SuperAppHomeViewModel(commerceRepository, bookingRepository)
    fun provideCheckoutViewModel(): CommerceCheckoutViewModel = CommerceCheckoutViewModel(cartManager, commerceRepository)
    fun provideHouseholdViewModel(): HouseholdViewModel =
        HouseholdViewModel(householdRepository, commerceRepository, bookingRepository)
    fun provideBookingViewModel(): BookingViewModel = BookingViewModel(bookingRepository)
    fun provideActivityViewModel(): CustomerActivityViewModel = CustomerActivityViewModel(commerceRepository, bookingRepository)
}
