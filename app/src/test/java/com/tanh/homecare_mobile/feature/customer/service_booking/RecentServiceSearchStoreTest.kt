package com.tanh.homecare_mobile.feature.customer.service_booking

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class RecentServiceSearchStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createStore(): RecentServiceSearchStore {
        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { tempFolder.newFile("recent_search_${System.nanoTime()}.preferences_pb") }
        )
        return RecentServiceSearchStore(dataStore)
    }

    @Test
    fun recordDeduplicatesPreservesAccentsCapsAtTenAndIsolatesAccounts() = runTest {
        val store = createStore()

        store.record("sub-a", "   ")
        assertTrue(store.observe("sub-a").first().isEmpty())

        store.record("sub-a", "  Vệ sinh máy lạnh  ")
        store.record("sub-a", "Sửa máy giặt")
        store.record("sub-a", "vệ sinh máy lạnh")

        assertEquals(
            listOf("vệ sinh máy lạnh", "Sửa máy giặt"),
            store.observe("sub-a").first()
        )
        assertTrue(store.observe("sub-b").first().isEmpty())

        for (i in 1..12) {
            store.record("sub-a", "Dịch vụ $i")
        }
        val listA = store.observe("sub-a").first()
        assertEquals(10, listA.size)
        assertEquals("Dịch vụ 12", listA.first())

        store.remove("sub-a", "Dịch vụ 12")
        assertEquals("Dịch vụ 11", store.observe("sub-a").first().first())

        store.clear("sub-a")
        assertTrue(store.observe("sub-a").first().isEmpty())
    }
}
