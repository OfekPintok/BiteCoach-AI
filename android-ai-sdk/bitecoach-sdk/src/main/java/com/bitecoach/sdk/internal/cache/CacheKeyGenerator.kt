package com.bitecoach.sdk.internal.cache

import java.security.MessageDigest

internal fun interface CacheKeyGenerator {
    fun generateKey(prompt: String): String
}

internal class Sha256CacheKeyGenerator(
    private val version: Int = MealCacheConstants.VERSION
) : CacheKeyGenerator {
    override fun generateKey(prompt: String): String {
        val raw = "v$version:$prompt"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }
}
