package com.tanh.homecare_mobile.feature.customer.commerce

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.PUT
import retrofit2.http.Query

@Serializable
data class AddCartItemRequestDto(
    val productId: String,
    val quantity: Int,
    val targetDeviceId: String? = null,
    val expectedVersion: Long? = null,
    val replaceMerchant: Boolean? = null
)

@Serializable
data class UpdateCartItemRequestDto(
    val quantity: Int,
    val expectedVersion: Long? = null
)

@Serializable
data class SetCartInstallationRequestDto(
    val offeringId: String,
    val productId: String,
    val expectedVersion: Long? = null
)

@Serializable
data class CartItemResponseDto(
    val id: String,
    val productId: String,
    val sku: String? = null,
    val name: String? = null,
    val brand: String? = null,
    val category: String? = null,
    val imageUrl: String? = null,
    val unitPrice: Long = 0L,
    val quantity: Int = 0,
    val availableQty: Int = 0,
    val active: Boolean = true,
    val installable: Boolean = false,
    val defaultInstallCategory: String? = null,
    val targetDeviceId: String? = null,
    val lineSubtotal: Long = 0L,
    val issues: List<String> = emptyList()
)

@Serializable
data class CartResponseDto(
    val cartId: String? = null,
    val version: Long = 0L,
    val merchantId: String? = null,
    val merchantName: String? = null,
    val items: List<CartItemResponseDto> = emptyList(),
    val installationOfferingId: String? = null,
    val installationProductId: String? = null,
    val subtotal: Long = 0L,
    val totalQuantity: Int = 0,
    val validationIssues: List<String> = emptyList(),
    val updatedAt: String? = null
)

interface CartApiService {
    @GET("cart")
    suspend fun getCart(): Response<ApiEnvelope<CartResponseDto>>

    @POST("cart/items")
    suspend fun addItem(@Body request: AddCartItemRequestDto): Response<ApiEnvelope<CartResponseDto>>

    @PATCH("cart/items/{itemId}")
    suspend fun updateItem(
        @Path("itemId") itemId: String,
        @Body request: UpdateCartItemRequestDto
    ): Response<ApiEnvelope<CartResponseDto>>

    @DELETE("cart/items/{itemId}")
    suspend fun removeItem(
        @Path("itemId") itemId: String,
        @Query("expectedVersion") expectedVersion: Long? = null
    ): Response<ApiEnvelope<CartResponseDto>>

    @DELETE("cart")
    suspend fun clearCart(
        @Query("expectedVersion") expectedVersion: Long? = null
    ): Response<ApiEnvelope<CartResponseDto>>

    @PUT("cart/installation")
    suspend fun setInstallation(
        @Body request: SetCartInstallationRequestDto
    ): Response<ApiEnvelope<CartResponseDto>>

    @DELETE("cart/installation")
    suspend fun clearInstallation(
        @Query("expectedVersion") expectedVersion: Long? = null
    ): Response<ApiEnvelope<CartResponseDto>>
}
