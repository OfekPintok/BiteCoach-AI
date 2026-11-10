package com.ofekpintok.bitecoach.core.datastore.di

import com.ofekpintok.bitecoach.core.datastore.DataStorePreferencesStore
import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import com.ofekpintok.bitecoach.core.datastore.SecureStorage
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module

internal expect fun Scope.resolveDataStoreFilePath(): String?
internal expect fun Scope.resolveSecureStorage(): SecureStorage

public val dataStoreModule: Module = module {
    single<PreferencesStore> {
        val filePath = checkNotNull(resolveDataStoreFilePath()) {
            "DataStore file path could not be resolved"
        }
        DataStorePreferencesStore.create(filePath = filePath)
    }
    single<SecureStorage> {
        resolveSecureStorage()
    }
}
