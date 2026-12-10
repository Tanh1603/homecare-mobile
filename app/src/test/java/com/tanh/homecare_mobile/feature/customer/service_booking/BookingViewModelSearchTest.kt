package com.tanh.homecare_mobile.feature.customer.service_booking

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
class BookingViewModelSearchTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rapidSearchQueriesCancelStaleRequestAndLoadDynamicCategoryFieldsAndPages() = runTest {
        val slowFirst = CompletableDeferred<Result<CatalogPageResult>>()
        val fastSecond = CompletableDeferred<Result<CatalogPageResult>>()
        var callCount = 0

        val repo = object : BookingRepository {
            override suspend fun listServices(category: String?): Result<List<ServiceOfferingDto>> =
                Result.success(emptyList())

            override suspend fun listServiceCategories(): Result<List<ServiceCategoryDto>> =
                Result.success(listOf(ServiceCategoryDto(id = "c1", code = "AC_CLEANING_MAINTENANCE", name = "Vệ sinh AC")))

            override suspend fun listCategoryFields(categoryCode: String): Result<List<ServiceCategoryFieldDto>> =
                Result.success(
                    listOf(
                        ServiceCategoryFieldDto(
                            id = "f1",
                            code = "capacity_btu",
                            label = "Công suất tối đa",
                            fieldType = "NUMBER",
                            filterable = true,
                            active = true,
                            unit = "BTU"
                        )
                    )
                )

            override suspend fun searchServices(filter: CatalogSearchFilter): Result<CatalogPageResult> {
                callCount++
                return when (filter.q) {
                    "stale" -> slowFirst.await()
                    "fresh" -> fastSecond.await()
                    else -> if (filter.page == 2) {
                        Result.success(
                            CatalogPageResult(
                                items = listOf(ServiceOfferingDto("s-2", "p-1", "Partner", "Page 2 Item", "AC_CLEANING_MAINTENANCE", basePrice = 300_000L)),
                                totalElements = 2L,
                                hasMore = false
                            )
                        )
                    } else {
                        Result.success(
                            CatalogPageResult(
                                items = listOf(ServiceOfferingDto("s-1", "p-1", "Partner", "Page 1 Item", "AC_CLEANING_MAINTENANCE", basePrice = 200_000L)),
                                totalElements = 2L,
                                hasMore = true
                            )
                        )
                    }
                }
            }

            override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(UnsupportedOperationException())
            override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(UnsupportedOperationException())
            override suspend fun listBookings(status: String?) = Result.success(emptyList<BookingDto>())
            override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(UnsupportedOperationException())
        }

        val vm = BookingViewModel(repo)
        advanceUntilIdle()
        assertEquals(1, vm.catalogState.value.services.size)
        assertTrue(vm.catalogState.value.hasMore)

        // Load next page appends Page 2
        vm.loadNextPage()
        advanceUntilIdle()
        assertEquals(listOf("s-1", "s-2"), vm.catalogState.value.services.map { it.id })
        assertFalse(vm.catalogState.value.hasMore)

        // Switching category loads filterable dynamic fields
        vm.loadServices("AC_CLEANING_MAINTENANCE")
        advanceUntilIdle()
        assertEquals(listOf("capacity_btu"), vm.catalogState.value.categoryFields.map { it.code })

        // First query stays suspended; second query supersedes it cleanly
        vm.updateSearchQuery("stale", debounced = false)
        advanceTimeBy(10)
        vm.updateSearchQuery("fresh", debounced = false)
        fastSecond.complete(
            Result.success(
                CatalogPageResult(
                    items = listOf(ServiceOfferingDto("s-fresh", "p-1", "Partner", "Fresh Result", "AC_CLEANING_MAINTENANCE", basePrice = 250_000L)),
                    totalElements = 1L,
                    hasMore = false
                )
            )
        )
        advanceUntilIdle()
        assertEquals(listOf("s-fresh"), vm.catalogState.value.services.map { it.id })

        // Completing stale deferred late MUST NOT overwrite fresh result
        slowFirst.complete(
            Result.success(
                CatalogPageResult(
                    items = listOf(ServiceOfferingDto("s-stale", "p-1", "Partner", "Stale Result", "AC_CLEANING_MAINTENANCE", basePrice = 100_000L)),
                    totalElements = 1L,
                    hasMore = false
                )
            )
        )
        advanceUntilIdle()
        assertEquals(listOf("s-fresh"), vm.catalogState.value.services.map { it.id })
        assertTrue(callCount >= 3)
    }

    @Test
    fun scopedSearchViewModelIsolatesStateAndSupportsDeferredInitialLoad() = runTest {
        var searchCalls = 0
        val repo = object : BookingRepository {
            override suspend fun listServices(category: String?) = Result.success(emptyList<ServiceOfferingDto>())
            override suspend fun listServiceCategories() = Result.success(
                listOf(ServiceCategoryDto(id = "c1", code = "AC", name = "Điều hòa"))
            )
            override suspend fun listCategoryFields(categoryCode: String) = Result.success(emptyList<ServiceCategoryFieldDto>())
            override suspend fun searchServices(filter: CatalogSearchFilter): Result<CatalogPageResult> {
                searchCalls++
                return Result.success(
                    CatalogPageResult(
                        items = listOf(
                            ServiceOfferingDto("s-${filter.q ?: "all"}", "p-1", "Partner", filter.q ?: "All", "AC")
                        ),
                        totalElements = 1L,
                        hasMore = false
                    )
                )
            }
            override suspend fun getProvider(providerId: String) = Result.failure<ProviderDto>(UnsupportedOperationException())
            override suspend fun createBooking(request: CreateBookingRequest) = Result.failure<BookingDto>(UnsupportedOperationException())
            override suspend fun listBookings(status: String?) = Result.success(emptyList<BookingDto>())
            override suspend fun getBooking(bookingId: String) = Result.failure<BookingDto>(UnsupportedOperationException())
        }

        val tabVm = BookingViewModel(repo)
        val searchVm = BookingViewModel(repo, loadInitialServices = false)
        advanceUntilIdle()

        assertEquals(1, searchCalls)
        assertEquals(1, tabVm.catalogState.value.services.size)
        assertTrue(searchVm.catalogState.value.services.isEmpty())
        assertEquals(1, searchVm.catalogState.value.categories.size)

        searchVm.updateSearchQuery("vệ sinh", debounced = false)
        advanceUntilIdle()

        assertEquals("vệ sinh", searchVm.catalogState.value.searchQuery)
        assertEquals("", tabVm.catalogState.value.searchQuery)
        assertEquals(2, searchCalls)

        searchVm.clearSearchToSuggestions()
        advanceUntilIdle()
        assertEquals("", searchVm.catalogState.value.searchQuery)
        assertTrue(searchVm.catalogState.value.services.isEmpty())
        assertEquals(2, searchCalls)
    }
}
