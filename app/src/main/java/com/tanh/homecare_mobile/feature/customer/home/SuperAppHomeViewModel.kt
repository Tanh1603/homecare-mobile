package com.tanh.homecare_mobile.feature.customer.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuperAppHomeUiState(
    val isLoading: Boolean = false,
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

    fun loadFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val productsResult = repository.getProducts(category = _uiState.value.selectedCategory)
            val servicesResult = repository.getFeaturedServices()

            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    products = productsResult.getOrDefault(emptyList()),
                    featuredServices = servicesResult.getOrDefault(emptyList()),
                    errorMessage = productsResult.exceptionOrNull()?.message
                )
            }
        }
    }

    fun selectCategory(category: String?) {
        if (_uiState.value.selectedCategory == category) return
        _uiState.update { it.copy(selectedCategory = category, isLoading = true) }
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
        loadFeed()
    }
}
