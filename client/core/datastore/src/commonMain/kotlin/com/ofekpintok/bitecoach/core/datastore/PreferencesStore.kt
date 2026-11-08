package com.ofekpintok.bitecoach.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import okio.Path.Companion.toPath

public interface PreferencesStore {
    public fun observeString(key: String): Flow<String?>
    public suspend fun getString(key: String): String?
    public suspend fun putString(key: String, value: String)
    public suspend fun remove(key: String)
}

public class DataStorePreferencesStore(
    private val dataStore: DataStore<Preferences>
) : PreferencesStore {

    override fun observeString(key: String): Flow<String?> {
        val prefKey = stringPreferencesKey(key)
        return dataStore.data
            .map { prefs -> prefs[prefKey] }
            .distinctUntilChanged()
    }

    override suspend fun getString(key: String): String? {
        val prefKey = stringPreferencesKey(key)
        return dataStore.data.first()[prefKey]
    }

    override suspend fun putString(key: String, value: String) {
        val prefKey = stringPreferencesKey(key)
        dataStore.edit { prefs ->
            prefs[prefKey] = value
        }
    }

    override suspend fun remove(key: String) {
        val prefKey = stringPreferencesKey(key)
        dataStore.edit { prefs ->
            prefs.remove(prefKey)
        }
    }

    public companion object {
        public fun create(
            filePath: String,
            scope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        ): DataStorePreferencesStore {
            val dataStore = PreferenceDataStoreFactory.createWithPath(
                scope = scope,
                produceFile = { filePath.toPath() }
            )
            return DataStorePreferencesStore(dataStore)
        }
    }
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
