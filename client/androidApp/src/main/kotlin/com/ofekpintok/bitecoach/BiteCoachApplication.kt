package com.ofekpintok.bitecoach

import android.app.Application
import android.content.Context
import com.ofekpintok.bitecoach.core.sync.MealSyncExecutor
import com.ofekpintok.bitecoach.core.sync.MealSyncWorker
import com.ofekpintok.bitecoach.di.sharedCoreModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class BiteCoachApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        ensureInitialized(this)
    }

    companion object {
        @Synchronized
        fun ensureInitialized(context: Context): Koin {
            val appContext = context.applicationContext
            val koin = GlobalContext.getOrNull() ?: startKoin {
                androidContext(appContext)
                modules(sharedCoreModules(listOf(createBackendFlavorModule(appContext))))
            }.koin

            MealSyncWorker.executorProvider = {
                koin.getOrNull<MealSyncExecutor>()
            }
            return koin
        }
    }
}
