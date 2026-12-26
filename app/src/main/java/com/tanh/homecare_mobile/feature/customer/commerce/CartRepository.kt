package com.tanh.homecare_mobile.feature.customer.commerce

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import kotlinx.coroutines.CancellationException
import retrofit2.Response

class CartApiException(
    val httpStatus: Int,
    val errorCode: String?,
    override val message: String
) : Exception(message)

interface CartRepository {
    suspend fun getCart(): Result<CartResponseDto>
    suspend fun addItem(
        productId: String,
        quantity: Int,
        targetDeviceId: String? = null,
        expectedVersion: Long? = null,
        replaceMerchant: Boolean? = null
    ): Result<CartResponseDto>

    suspend fun updateItem(
        itemId: String,
        quantity: Int,
        expectedVersion: Long? = null
    ): Result<CartResponseDto>

    suspend fun removeItem(
        itemId: String,
        expectedVersion: Long? = null
    ): Result<CartResponseDto>

    suspend fun clearCart(expectedVersion: Long? = null): Result<CartResponseDto>
    suspend fun setInstallation(
        offeringId: String,
        productId: String,
        expectedVersion: Long? = null
    ): Result<CartResponseDto>
    suspend fun clearInstallation(expectedVersion: Long? = null): Result<CartResponseDto>
}

class DefaultCartRepository(
    private val apiService: CartApiService
) : CartRepository {

    override suspend fun getCart(): Result<CartResponseDto> =
        execute { apiService.getCart() }

    override suspend fun addItem(
        productId: String,
        quantity: Int,
        targetDeviceId: String?,
        expectedVersion: Long?,
        replaceMerchant: Boolean?
    ): Result<CartResponseDto> = execute {
        apiService.addItem(
            AddCartItemRequestDto(
                productId = productId,
                quantity = quantity,
                targetDeviceId = targetDeviceId,
                expectedVersion = expectedVersion,
                replaceMerchant = replaceMerchant
            )
        )
    }

    override suspend fun updateItem(
        itemId: String,
        quantity: Int,
        expectedVersion: Long?
    ): Result<CartResponseDto> = execute {
        apiService.updateItem(
            itemId = itemId,
            request = UpdateCartItemRequestDto(quantity = quantity, expectedVersion = expectedVersion)
        )
    }

    override suspend fun removeItem(
        itemId: String,
        expectedVersion: Long?
    ): Result<CartResponseDto> = execute {
        apiService.removeItem(itemId = itemId, expectedVersion = expectedVersion)
    }

    override suspend fun clearCart(expectedVersion: Long?): Result<CartResponseDto> =
        execute { apiService.clearCart(expectedVersion = expectedVersion) }

    override suspend fun setInstallation(
        offeringId: String,
        productId: String,
        expectedVersion: Long?
    ): Result<CartResponseDto> = execute {
        apiService.setInstallation(
            SetCartInstallationRequestDto(
                offeringId = offeringId,
                productId = productId,
                expectedVersion = expectedVersion
            )
        )
    }

    override suspend fun clearInstallation(expectedVersion: Long?): Result<CartResponseDto> =
        execute { apiService.clearInstallation(expectedVersion = expectedVersion) }

    private suspend fun execute(
        call: suspend () -> Response<ApiEnvelope<CartResponseDto>>
    ): Result<CartResponseDto> = try {
        val response = call()
        val body = response.body()
        if (response.isSuccessful && body?.data != null) {
            Result.success(body.data)
        } else {
            val code = body?.resolveErrorCode()
            val message = body?.resolveErrorMessage()
                ?: if (response.code() == 409) {
                    "Giỏ hàng đã thay đổi, vui lòng làm mới và thử lại."
                } else {
                    "Không thể đồng bộ giỏ hàng (${response.code()})"
                }
            Result.failure(CartApiException(response.code(), code, message))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
