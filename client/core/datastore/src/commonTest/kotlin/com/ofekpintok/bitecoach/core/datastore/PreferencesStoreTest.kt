package com.ofekpintok.bitecoach.core.datastore

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PreferencesStoreTest {

    @Test
    fun `round-trip putString getString observeString and remove`() = runTest {
        val store: PreferencesStore = InMemoryPreferencesStore()

        assertNull(store.getString("session_token"))
        store.putString("session_token", "jwt-123")
        assertEquals("jwt-123", store.getString("session_token"))
        assertEquals("jwt-123", store.observeString("session_token").first())

        store.remove("session_token")
        assertNull(store.getString("session_token"))
        assertNull(store.observeString("session_token").first())
    }
}
