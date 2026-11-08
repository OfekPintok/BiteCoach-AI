package com.ofekpintok.bitecoach.core.sync.di

import com.ofekpintok.bitecoach.core.sync.SyncScheduler
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module

internal expect fun Scope.createPlatformSyncScheduler(): SyncScheduler

public val syncModule: Module = module {
    single<SyncScheduler> { createPlatformSyncScheduler() }
}
