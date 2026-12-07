package com.tanh.homecare_mobile

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.tanh.homecare_mobile.feature.customer.activity.OrderReturnRequestScreen
import com.tanh.homecare_mobile.feature.customer.commerce.CartCheckoutScreen
import com.tanh.homecare_mobile.feature.customer.commerce.CartManager
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceCheckoutViewModel
import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.OrderLineRequest
import com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse
import com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse
import com.tanh.homecare_mobile.feature.customer.commerce.PaymentAttemptResponse
import com.tanh.homecare_mobile.feature.customer.commerce.PriceDto
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.ui.components.LocalNetworkAvailable
import org.junit.Rule
import org.junit.Test

class CommerceCartCheckoutComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeOfflineCommerceRepository : CommerceRepository {
        override suspend fun getProducts(
            query: String?,
            category: String?,
            minPrice: Long?,
            maxPrice: Long?,
            inStock: Boolean?,
            page: Int,
            size: Int,
            sort: String?
        ): Result<List<ProductDto>> = Result.success(emptyList())

        override suspend fun getFeaturedServices(): Result<List<ServiceOfferingItemDto>> =
            Result.success(emptyList())

        override suspend fun getProductDetail(productId: String): Result<ProductDto> =
            Result.failure(UnsupportedOperationException("Offline test"))

        override suspend fun createOrder(
            items: List<OrderLineRequest>,
            shippingAddress: String
        ): Result<OrderResponse> = Result.failure(UnsupportedOperationException("Offline test"))

        override suspend fun listOrders(page: Int, size: Int): Result<List<OrderResponse>> =
            Result.success(emptyList())

        override suspend fun getOrder(orderId: String): Result<OrderResponse> =
            Result.failure(UnsupportedOperationException("Offline test"))

        override suspend fun createPaymentAttempt(
            orderId: String,
            returnUrl: String
        ): Result<PaymentAttemptResponse> = Result.failure(UnsupportedOperationException("Offline test"))

        override suspend fun createOrderReturn(
            orderId: String,
            lineId: String,
            returnType: String,
            quantity: Int,
            reason: String
        ): Result<OrderReturnResponse> = Result.failure(UnsupportedOperationException("Offline test"))
    }

    @Test
    fun sameSkuSplitByDeviceRequiresPerLineUnknownCompatAck() {
        val cartManager = CartManager()
        val partProduct = ProductDto(
            id = "prd-part-1",
            merchantId = "mch-1",
            merchantName = "Dien Lanh Test",
            name = "Tu dien Daikin 35uF",
            category = "PARTS",
            price = PriceDto("185000", "VND"),
            availableQty = 10,
            inStock = true
        )
        cartManager.addProduct(
            product = partProduct,
            quantity = 1,
            targetDeviceId = "device-a1111111",
            compatibilityStatus = "UNKNOWN"
        )
        cartManager.addProduct(
            product = partProduct,
            quantity = 1,
            targetDeviceId = "device-b2222222",
            compatibilityStatus = "UNKNOWN"
        )
        val viewModel = CommerceCheckoutViewModel(cartManager, FakeOfflineCommerceRepository())

        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalNetworkAvailable provides true) {
                    CartCheckoutScreen(
                        viewModel = viewModel,
                        onBackClick = {},
                        onPaymentResult = { _, _ -> }
                    )
                }
            }
        }

        composeRule.onNode(hasText("Thiết bị gắn kết: #device-a (UNKNOWN)")).assertIsDisplayed()
        composeRule.onNode(hasText("Thiết bị gắn kết: #device-b (UNKNOWN)")).assertIsDisplayed()

        val payButton = composeRule.onNode(hasText("Đặt hàng & Thanh toán VNPAY"))
        payButton.assertIsNotEnabled()

        val ackDeviceA = composeRule.onNode(
            isToggleable() and hasAnySibling(
                hasText("Xác nhận chấp nhận rủi ro tương thích cho thiết bị #device-a.")
            )
        )
        ackDeviceA.performScrollTo().performClick()
        payButton.assertIsNotEnabled()

        val ackDeviceB = composeRule.onNode(
            isToggleable() and hasAnySibling(
                hasText("Xác nhận chấp nhận rủi ro tương thích cho thiết bị #device-b.")
            )
        )
        ackDeviceB.performScrollTo().performClick()
        payButton.assertIsEnabled()
    }

    @Test
    fun installableProductShowsTotalWithInstallFeeAndRequiresConsent() {
        val cartManager = CartManager()
        val acUnit = ProductDto(
            id = "prd-ac-1",
            merchantId = "mch-1",
            merchantName = "Dien Lanh Test",
            name = "May lanh Inverter",
            category = "AIR_CONDITIONER",
            price = PriceDto("370000", "VND"),
            availableQty = 5,
            inStock = true,
            installable = true
        )
        val offering = ServiceOfferingItemDto(
            id = "svc-install-1",
            providerId = "prv-install-1",
            providerName = "Doi Lap Dat Chuan",
            name = "Lap dat dieu hoa tieu chuan",
            category = "INSTALLATION",
            basePrice = 150000L
        )
        cartManager.addProduct(acUnit, quantity = 1)
        val viewModel = CommerceCheckoutViewModel(cartManager, FakeOfflineCommerceRepository())

        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalNetworkAvailable provides true) {
                    CartCheckoutScreen(
                        viewModel = viewModel,
                        onBackClick = {},
                        onPaymentResult = { _, _ -> },
                        installationOfferingId = offering.id,
                        installationOffering = offering
                    )
                }
            }
        }

        composeRule.onNode(hasText("Sản phẩm: 370.000 ₫ + Lắp đặt: 150.000 ₫")).assertIsDisplayed()
        composeRule.onNode(hasText("520.000 ₫")).assertIsDisplayed()

        val payButton = composeRule.onNode(hasText("Đặt hàng & Thanh toán VNPAY"))
        payButton.assertIsNotEnabled()

        val consentCheckbox = composeRule.onNode(
            isToggleable() and isOff() and hasAnySibling(
                hasText("Tôi đồng ý để Doi Lap Dat Chuan thực hiện lắp đặt", substring = true)
            )
        )
        consentCheckbox.performScrollTo().performClick()
        payButton.assertIsEnabled()
    }

    @Test
    fun returnRequestScreenShowsErrorAndBlocksSubmissionWhenOrderLoadFails() {
        composeRule.setContent {
            MaterialTheme {
                OrderReturnRequestScreen(
                    orderId = "ord-err-1",
                    lineId = "line-err-1",
                    commerceRepository = FakeOfflineCommerceRepository(),
                    onBackClick = {},
                    onReturnSubmitted = {}
                )
            }
        }

        composeRule.onNode(hasText("Offline test", substring = true)).assertIsDisplayed()
        composeRule.onNode(hasText("Thử lại", substring = true)).assertIsDisplayed()
        composeRule.onNode(hasText("Gửi yêu cầu đổi trả")).assertDoesNotExist()
    }
}
