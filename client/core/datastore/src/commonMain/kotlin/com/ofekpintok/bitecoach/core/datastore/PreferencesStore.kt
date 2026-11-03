package com.ofekpintok.bitecoach.core.datastore

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

public interface PreferencesStore {
    public fun observeString(key: String): Flow<String?>
    public suspend fun getString(key: String): String?
    public suspend fun putString(key: String, value: String)
    public suspend fun remove(key: String)
}

public class InMemoryPreferencesStore(
    initialValues: Map<String, String> = emptyMap()
) : PreferencesStore {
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
