package com.tanh.homecare_mobile.feature.customer.home

import com.tanh.homecare_mobile.feature.customer.commerce.CommerceRepository
import com.tanh.homecare_mobile.feature.customer.commerce.PriceDto
import com.tanh.homecare_mobile.feature.customer.commerce.ProductDto
import com.tanh.homecare_mobile.feature.customer.commerce.ServiceOfferingItemDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.BookingRepository
import com.tanh.homecare_mobile.feature.customer.service_booking.CreateBookingRequest
import com.tanh.homecare_mobile.feature.customer.service_booking.ProviderDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceCategoryDto
import com.tanh.homecare_mobile.feature.customer.service_booking.ServiceOfferingDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SuperAppHomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeProducts = listOf(
        ProductDto(
            id = "prd-01",
            merchantId = "mch-01",
            merchantName = "Cửa hàng Điện lạnh Bách Khoa",
            name = "Tụ điều hòa Daikin 35uF",
            category = "AIR_CONDITIONER_PARTS",
            unit = "Cái",
            description = "Tụ đề chính hãng",
            imageUrl = null,
            price = PriceDto("185000", "VND"),
            availableQty = 15,
            inStock = true,
            ratingAvg = 4.9,
            productType = "MAJOR_PART",
            warrantyMonths = 12,
            returnWindowDays = 0
        ),
        ProductDto(
            id = "prd-02",
            merchantId = "mch-01",
            merchantName = "Cửa hàng Điện lạnh Bách Khoa",
            name = "Ốc vít siết ống đồng",
            category = "SUPPLY",
            unit = "Bộ",
            description = "Ốc vít phụ kiện nhỏ",
            imageUrl = null,
            price = PriceDto("25000", "VND"),
            availableQty = 50,
            inStock = true,
            ratingAvg = 4.8,
            productType = "SMALL_PART",
            warrantyMonths = 0,
            returnWindowDays = 7
        )
    )

    private val fakeServices = listOf(
        ServiceOfferingItemDto(
            id = "srv-01",
            providerId = "prv-01",
            providerName = "Điện Lạnh Siêu Tốc",
            name = "Vệ sinh & Bơm gas Máy lạnh",
            category = "AIR_CONDITIONER",
            referencePrice = 250000.0,
            estimatedDurationMinutes = 60
        )
    )

    private class FakeCommerceRepository(
        private val products: List<ProductDto>,
        private val services: List<ServiceOfferingItemDto>
    ) : CommerceRepository {
        override suspend fun getProducts(
            query: String?,
            category: String?,
            minPrice: Long?,
            maxPrice: Long?,
            inStock: Boolean?,
            page: Int,
            size: Int,
            sort: String?
        ): Result<List<ProductDto>> {
            var filtered = products
            if (!category.isNullOrBlank()) {
                filtered = filtered.filter { it.category == category }
            }
            if (!query.isNullOrBlank()) {
                filtered = filtered.filter { it.name.contains(query, ignoreCase = true) }
            }
            return Result.success(filtered)
        }

        override suspend fun getFeaturedServices(): Result<List<ServiceOfferingItemDto>> {
            return Result.success(services)
        }

        override suspend fun getProductDetail(productId: String): Result<ProductDto> {
            val item = products.find { it.id == productId }
            return if (item != null) Result.success(item) else Result.failure(Exception("Not found"))
        }

        override suspend fun createOrder(
            items: List<com.tanh.homecare_mobile.feature.customer.commerce.OrderLineRequest>,
            shippingAddress: String
        ): Result<com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse> =
            Result.failure(NotImplementedError())

        override suspend fun listOrders(
            page: Int,
            size: Int
        ): Result<List<com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse>> =
            Result.success(emptyList())

        override suspend fun getOrder(
            orderId: String
        ): Result<com.tanh.homecare_mobile.feature.customer.commerce.OrderResponse> =
            Result.failure(NotImplementedError())

        override suspend fun createPaymentAttempt(
            orderId: String,
            returnUrl: String
        ): Result<com.tanh.homecare_mobile.feature.customer.commerce.PaymentAttemptResponse> =
            Result.failure(NotImplementedError())

        override suspend fun createOrderReturn(
            orderId: String,
            lineId: String,
            returnType: String,
            quantity: Int,
            reason: String
        ): Result<com.tanh.homecare_mobile.feature.customer.commerce.OrderReturnResponse> =
            Result.failure(NotImplementedError())
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsFeedImmediatelyOnLaunch() = runTest {
        val repo = FakeCommerceRepository(fakeProducts, fakeServices)
        val viewModel = SuperAppHomeViewModel(repo)

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.products.size)
        assertEquals(1, state.featuredServices.size)
        assertEquals("Tụ điều hòa Daikin 35uF", state.products[0].name)
        assertTrue(state.products[0].hasWarranty)
        assertEquals(12, state.products[0].warrantyMonths)
        assertTrue(state.products[1].isReturnable)
        assertEquals(7, state.products[1].returnWindowDays)
    }

    @Test
    fun filterByCategoryUpdatesProductList() = runTest {
        val repo = FakeCommerceRepository(fakeProducts, fakeServices)
        val viewModel = SuperAppHomeViewModel(repo)
        advanceUntilIdle()

        viewModel.selectCategory("AIR_CONDITIONER_PARTS")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.products.size)
        assertEquals("AIR_CONDITIONER_PARTS", state.products[0].category)
    }

    @Test
    fun loadsActiveBookingsAndExcludesTerminalBookings() = runTest {
        val commerceRepo = FakeCommerceRepository(fakeProducts, fakeServices)
        val bookingRepo = object : BookingRepository {
            override suspend fun listServices(category: String?): Result<List<ServiceOfferingDto>> =
                Result.success(emptyList())
            override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(UnsupportedOperationException())
            override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(UnsupportedOperationException())
            override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(UnsupportedOperationException())
            override suspend fun listBookings(status: String?): Result<List<BookingDto>> = Result.success(
                listOf(
                    BookingDto(
                        id = "bk-active",
                        serviceId = "srv-01",
                        serviceName = "Vệ sinh máy lạnh",
                        address = "12 Nguyễn Trãi",
                        status = "IN_PROGRESS"
                    ),
                    BookingDto(
                        id = "bk-done",
                        serviceId = "srv-01",
                        serviceName = "Sửa máy giặt",
                        address = "12 Nguyễn Trãi",
                        status = "COMPLETED"
                    )
                )
            )
        }

        val viewModel = SuperAppHomeViewModel(commerceRepo, bookingRepo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.activeBookings.size)
        assertEquals("bk-active", state.activeBookings.first().id)
        assertEquals(null, state.activeBookingsError)
    }

    @Test
    fun sortActiveBookingsPrioritizesActionNeededAndNearestSchedule() {
        val later = BookingDto(
            id = "bk-later",
            serviceId = "srv-01",
            address = "A",
            status = "ASSIGNED",
            preferredStart = "2026-12-10T14:00:00Z"
        )
        val nearest = BookingDto(
            id = "bk-nearest",
            serviceId = "srv-01",
            address = "B",
            status = "ASSIGNED",
            preferredStart = "2026-12-10T09:00:00Z"
        )
        val pendingAcceptance = BookingDto(
            id = "bk-accept",
            serviceId = "srv-01",
            address = "C",
            status = "COMPLETED_PENDING_ACCEPTANCE",
            preferredStart = "2026-12-11T09:00:00Z"
        )

        val sorted = sortActiveBookingsForHome(listOf(later, nearest, pendingAcceptance))
        assertEquals(listOf("bk-accept", "bk-nearest", "bk-later"), sorted.map { it.id })
    }

    @Test
    fun activeBookingsErrorIsExposedDistinctFromEmptyList() = runTest {
        val commerceRepo = FakeCommerceRepository(fakeProducts, fakeServices)
        val failingBookingRepo = object : BookingRepository {
            override suspend fun listServices(category: String?): Result<List<ServiceOfferingDto>> =
                Result.success(emptyList())
            override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(UnsupportedOperationException())
            override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(UnsupportedOperationException())
            override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(UnsupportedOperationException())
            override suspend fun listBookings(status: String?): Result<List<BookingDto>> =
                Result.failure(IllegalStateException("Network error"))
        }

        val viewModel = SuperAppHomeViewModel(commerceRepo, failingBookingRepo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.activeBookings.isEmpty())
        assertEquals("Network error", state.activeBookingsError)
    }

    @Test
    fun serviceOfferingItemDtoPreservesThumbnailAndQuoteLabel() {
        val quoteService = ServiceOfferingItemDto(
            id = "srv-q",
            providerId = "prv-1",
            name = "Sửa bo mạch",
            category = "AC_REPAIR_INSTALL",
            thumbnailUrl = "/media/thumb.jpg",
            priceType = "QUOTE_REQUIRED",
            basePrice = 0L
        )
        assertEquals("/media/thumb.jpg", quoteService.thumbnailUrl)
        assertTrue(quoteService.isQuoteRequired)
        assertEquals("Khảo sát báo giá", quoteService.formattedPrice)
    }

    @Test
    fun loadsActiveServiceCategoriesSortedByDisplayOrder() = runTest {
        val commerceRepo = FakeCommerceRepository(fakeProducts, fakeServices)
        val categoryBookingRepo = object : BookingRepository {
            override suspend fun listServiceCategories(): Result<List<ServiceCategoryDto>> = Result.success(
                listOf(
                    ServiceCategoryDto(id = "2", code = "WASHER", name = "Máy giặt", displayOrder = 2, active = true),
                    ServiceCategoryDto(id = "3", code = "INACTIVE", name = "Ẩn", displayOrder = 0, active = false),
                    ServiceCategoryDto(id = "1", code = "AC", name = "Máy lạnh", displayOrder = 1, active = true)
                )
            )
            override suspend fun listServices(category: String?) = Result.success(emptyList<ServiceOfferingDto>())
            override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(UnsupportedOperationException())
            override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(UnsupportedOperationException())
            override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(UnsupportedOperationException())
            override suspend fun listBookings(status: String?) = Result.success(emptyList<BookingDto>())
        }

        val viewModel = SuperAppHomeViewModel(commerceRepo, categoryBookingRepo)
        advanceUntilIdle()

        assertEquals(listOf("AC", "WASHER"), viewModel.uiState.value.serviceCategories.map { it.code })
    }
}
