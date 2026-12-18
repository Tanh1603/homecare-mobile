package com.tanh.homecare_mobile.core.network

import java.util.concurrent.ConcurrentHashMap

object EtagStore {
    private val store = ConcurrentHashMap<String, String>()

    fun save(resourceKey: String, etag: String) {
        val sanitized = etag.trim().removePrefix("W/")
        store[resourceKey] = sanitized
    }

    fun get(resourceKey: String): String? {
        return store[resourceKey]
    }

    fun clear(resourceKey: String) {
        store.remove(resourceKey)
    }

    fun clearAll() {
        store.clear()
    }

    fun formatEtag(version: Long): String = "\"v$version\""
}
