package com.ofekpintok.bitecoach.feature.feed.data.di

import com.ofekpintok.bitecoach.core.sync.MealSyncExecutor
import com.ofekpintok.bitecoach.feature.feed.api.FeedCacheCleaner
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryReader
import com.ofekpintok.bitecoach.feature.feed.data.HydrationRepositoryImpl
import com.ofekpintok.bitecoach.feature.feed.data.MealLocalDataSource
import com.ofekpintok.bitecoach.feature.feed.data.MealRemoteDataSource
import com.ofekpintok.bitecoach.feature.feed.data.MealRepositoryImpl
import com.ofekpintok.bitecoach.feature.feed.domain.HydrationRepository
import com.ofekpintok.bitecoach.feature.feed.domain.MealRepository
import org.koin.core.module.Module
import org.koin.dsl.module

public val feedDataModule: Module = module {
    single { MealLocalDataSource(mealDao = get()) }
    single { MealRemoteDataSource(httpClient = get()) }
    single {
        MealRepositoryImpl(
            localDataSource = get(),
            remoteDataSource = get(),
            syncScheduler = get(),
            timeZoneProvider = get(),
            clockProvider = get()
        )
    }
    single<MealRepository> { get<MealRepositoryImpl>() }
    single<MealHistoryReader> { get<MealRepositoryImpl>() }
    single<FeedCacheCleaner> { get<MealRepositoryImpl>() }
    single<MealSyncExecutor> {
        val repository = get<MealRepository>()
        MealSyncExecutor { clientId ->
            repository.syncPendingMeal(clientId).fold(
                onSuccess = { Result.success(Unit) },
                onFailure = { Result.failure(it) }
            )
        }
    }
    single<HydrationRepository> {
        HydrationRepositoryImpl(
            localDataSource = get(),
            remoteDataSource = get(),
            clockProvider = get(),
            timeZoneProvider = get()
        )
    }
}
