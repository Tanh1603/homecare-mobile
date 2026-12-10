package com.tanh.homecare_mobile.feature.customer.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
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
    val products: List<ProductDto> = emptyList(),
    val featuredServices: List<ServiceOfferingItemDto> = emptyList(),
    val activeBookings: List<BookingDto> = emptyList(),
    val activeBookingsError: String? = null,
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

private fun parseBookingInstantMillis(value: String?): Long? {
    val trimmed = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return runCatching { java.time.Instant.parse(trimmed).toEpochMilli() }.getOrNull()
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
                    activeBookingsError = null
                )
            }

            val (productsResult, servicesResult, bookingsResult) = coroutineScope {
                val productsDeferred = async {
                    repository.getProducts(category = _uiState.value.selectedCategory)
                }
                val servicesDeferred = async {
                    repository.getFeaturedServices()
                }
                val bookingsDeferred = async {
                    bookingRepository?.listBookings() ?: Result.success(emptyList())
                }
                Triple(productsDeferred.await(), servicesDeferred.await(), bookingsDeferred.await())
            }

            val activeBookings = bookingsResult.getOrNull()
                ?.filter { it.status.uppercase() !in TERMINAL_BOOKING_STATUSES }
                ?.let(::sortActiveBookingsForHome)
                ?: _uiState.value.activeBookings

            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    isRefreshing = false,
                    products = productsResult.getOrDefault(current.products),
                    featuredServices = servicesResult.getOrDefault(current.featuredServices),
                    activeBookings = activeBookings,
                    activeBookingsError = bookingsResult.exceptionOrNull()?.message,
                    errorMessage = if (servicesResult.isFailure && productsResult.isFailure) {
                        servicesResult.exceptionOrNull()?.message ?: productsResult.exceptionOrNull()?.message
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

    fun refresh() {
        loadFeed(isRefresh = true)
    }
}
