package com.ofekpintok.bitecoach.core.datastore

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

public interface SecureStorage {
    public fun observeString(key: String): Flow<String?>
    public suspend fun getString(key: String): String?
    public suspend fun putString(key: String, value: String)
    public suspend fun remove(key: String)
}

public interface CipherEngine {
    public fun encrypt(plaintext: ByteArray): ByteArray
    public fun decrypt(ciphertext: ByteArray): ByteArray
}

@OptIn(ExperimentalEncodingApi::class)
public class EncryptedPreferencesSecureStorage(
    private val backingStore: PreferencesStore,
    private val cipherEngine: CipherEngine
) : SecureStorage {

    override fun observeString(key: String): Flow<String?> =
        backingStore.observeString(encryptedKey(key))
            .map { encoded -> encoded?.let(::decryptOrNull) }
            .distinctUntilChanged()

    override suspend fun getString(key: String): String? =
        backingStore.getString(encryptedKey(key))?.let(::decryptOrNull)

    override suspend fun putString(key: String, value: String) {
        val ciphertext = cipherEngine.encrypt(value.encodeToByteArray())
        val encoded = Base64.encode(ciphertext)
        backingStore.putString(encryptedKey(key), encoded)
    }

    override suspend fun remove(key: String) {
        backingStore.remove(encryptedKey(key))
    }

    private fun decryptOrNull(encoded: String): String? =
        runCatching {
            val rawBytes = Base64.decode(encoded)
            cipherEngine.decrypt(rawBytes).decodeToString()
        }.getOrNull()

    public companion object {
        public fun encryptedKey(key: String): String = "enc_$key"
    }
}

public class InMemorySecureStorage(
    initialValues: Map<String, String> = emptyMap()
) : SecureStorage {
    private val state = MutableStateFlow(initialValues)

    override fun observeString(key: String): Flow<String?> =
        state.map { it[key] }.distinctUntilChanged()

    override suspend fun getString(key: String): String? = state.value[key]

    override suspend fun putString(key: String, value: String) {
        state.update { it + (key to value) }
    }

    override suspend fun remove(key: String) {
        state.update { it - key }
    }
}

public expect object PlatformTestCipherEngine {
    public fun createAesGcmEngine(): CipherEngine
}
