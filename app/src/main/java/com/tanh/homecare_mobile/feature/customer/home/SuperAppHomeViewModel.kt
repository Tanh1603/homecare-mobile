package com.tanh.homecare_mobile.feature.customer.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.core.format.updateDynamicServiceCategories
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val TERMINAL_BOOKING_STATUSES = setOf(
    "COMPLETED",
    "ACCEPTED",
    "CANCELLED",
    "EXPIRED",
    "CLOSED_UNRESOLVED",
    "REJECTED"
)

data class SuperAppHomeUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val selectedCategory: String? = null,
    val serviceCategories: List<ServiceCategoryDto> = emptyList(),
    val products: List<ProductDto> = emptyList(),
    val featuredServices: List<ServiceOfferingItemDto> = emptyList(),
    val activeBookings: List<BookingDto> = emptyList(),
    val activeBookingsError: String? = null,
    val servicesError: String? = null,
    val productsError: String? = null,
    val errorMessage: String? = null
)

internal fun sortActiveBookingsForHome(bookings: List<BookingDto>): List<BookingDto> =
    bookings.sortedWith(
        compareBy<BookingDto>(
            { !(it.hasPendingExtraCostApproval || it.status.equals("COMPLETED_PENDING_ACCEPTANCE", ignoreCase = true)) },
            { it.preferredStart.isNullOrBlank() },
            { parseBookingInstantMillis(it.preferredStart) ?: Long.MAX_VALUE },
            { -(parseBookingInstantMillis(it.createdAt) ?: 0L) }
        )
    )

private val BOOKING_TIME_FORMATS = listOf(
    "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
    "yyyy-MM-dd'T'HH:mm:ssXXX",
    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
    "yyyy-MM-dd'T'HH:mm:ss'Z'",
    "yyyy-MM-dd HH:mm:ss"
)

private fun parseBookingInstantMillis(value: String?): Long? {
    val trimmed = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    for (pattern in BOOKING_TIME_FORMATS) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(trimmed)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

class SuperAppHomeViewModel(
    private val repository: CommerceRepository,
    private val bookingRepository: BookingRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAppHomeUiState())
    val uiState: StateFlow<SuperAppHomeUiState> = _uiState.asStateFlow()

    init {
        loadFeed()
    }

    fun loadFeed(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.featuredServices.isEmpty() && it.products.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = null,
                    servicesError = null,
                    productsError = null,
                    activeBookingsError = null
                )
            }

            val (productsResult, servicesResult, bookingsResult, categoriesResult) = coroutineScope {
                val productsDeferred = async {
                    repository.getProducts(category = _uiState.value.selectedCategory)
                }
                val servicesDeferred = async {
                    repository.getFeaturedServices()
                }
                val bookingsDeferred = async {
                    bookingRepository?.listBookings() ?: Result.success(emptyList())
                }
                val categoriesDeferred = async {
                    bookingRepository?.listServiceCategories() ?: Result.success(emptyList())
                }
                listOf(
                    productsDeferred.await(),
                    servicesDeferred.await(),
                    bookingsDeferred.await(),
                    categoriesDeferred.await()
                )
            }

            @Suppress("UNCHECKED_CAST")
            val typedProducts = productsResult as Result<List<ProductDto>>
            @Suppress("UNCHECKED_CAST")
            val typedServices = servicesResult as Result<List<ServiceOfferingItemDto>>
            @Suppress("UNCHECKED_CAST")
            val typedBookings = bookingsResult as Result<List<BookingDto>>
            @Suppress("UNCHECKED_CAST")
            val typedCategories = categoriesResult as Result<List<ServiceCategoryDto>>

            val loadedCategories = typedCategories.getOrNull()
                ?.filter { it.active }
                ?.sortedBy { it.displayOrder }
                ?.also { if (it.isNotEmpty()) updateDynamicServiceCategories(it) }
                ?: _uiState.value.serviceCategories

            val activeBookings = typedBookings.getOrNull()
                ?.filter { it.status.uppercase() !in TERMINAL_BOOKING_STATUSES }
                ?.let(::sortActiveBookingsForHome)
                ?: _uiState.value.activeBookings

            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    isRefreshing = false,
                    serviceCategories = loadedCategories,
                    products = typedProducts.getOrDefault(current.products),
                    featuredServices = typedServices.getOrDefault(current.featuredServices),
                    activeBookings = activeBookings,
                    activeBookingsError = typedBookings.exceptionOrNull()?.message,
                    servicesError = typedServices.exceptionOrNull()?.message,
                    productsError = typedProducts.exceptionOrNull()?.message,
                    errorMessage = if (typedServices.isFailure && typedProducts.isFailure) {
                        typedServices.exceptionOrNull()?.message ?: typedProducts.exceptionOrNull()?.message
                    } else null
                )
            }
        }
    }

    fun selectCategory(category: String?) {
        if (_uiState.value.selectedCategory == category) return
        _uiState.update { it.copy(selectedCategory = category, isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.getProducts(category = category)
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    products = result.getOrDefault(emptyList()),
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun retryServices() {
        viewModelScope.launch {
            _uiState.update { it.copy(servicesError = null) }
            val result = repository.getFeaturedServices()
            _uiState.update { current ->
                current.copy(
                    featuredServices = result.getOrDefault(current.featuredServices),
                    servicesError = result.exceptionOrNull()?.message,
                    errorMessage = if (result.isFailure && current.productsError != null) {
                        result.exceptionOrNull()?.message ?: current.productsError
                    } else null
                )
            }
        }
    }

    fun retryProducts() {
        viewModelScope.launch {
            _uiState.update { it.copy(productsError = null) }
            val result = repository.getProducts(category = _uiState.value.selectedCategory)
            _uiState.update { current ->
                current.copy(
                    products = result.getOrDefault(current.products),
                    productsError = result.exceptionOrNull()?.message,
                    errorMessage = if (result.isFailure && current.servicesError != null) {
                        current.servicesError ?: result.exceptionOrNull()?.message
                    } else null
                )
            }
        }
    }

    fun refresh() {
        loadFeed(isRefresh = true)
    }
}
