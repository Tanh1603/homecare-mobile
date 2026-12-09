package com.tanh.homecare_mobile.feature.customer.service_booking

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.security.MessageDigest

private const val RECENT_SEARCH_STORE_NAME = "recent_service_searches"
private const val MAX_RECENT_QUERIES = 10

private val Context.recentServiceSearchDataStore: DataStore<Preferences> by preferencesDataStore(
    name = RECENT_SEARCH_STORE_NAME
)

class RecentServiceSearchStore(
    private val dataStore: DataStore<Preferences>
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun observe(subject: String): Flow<List<String>> {
        val key = keyForSubject(subject)
        return dataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .map { prefs -> decodeQueries(prefs[key]) }
    }

    suspend fun record(subject: String, query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        val key = keyForSubject(subject)
        runCatching {
            dataStore.edit { prefs ->
                val current = decodeQueries(prefs[key])
                val updated = listOf(normalized) +
                    current.filterNot { it.equals(normalized, ignoreCase = true) }
                prefs[key] = json.encodeToString(updated.take(MAX_RECENT_QUERIES))
            }
        }
    }

    suspend fun remove(subject: String, query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        val key = keyForSubject(subject)
        runCatching {
            dataStore.edit { prefs ->
                val updated = decodeQueries(prefs[key])
                    .filterNot { it.equals(normalized, ignoreCase = true) }
                if (updated.isEmpty()) {
                    prefs.remove(key)
                } else {
                    prefs[key] = json.encodeToString(updated)
                }
            }
        }
    }

    suspend fun clear(subject: String) {
        val key = keyForSubject(subject)
        runCatching {
            dataStore.edit { prefs -> prefs.remove(key) }
        }
    }

    private fun decodeQueries(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private fun keyForSubject(subject: String): Preferences.Key<String> {
        val clean = subject.trim().ifEmpty { "guest" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(clean.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return stringPreferencesKey("recent_queries_$digest")
    }

    companion object {
        fun fromContext(context: Context): RecentServiceSearchStore =
            RecentServiceSearchStore(context.applicationContext.recentServiceSearchDataStore)
    }
}
