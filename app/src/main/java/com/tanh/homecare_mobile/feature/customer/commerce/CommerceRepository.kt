package com.tanh.homecare_mobile.feature.customer.commerce

import com.tanh.homecare_mobile.core.network.PagedResult
import kotlinx.coroutines.CancellationException

interface CommerceRepository {
    suspend fun getProductsPage(
        query: String? = null,
        category: String? = null,
        minPrice: Long? = null,
        maxPrice: Long? = null,
        inStock: Boolean? = null,
        page: Int = 1,
        size: Int = 20,
        sort: String? = null
    ): Result<PagedResult<ProductDto>> = getProducts(
        query = query,
        category = category,
        minPrice = minPrice,
        maxPrice = maxPrice,
        inStock = inStock,
        page = page,
        size = size,
        sort = sort
    ).map { items ->
        PagedResult(
            items = items,
            page = page,
            size = size,
            totalItems = items.size.toLong(),
            totalPages = if (items.isEmpty()) 0 else page
        )
    }

    suspend fun getProducts(
        query: String? = null,
        category: String? = null,
        minPrice: Long? = null,
        maxPrice: Long? = null,
        inStock: Boolean? = null,
        page: Int = 1,
        size: Int = 20,
        sort: String? = null
    ): Result<List<ProductDto>>

    suspend fun getFeaturedServices(): Result<List<ServiceOfferingItemDto>>

    suspend fun getAffiliatedServices(
        merchantOrgId: String,
        category: String? = null
    ): Result<List<ServiceOfferingItemDto>> =
        getFeaturedServices().map { list ->
            val targetCat = category?.trim()?.takeIf { it.isNotEmpty() }
            list.filter {
                it.providerId == merchantOrgId &&
                    (targetCat == null || it.category.equals(targetCat, ignoreCase = true))
            }
        }

    suspend fun getProductDetail(productId: String): Result<ProductDto>

    suspend fun getPartCompatibility(
        partProductId: String,
        deviceType: String,
        deviceBrand: String,
        deviceModel: String
    ): Result<PartCompatibilityResultDto> = Result.failure(
        IllegalStateException("Compatibility service unavailable")
    )

    suspend fun getCapabilities(): Result<CommerceCapabilitiesResponse> =
        Result.success(CommerceCapabilitiesResponse())

    suspend fun createOrder(items: List<OrderLineRequest>, shippingAddress: String): Result<OrderResponse>

    suspend fun createOrderWithAddress(
        items: List<OrderLineRequest>,
        shippingAddress: String? = null,
        shippingAddressId: String? = null,
        installOfferingId: String? = null,
        serviceAddressId: String? = null,
        preferredInstallStart: String? = null,
        installProviderId: String? = null,
        installConsentAccepted: Boolean? = null,
        installConsentVersion: String? = null,
        idempotencyKey: String? = null,
        paymentMethod: String = "VNPAY"
    ): Result<OrderResponse> = createOrder(items, shippingAddress ?: "")

    suspend fun listOrders(page: Int = 1, size: Int = 20): Result<List<OrderResponse>>

    suspend fun getOrder(orderId: String): Result<OrderResponse>

    suspend fun cancelOrder(orderId: String): Result<OrderResponse> =
        Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun createPaymentAttempt(
        orderId: String,
        returnUrl: String = "homecare://payment-result",
        idempotencyKey: String? = null
    ): Result<PaymentAttemptResponse> = createPaymentAttempt(orderId, returnUrl)

    suspend fun createPaymentAttempt(orderId: String, returnUrl: String = "homecare://payment-result"): Result<PaymentAttemptResponse>

    suspend fun createOrderReturn(orderId: String, lineId: String, returnType: String, quantity: Int, reason: String): Result<OrderReturnResponse>

    suspend fun createOrderReturnWithUnits(
        orderId: String,
        lineId: String,
        returnType: String,
        quantity: Int,
        reason: String,
        unitKeys: List<String>? = null
    ): Result<OrderReturnResponse> = createOrderReturn(orderId, lineId, returnType, quantity, reason)

    suspend fun listOrderReturns(orderId: String): Result<List<OrderReturnResponse>> =
        Result.success(emptyList())
}

class DefaultCommerceRepository(
    private val apiService: CommerceApiService
) : CommerceRepository {

    override suspend fun getProductsPage(
        query: String?,
        category: String?,
        minPrice: Long?,
        maxPrice: Long?,
        inStock: Boolean?,
        page: Int,
        size: Int,
        sort: String?
    ): Result<PagedResult<ProductDto>> {
        return try {
            val response = apiService.getProducts(
                query = query,
                category = category,
                minPrice = minPrice,
                maxPrice = maxPrice,
                inStock = inStock,
                page = page,
                size = size,
                sort = sort
            )
            val pageData = response.body()?.data
            if (response.isSuccessful && pageData != null) {
                Result.success(pageData.toPagedResult())
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Failed to fetch products"))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProducts(
        query: String?,
        category: String?,
        minPrice: Long?,
        maxPrice: Long?,
        inStock: Boolean?,
        page: Int,
        size: Int,
        sort: String?
    ): Result<List<ProductDto>> = getProductsPage(
        query = query,
        category = category,
        minPrice = minPrice,
        maxPrice = maxPrice,
        inStock = inStock,
        page = page,
        size = size,
        sort = sort
    ).map { it.items }

    override suspend fun getFeaturedServices(): Result<List<ServiceOfferingItemDto>> {
        return try {
            val response = apiService.getFeaturedServices()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()?.data?.items ?: emptyList())
            } else {
                Result.failure(Exception("Failed to fetch featured services"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAffiliatedServices(
        merchantOrgId: String,
        category: String?
    ): Result<List<ServiceOfferingItemDto>> {
        return try {
            val response = apiService.getAffiliatedServices(
                merchantOrgId = merchantOrgId,
                category = category?.trim()?.takeIf { it.isNotEmpty() }
            )
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProductDetail(productId: String): Result<ProductDto> {
        return try {
            val response = apiService.getProductDetail(productId)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception("Product not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPartCompatibility(
        partProductId: String,
        deviceType: String,
        deviceBrand: String,
        deviceModel: String
    ): Result<PartCompatibilityResultDto> {
        return try {
            val response = apiService.getPartCompatibility(
                partProductId = partProductId,
                deviceType = deviceType,
                deviceBrand = deviceBrand,
                deviceModel = deviceModel
            )
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Không kiểm tra được tương thích linh kiện"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCapabilities(): Result<CommerceCapabilitiesResponse> {
        return try {
            val response = apiService.getCapabilities()
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.success(CommerceCapabilitiesResponse())
            }
        } catch (e: Exception) {
            Result.success(CommerceCapabilitiesResponse())
        }
    }

    override suspend fun createOrder(
        items: List<OrderLineRequest>,
        shippingAddress: String
    ): Result<OrderResponse> = createOrderWithAddress(items, shippingAddress, null)

    override suspend fun createOrderWithAddress(
        items: List<OrderLineRequest>,
        shippingAddress: String?,
        shippingAddressId: String?,
        installOfferingId: String?,
        serviceAddressId: String?,
        preferredInstallStart: String?,
        installProviderId: String?,
        installConsentAccepted: Boolean?,
        installConsentVersion: String?,
        idempotencyKey: String?,
        paymentMethod: String
    ): Result<OrderResponse> {
        return try {
            val response = apiService.createOrder(
                CreateOrderRequest(
                    items = items,
                    shippingAddress = shippingAddress,
                    shippingAddressId = shippingAddressId,
                    installOfferingId = installOfferingId,
                    serviceAddressId = serviceAddressId,
                    preferredInstallStart = preferredInstallStart,
                    installProviderId = installProviderId,
                    installConsentAccepted = installConsentAccepted,
                    installConsentVersion = installConsentVersion,
                    paymentMethod = paymentMethod
                ),
                idempotencyKey = idempotencyKey
            )
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Failed to create order"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listOrders(page: Int, size: Int): Result<List<OrderResponse>> {
        return try {
            val response = apiService.listOrders(page, size)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!.items)
            } else {
                Result.failure(Exception("Failed to list orders"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getOrder(orderId: String): Result<OrderResponse> {
        return try {
            val response = apiService.getOrder(orderId)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception("Order not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createPaymentAttempt(
        orderId: String,
        returnUrl: String
    ): Result<PaymentAttemptResponse> = createPaymentAttempt(orderId, returnUrl, null)

    override suspend fun createPaymentAttempt(
        orderId: String,
        returnUrl: String,
        idempotencyKey: String?
    ): Result<PaymentAttemptResponse> {
        return try {
            val response = apiService.createPaymentAttempt(
                orderId = orderId,
                request = CreatePaymentAttemptRequest(returnUrl),
                idempotencyKey = idempotencyKey
            )
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Failed to create payment attempt"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createOrderReturn(
        orderId: String,
        lineId: String,
        returnType: String,
        quantity: Int,
        reason: String
    ): Result<OrderReturnResponse> = createOrderReturnWithUnits(orderId, lineId, returnType, quantity, reason, null)

    override suspend fun createOrderReturnWithUnits(
        orderId: String,
        lineId: String,
        returnType: String,
        quantity: Int,
        reason: String,
        unitKeys: List<String>?
    ): Result<OrderReturnResponse> {
        return try {
            val response = apiService.createOrderReturn(
                orderId = orderId,
                lineId = lineId,
                request = CreateOrderReturnRequest(returnType, quantity, reason, unitKeys)
            )
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Failed to create return request"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun listOrderReturns(orderId: String): Result<List<OrderReturnResponse>> {
        return try {
            val response = apiService.listOrderReturns(orderId)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!.items)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun cancelOrder(orderId: String): Result<OrderResponse> {
        return try {
            val response = apiService.cancelOrder(orderId)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()!!.data!!)
            } else {
                Result.failure(Exception("Không thể hủy đơn hàng (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
