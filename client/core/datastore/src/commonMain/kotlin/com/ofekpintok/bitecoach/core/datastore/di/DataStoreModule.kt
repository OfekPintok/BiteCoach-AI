package com.ofekpintok.bitecoach.core.datastore.di

import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import org.koin.core.module.Module
import org.koin.dsl.module

public val dataStoreModule: Module = module {
    single<PreferencesStore> { InMemoryPreferencesStore() }
}
