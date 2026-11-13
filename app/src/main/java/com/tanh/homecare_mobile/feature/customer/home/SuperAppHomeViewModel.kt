package com.tanh.homecare_mobile.feature.customer.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuperAppHomeUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val selectedCategory: String? = null,
    val products: List<ProductDto> = emptyList(),
    val featuredServices: List<ServiceOfferingItemDto> = emptyList(),
    val errorMessage: String? = null
)

class SuperAppHomeViewModel(
    private val repository: CommerceRepository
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
                    isLoading = !isRefresh && it.products.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = null
                )
            }

            val (productsResult, servicesResult) = coroutineScope {
                val productsDeferred = async {
                    repository.getProducts(category = _uiState.value.selectedCategory)
                }
                val servicesDeferred = async {
                    repository.getFeaturedServices()
                }
                productsDeferred.await() to servicesDeferred.await()
            }

            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    isRefreshing = false,
                    products = productsResult.getOrDefault(current.products),
                    featuredServices = servicesResult.getOrDefault(current.featuredServices),
                    errorMessage = productsResult.exceptionOrNull()?.message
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
