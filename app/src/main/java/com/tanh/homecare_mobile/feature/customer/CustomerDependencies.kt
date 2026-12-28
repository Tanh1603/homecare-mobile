package com.tanh.homecare_mobile.feature.customer

import android.content.Context
import com.tanh.homecare_mobile.core.network.HomeCareApiClient
import com.tanh.homecare_mobile.core.media.MediaDependencies
import com.tanh.homecare_mobile.feature.customer.activity.CustomerActivityViewModel
import com.tanh.homecare_mobile.feature.customer.ai.AiApiService
import com.tanh.homecare_mobile.feature.customer.ai.AiChatViewModel
import com.tanh.homecare_mobile.feature.customer.ai.AiRepository
import com.tanh.homecare_mobile.feature.customer.ai.DefaultAiRepository
import com.tanh.homecare_mobile.feature.customer.commerce.CartManager
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceApiService
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceCheckoutViewModel
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.DataStorePendingCheckoutStore
import com.tanh.homecare_mobile.feature.customer.commerce.DefaultCommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.InMemoryPendingCheckoutStore
import com.tanh.homecare_mobile.feature.customer.commerce.PendingCheckoutStore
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

    @Volatile
    private var pendingCheckoutStore: PendingCheckoutStore? = null

    @Volatile
    private var accountScopeProvider: () -> String = { "guest" }

    fun initialize(context: Context, subjectProvider: () -> String) {
        if (pendingCheckoutStore == null) {
            pendingCheckoutStore = DataStorePendingCheckoutStore.fromContext(context)
        }
        accountScopeProvider = subjectProvider
    }

    suspend fun clearPendingCheckoutForCurrentAccount() {
        val store = pendingCheckoutStore ?: return
        runCatching { store.clearAccount(accountScopeProvider()) }
    }

    val cartRepository: com.tanh.homecare_mobile.feature.customer.commerce.CartRepository by lazy {
        com.tanh.homecare_mobile.feature.customer.commerce.DefaultCartRepository(
            HomeCareApiClient.createService<com.tanh.homecare_mobile.feature.customer.commerce.CartApiService>()
        )
    }

    val cartManager: CartManager by lazy { CartManager(cartRepository) }

    val commerceRepository: CommerceRepository by lazy {
        DefaultCommerceRepository(HomeCareApiClient.createService<CommerceApiService>())
    }

    val householdRepository: HouseholdRepository by lazy {
        DefaultHouseholdRepository(HomeCareApiClient.createService<HouseholdApiService>())
    }

    val bookingRepository: BookingRepository by lazy {
        DefaultBookingRepository(HomeCareApiClient.createService<BookingApiService>())
    }

    val aiRepository: AiRepository by lazy {
        DefaultAiRepository(HomeCareApiClient.createAiService<AiApiService>())
    }

    val mediaUploadRepository by lazy { MediaDependencies.uploadRepository }

    fun provideHomeViewModel(): SuperAppHomeViewModel = SuperAppHomeViewModel(commerceRepository, bookingRepository)
    fun provideCheckoutViewModel(): CommerceCheckoutViewModel = CommerceCheckoutViewModel(
        cartManager = cartManager,
        repository = commerceRepository,
        pendingStore = pendingCheckoutStore ?: InMemoryPendingCheckoutStore(),
        accountScopeProvider = accountScopeProvider
    )
    fun provideHouseholdViewModel(): HouseholdViewModel =
        HouseholdViewModel(householdRepository, commerceRepository, bookingRepository)
    fun provideBookingViewModel(): BookingViewModel =
        BookingViewModel(bookingRepository, householdRepository = householdRepository)
    fun provideActivityViewModel(): CustomerActivityViewModel = CustomerActivityViewModel(commerceRepository, bookingRepository)
    fun provideAiChatViewModel(): AiChatViewModel = AiChatViewModel(aiRepository, mediaUploadRepository)
}
