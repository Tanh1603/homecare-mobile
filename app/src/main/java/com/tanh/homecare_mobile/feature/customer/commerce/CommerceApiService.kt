package com.tanh.homecare_mobile.feature.customer.commerce

import com.tanh.homecare_mobile.core.network.ApiEnvelope
import com.tanh.homecare_mobile.core.network.PageResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface CommerceApiService {

    @GET("products")
    suspend fun getProducts(
        @Query("q") query: String? = null,
        @Query("category") category: String? = null,
        @Query("minPrice") minPrice: Long? = null,
        @Query("maxPrice") maxPrice: Long? = null,
        @Query("inStock") inStock: Boolean? = null,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20,
        @Query("sort") sort: String? = null
    ): Response<ApiEnvelope<PageResponse<ProductDto>>>

    @GET("products/{productId}")
    suspend fun getProductDetail(
        @Path("productId") productId: String
    ): Response<ApiEnvelope<ProductDto>>

    @GET("products/compatible")
    suspend fun getPartCompatibility(
        @Query("partProductId") partProductId: String,
        @Query("deviceType") deviceType: String,
        @Query("deviceBrand") deviceBrand: String,
        @Query("deviceModel") deviceModel: String
    ): Response<ApiEnvelope<PartCompatibilityResultDto>>

    @GET("services")
    suspend fun getFeaturedServices(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 6
    ): Response<ApiEnvelope<PageResponse<ServiceOfferingItemDto>>>

    @GET("services/affiliated")
    suspend fun getAffiliatedServices(
        @Query("merchantOrgId") merchantOrgId: String,
        @Query("category") category: String? = null
    ): Response<ApiEnvelope<List<ServiceOfferingItemDto>>>

    @GET("orders/capabilities")
    suspend fun getCapabilities(): Response<ApiEnvelope<CommerceCapabilitiesResponse>>

    @POST("orders")
    suspend fun createOrder(
        @Body request: CreateOrderRequest,
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<ApiEnvelope<OrderResponse>>

    @GET("orders")
    suspend fun listOrders(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<OrderResponse>>>

    @GET("orders/{orderId}")
    suspend fun getOrder(
        @Path("orderId") orderId: String
    ): Response<ApiEnvelope<OrderResponse>>

    @POST("orders/{orderId}/cancel")
    suspend fun cancelOrder(
        @Path("orderId") orderId: String
    ): Response<ApiEnvelope<OrderResponse>>

    @POST("orders/{orderId}/payment-attempts")
    suspend fun createPaymentAttempt(
        @Path("orderId") orderId: String,
        @Body request: CreatePaymentAttemptRequest = CreatePaymentAttemptRequest(),
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<ApiEnvelope<PaymentAttemptResponse>>

    @POST("orders/{orderId}/lines/{lineId}/returns")
    suspend fun createOrderReturn(
        @Path("orderId") orderId: String,
        @Path("lineId") lineId: String,
        @Body request: CreateOrderReturnRequest
    ): Response<ApiEnvelope<OrderReturnResponse>>

    @GET("orders/{orderId}/returns")
    suspend fun listOrderReturns(
        @Path("orderId") orderId: String,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20
    ): Response<ApiEnvelope<PageResponse<OrderReturnResponse>>>
}
