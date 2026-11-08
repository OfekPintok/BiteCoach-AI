package com.ofekpintok.bitecoach.core.datastore

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem

class SecureStorageTest {

    @Test
    fun `InMemorySecureStorage round-trip putString getString observeString and remove`() = runTest {
        val secureStorage: SecureStorage = InMemorySecureStorage()

        assertNull(secureStorage.getString("auth_session_v1"))
        secureStorage.putString("auth_session_v1", "jwt-secret-123")
        assertEquals("jwt-secret-123", secureStorage.getString("auth_session_v1"))
        assertEquals("jwt-secret-123", secureStorage.observeString("auth_session_v1").first())

        secureStorage.remove("auth_session_v1")
        assertNull(secureStorage.getString("auth_session_v1"))
        assertNull(secureStorage.observeString("auth_session_v1").first())
    }

    @Test
    fun `EncryptedPreferencesSecureStorage encrypts values on disk and never writes plaintext JWT`() = runTest {
        val tempFile = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "bitecoach_sec_test_${Random.nextLong()}.preferences_pb"
        try {
            val backingStore = DataStorePreferencesStore.create(
                filePath = tempFile.toString(),
                scope = backgroundScope
            )
            val secureStorage = EncryptedPreferencesSecureStorage(
                backingStore = backingStore,
                cipherEngine = PlatformTestCipherEngine.createAesGcmEngine()
            )

            val secretJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.super_secret_payload"
            secureStorage.putString("auth_session_v1", secretJwt)

            // 1. Decrypted read via SecureStorage returns the exact secret
            assertEquals(secretJwt, secureStorage.getString("auth_session_v1"))
            assertEquals(secretJwt, secureStorage.observeString("auth_session_v1").first())

            // 2. Underlying PreferencesStore holds ciphertext, NOT plaintext
            val rawStored = backingStore.getString(
                EncryptedPreferencesSecureStorage.encryptedKey("auth_session_v1")
            )
            assertNotNull(rawStored)
            assertFalse(
                rawStored.contains("super_secret_payload"),
                "Backing PreferencesStore must never contain plaintext secret"
            )
            assertNull(
                backingStore.getString("auth_session_v1"),
                "Unprefixed plaintext key must not exist in backing PreferencesStore"
            )

            // 3. Raw protobuf file on disk does NOT contain the plaintext JWT bytes
            val rawDiskBytes = FileSystem.SYSTEM.read(tempFile) { readUtf8() }
            assertFalse(
                rawDiskBytes.contains("super_secret_payload"),
                "Disk file must never contain plaintext JWT"
            )

            // 4. Removing key wipes it from backing store
            secureStorage.remove("auth_session_v1")
            assertNull(secureStorage.getString("auth_session_v1"))
            assertNull(
                backingStore.getString(
                    EncryptedPreferencesSecureStorage.encryptedKey("auth_session_v1")
                )
            )
        } finally {
            FileSystem.SYSTEM.delete(tempFile, mustExist = false)
        }
    }

    @Test
    fun `EncryptedPreferencesSecureStorage returns null when ciphertext is tampered with`() = runTest {
        val backingStore = InMemoryPreferencesStore()
        val secureStorage = EncryptedPreferencesSecureStorage(
            backingStore = backingStore,
            cipherEngine = PlatformTestCipherEngine.createAesGcmEngine()
        )

        secureStorage.putString("auth_session_v1", "valid-jwt-token")
        assertEquals("valid-jwt-token", secureStorage.getString("auth_session_v1"))

        // Tamper with the stored ciphertext in the backing store
        backingStore.putString(
            EncryptedPreferencesSecureStorage.encryptedKey("auth_session_v1"),
            "tampered-not-valid-aes-gcm-payload"
        )

        assertNull(
            secureStorage.getString("auth_session_v1"),
            "Tampered ciphertext must fail authentication and return null"
        )
    }
}
