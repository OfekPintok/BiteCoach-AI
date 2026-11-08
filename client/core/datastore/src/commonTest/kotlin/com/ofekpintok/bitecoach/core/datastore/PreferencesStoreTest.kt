package com.ofekpintok.bitecoach.core.datastore

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem

class PreferencesStoreTest {

    @Test
    fun `round-trip putString getString observeString and remove in memory`() = runTest {
        val store: PreferencesStore = InMemoryPreferencesStore()

        assertNull(store.getString("session_token"))
        store.putString("session_token", "jwt-123")
        assertEquals("jwt-123", store.getString("session_token"))
        assertEquals("jwt-123", store.observeString("session_token").first())

        store.remove("session_token")
        assertNull(store.getString("session_token"))
        assertNull(store.observeString("session_token").first())
    }

    @Test
    fun `DataStorePreferencesStore persists values to disk file`() = runTest {
        val tempFile = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "bitecoach_test_${Random.nextLong()}.preferences_pb"
        try {
            val store: PreferencesStore = DataStorePreferencesStore.create(
                filePath = tempFile.toString(),
                scope = backgroundScope
            )

            assertNull(store.getString("auth_token"))
            store.putString("auth_token", "disk-jwt-456")
            assertEquals("disk-jwt-456", store.getString("auth_token"))
            assertEquals("disk-jwt-456", store.observeString("auth_token").first())

            store.remove("auth_token")
            assertNull(store.getString("auth_token"))
        } finally {
            FileSystem.SYSTEM.delete(tempFile, mustExist = false)
        }
    }
}
