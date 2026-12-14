package com.tanh.homecare_mobile.feature.customer.commerce

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.UUID

private const val PENDING_CHECKOUT_STORE_NAME = "pending_commerce_checkout"

private val Context.pendingCheckoutDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PENDING_CHECKOUT_STORE_NAME
)

interface PendingCheckoutStore {
    suspend fun getOrCreateOrderKey(fingerprint: String): String
    suspend fun clearPendingOrder()
    suspend fun getOrCreatePaymentKey(orderId: String, forceNewAttempt: Boolean = false): String
    suspend fun clearPendingPayment(orderId: String)
}

class InMemoryPendingCheckoutStore : PendingCheckoutStore {
    private var orderFingerprint: String? = null
    private var orderKey: String? = null
    private val paymentKeys = mutableMapOf<String, String>()

    override suspend fun getOrCreateOrderKey(fingerprint: String): String {
        if (orderFingerprint == fingerprint && orderKey != null) {
            return orderKey!!
        }
        return UUID.randomUUID().toString().also {
            orderFingerprint = fingerprint
            orderKey = it
        }
    }

    override suspend fun clearPendingOrder() {
        orderFingerprint = null
        orderKey = null
    }

    override suspend fun getOrCreatePaymentKey(orderId: String, forceNewAttempt: Boolean): String {
        val existing = paymentKeys[orderId]
        if (!forceNewAttempt && existing != null) {
            return existing
        }
        return "pay-$orderId-${UUID.randomUUID()}".also {
            paymentKeys[orderId] = it
        }
    }

    override suspend fun clearPendingPayment(orderId: String) {
        paymentKeys.remove(orderId)
    }
}

class DataStorePendingCheckoutStore(
    private val dataStore: DataStore<Preferences>
) : PendingCheckoutStore {

    private val orderFingerprintPref = stringPreferencesKey("pending_order_fingerprint")
    private val orderKeyPref = stringPreferencesKey("pending_order_idempotency_key")

    private fun paymentKeyPref(orderId: String) = stringPreferencesKey("pending_payment_key_$orderId")

    override suspend fun getOrCreateOrderKey(fingerprint: String): String {
        val prefs = dataStore.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .first()
        val storedFingerprint = prefs[orderFingerprintPref]
        val storedKey = prefs[orderKeyPref]
        if (storedFingerprint == fingerprint && !storedKey.isNullOrBlank()) {
            return storedKey
        }
        val newKey = UUID.randomUUID().toString()
        runCatching {
            dataStore.edit { mutable ->
                mutable[orderFingerprintPref] = fingerprint
                mutable[orderKeyPref] = newKey
            }
        }
        return newKey
    }

    override suspend fun clearPendingOrder() {
        runCatching {
            dataStore.edit { mutable ->
                mutable.remove(orderFingerprintPref)
                mutable.remove(orderKeyPref)
            }
        }
    }

    override suspend fun getOrCreatePaymentKey(orderId: String, forceNewAttempt: Boolean): String {
        val prefKey = paymentKeyPref(orderId)
        if (!forceNewAttempt) {
            val prefs = dataStore.data
                .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
                .first()
            val stored = prefs[prefKey]
            if (!stored.isNullOrBlank()) {
                return stored
            }
        }
        val newKey = "pay-$orderId-${UUID.randomUUID()}"
        runCatching {
            dataStore.edit { mutable ->
                mutable[prefKey] = newKey
            }
        }
        return newKey
    }

    override suspend fun clearPendingPayment(orderId: String) {
        val prefKey = paymentKeyPref(orderId)
        runCatching {
            dataStore.edit { mutable ->
                mutable.remove(prefKey)
            }
        }
    }

    companion object {
        fun fromContext(context: Context): DataStorePendingCheckoutStore =
            DataStorePendingCheckoutStore(context.applicationContext.pendingCheckoutDataStore)
    }
}
