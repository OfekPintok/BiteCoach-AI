package com.ofekpintok.bitecoach.core.sync.di

import android.content.Context
import com.ofekpintok.bitecoach.core.sync.MealSyncExecutor
import com.ofekpintok.bitecoach.core.sync.MealSyncWorker
import com.ofekpintok.bitecoach.core.sync.RecordingSyncScheduler
import com.ofekpintok.bitecoach.core.sync.SyncScheduler
import com.ofekpintok.bitecoach.core.sync.WorkManagerSyncScheduler
import org.koin.core.scope.Scope

internal actual fun Scope.createPlatformSyncScheduler(): SyncScheduler {
    val context = getOrNull<Context>() ?: return RecordingSyncScheduler()
    MealSyncWorker.executorProvider = { getOrNull<MealSyncExecutor>() }
    return WorkManagerSyncScheduler(context)
}
