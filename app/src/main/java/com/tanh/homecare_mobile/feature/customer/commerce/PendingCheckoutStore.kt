package com.tanh.homecare_mobile.feature.customer.commerce

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.util.UUID

private const val PENDING_CHECKOUT_STORE_NAME = "pending_commerce_checkout"

private val Context.pendingCheckoutDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PENDING_CHECKOUT_STORE_NAME
)

interface PendingCheckoutStore {
    suspend fun getOrCreateOrderKey(accountScope: String, fingerprint: String): String
    suspend fun clearPendingOrder(accountScope: String)
    suspend fun getOrCreatePaymentKey(
        accountScope: String,
        orderId: String,
        forceNewAttempt: Boolean = false
    ): String
    suspend fun clearPendingPayment(accountScope: String, orderId: String)
    suspend fun clearAccount(accountScope: String)
}

class InMemoryPendingCheckoutStore : PendingCheckoutStore {
    private val mutex = Mutex()
    private val orderEntries = mutableMapOf<String, Pair<String, String>>()
    private val paymentKeys = mutableMapOf<Pair<String, String>, String>()

    override suspend fun getOrCreateOrderKey(accountScope: String, fingerprint: String): String =
        mutex.withLock {
            val normalizedScope = normalizeScope(accountScope)
            val existing = orderEntries[normalizedScope]
            if (existing != null && existing.first == fingerprint) {
                return@withLock existing.second
            }
            UUID.randomUUID().toString().also { key ->
                orderEntries[normalizedScope] = fingerprint to key
            }
        }

    override suspend fun clearPendingOrder(accountScope: String) {
        mutex.withLock {
            orderEntries.remove(normalizeScope(accountScope))
        }
    }

    override suspend fun getOrCreatePaymentKey(
        accountScope: String,
        orderId: String,
        forceNewAttempt: Boolean
    ): String = mutex.withLock {
        val mapKey = normalizeScope(accountScope) to orderId
        val existing = paymentKeys[mapKey]
        if (!forceNewAttempt && existing != null) {
            return@withLock existing
        }
        "pay-$orderId-${UUID.randomUUID()}".also { key ->
            paymentKeys[mapKey] = key
        }
    }

    override suspend fun clearPendingPayment(accountScope: String, orderId: String) {
        mutex.withLock {
            paymentKeys.remove(normalizeScope(accountScope) to orderId)
        }
    }

    override suspend fun clearAccount(accountScope: String) {
        mutex.withLock {
            val normalizedScope = normalizeScope(accountScope)
            orderEntries.remove(normalizedScope)
            paymentKeys.keys.removeAll { it.first == normalizedScope }
        }
    }
}

class DataStorePendingCheckoutStore(
    private val dataStore: DataStore<Preferences>
) : PendingCheckoutStore {

    private fun scopeDigest(accountScope: String): String {
        val clean = normalizeScope(accountScope)
        return MessageDigest.getInstance("SHA-256")
            .digest(clean.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun orderFingerprintPref(scopeHash: String) =
        stringPreferencesKey("pending_order_fp_$scopeHash")

    private fun orderKeyPref(scopeHash: String) =
        stringPreferencesKey("pending_order_key_$scopeHash")

    private fun paymentKeyPrefix(scopeHash: String) = "pending_pay_${scopeHash}_"

    private fun paymentKeyPref(scopeHash: String, orderId: String) =
        stringPreferencesKey("${paymentKeyPrefix(scopeHash)}$orderId")

    override suspend fun getOrCreateOrderKey(accountScope: String, fingerprint: String): String {
        val scopeHash = scopeDigest(accountScope)
        val fpKey = orderFingerprintPref(scopeHash)
        val idempKey = orderKeyPref(scopeHash)
        var resolvedKey = ""
        // Atomic read-modify-write inside DataStore.edit; persistence exceptions propagate (fail closed).
        dataStore.edit { mutable ->
            val storedFingerprint = mutable[fpKey]
            val storedKey = mutable[idempKey]
            if (storedFingerprint == fingerprint && !storedKey.isNullOrBlank()) {
                resolvedKey = storedKey
            } else {
                val created = UUID.randomUUID().toString()
                mutable[fpKey] = fingerprint
                mutable[idempKey] = created
                resolvedKey = created
            }
        }
        return resolvedKey
    }

    override suspend fun clearPendingOrder(accountScope: String) {
        val scopeHash = scopeDigest(accountScope)
        dataStore.edit { mutable ->
            mutable.remove(orderFingerprintPref(scopeHash))
            mutable.remove(orderKeyPref(scopeHash))
        }
    }

    override suspend fun getOrCreatePaymentKey(
        accountScope: String,
        orderId: String,
        forceNewAttempt: Boolean
    ): String {
        val scopeHash = scopeDigest(accountScope)
        val prefKey = paymentKeyPref(scopeHash, orderId)
        var resolvedKey = ""
        // Atomic read-modify-write inside DataStore.edit; persistence exceptions propagate (fail closed).
        dataStore.edit { mutable ->
            val stored = mutable[prefKey]
            if (!forceNewAttempt && !stored.isNullOrBlank()) {
                resolvedKey = stored
            } else {
                val created = "pay-$orderId-${UUID.randomUUID()}"
                mutable[prefKey] = created
                resolvedKey = created
            }
        }
        return resolvedKey
    }

    override suspend fun clearPendingPayment(accountScope: String, orderId: String) {
        val scopeHash = scopeDigest(accountScope)
        dataStore.edit { mutable ->
            mutable.remove(paymentKeyPref(scopeHash, orderId))
        }
    }

    override suspend fun clearAccount(accountScope: String) {
        val scopeHash = scopeDigest(accountScope)
        val fpKey = orderFingerprintPref(scopeHash)
        val idempKey = orderKeyPref(scopeHash)
        val payPrefix = paymentKeyPrefix(scopeHash)
        dataStore.edit { mutable ->
            mutable.remove(fpKey)
            mutable.remove(idempKey)
            val keysToRemove = mutable.asMap().keys.filter { it.name.startsWith(payPrefix) }
            keysToRemove.forEach { mutable.remove(it) }
        }
    }

    companion object {
        fun fromContext(context: Context): DataStorePendingCheckoutStore =
            DataStorePendingCheckoutStore(context.applicationContext.pendingCheckoutDataStore)
    }
}

private fun normalizeScope(accountScope: String): String =
    accountScope.trim().ifEmpty { "guest" }
