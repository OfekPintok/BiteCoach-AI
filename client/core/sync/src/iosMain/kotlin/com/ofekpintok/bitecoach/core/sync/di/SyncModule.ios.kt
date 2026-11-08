package com.ofekpintok.bitecoach.core.sync.di

import com.ofekpintok.bitecoach.core.sync.RecordingSyncScheduler
import com.ofekpintok.bitecoach.core.sync.SyncScheduler
import org.koin.core.scope.Scope

internal actual fun Scope.createPlatformSyncScheduler(): SyncScheduler =
    RecordingSyncScheduler()
