package com.tanh.homecare_mobile

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.tanh.homecare_mobile.core.media.MediaUploadApiService
import com.tanh.homecare_mobile.core.media.MediaUploadRepository
import com.tanh.homecare_mobile.feature.customer.household.UserAddressDto
import okhttp3.OkHttpClient
import java.lang.reflect.Proxy
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingCreateAutoDispatchScreen
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingViewModel
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateServiceRequestInput
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceRequestDto
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class QuoteRequestUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun quoteOfferingDisplaysFeeAndOpensSentRequest() {
        val repo = QuoteRepository()
        var openedRequest: String? = null
        compose.setContent {
            MaterialTheme {
                Modifier.BookingCreateAutoDispatchScreen(
                    serviceId = repo.offering.id,
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel { BookingViewModel(repo) },
                    onBackClick = {},
                    onBookingCreated = { error("Expected a service request") },
                    onQuoteRequestSent = { openedRequest = it },
                    mediaUploadRepository = MediaUploadRepository(
                        apiService = Proxy.newProxyInstance(
                            MediaUploadApiService::class.java.classLoader,
                            arrayOf(MediaUploadApiService::class.java)
                        ) { _, _, _ -> error("Unexpected media upload") } as MediaUploadApiService,
                        directUploadClient = OkHttpClient()
                    ),
                    savedAddresses = listOf(
                        UserAddressDto("address-1", "Nhà", "Khách", "0900000000", "123",
                            "001", "Phường A", "01", "Hà Nội", "123, Phường A, Hà Nội")
                    )
                )
            }
        }

        compose.onNodeWithText("Sáng mai · 08:00–12:00").performScrollTo().performClick()
        compose.onNodeWithText("Phí khảo sát: 150.000 ₫").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Gửi yêu cầu báo giá").performScrollTo().performClick()

        compose.runOnIdle {
            assertEquals("request-1", openedRequest)
            assertEquals(repo.offering.providerId, repo.request?.preferredProviderId)
            assertEquals("address-1", repo.request?.serviceAddressId)
        }
    }

    private class QuoteRepository : BookingRepository {
        val offering = ServiceOfferingDto(
            id = "357efa74-b6b9-4f83-bd15-4a29be663d4b",
            providerId = "65a7265f-6130-4009-9426-35ff6368272e",
            providerName = "Đơn vị sửa chữa",
            name = "Kiểm tra máy lạnh",
            category = "AIR_CONDITIONER",
            priceType = "QUOTE_REQUIRED",
            inspectionFee = 150000L,
            inspectionFeePolicy = "CREDIT_FULL"
        )
        var request: CreateServiceRequestInput? = null

        override suspend fun listServices(category: String?) = Result.success(listOf(offering))
        override suspend fun createServiceRequest(
            request: CreateServiceRequestInput,
            idempotencyKey: String
        ): Result<ServiceRequestDto> {
            this.request = request
            return Result.success(ServiceRequestDto("request-1", "PAID_REPAIR", request.serviceCategory,
                status = "AWAITING_PROVIDER"))
        }

        override suspend fun getProvider(providerId: String): Nothing = error("Unexpected provider lookup")
        override suspend fun createBooking(request: CreateBookingRequest): Nothing = error("Unexpected booking")
        override suspend fun listBookings(status: String?): Nothing = error("Unexpected booking list")
        override suspend fun getBooking(bookingId: String): Nothing = error("Unexpected booking lookup")
    }
}
