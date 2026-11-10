package com.ofekpintok.bitecoach.feature.stats.data.di

import com.ofekpintok.bitecoach.feature.stats.api.StatsCacheCleaner
import com.ofekpintok.bitecoach.feature.stats.data.StatsLocalDataSource
import com.ofekpintok.bitecoach.feature.stats.data.StatsRemoteDataSource
import com.ofekpintok.bitecoach.feature.stats.data.StatsRepositoryImpl
import com.ofekpintok.bitecoach.feature.stats.domain.ObserveStatsStreaksUseCase
import com.ofekpintok.bitecoach.feature.stats.domain.ObserveStatsTrendsUseCase
import com.ofekpintok.bitecoach.feature.stats.domain.RefreshStatsUseCase
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRepository
import org.koin.core.module.Module
import org.koin.dsl.module

public val statsDataModule: Module = module {
    single { StatsRemoteDataSource(httpClient = get(), timeZoneProvider = get()) }
    single { StatsLocalDataSource(preferencesStore = get()) }
    single {
        StatsRepositoryImpl(
            remoteDataSource = get(),
            localDataSource = get(),
            mealHistoryReader = getOrNull(),
            timeZoneProvider = get(),
            clockProvider = get(),
        )
    }
    single<StatsRepository> { get<StatsRepositoryImpl>() }
    single<StatsCacheCleaner> { get<StatsRepositoryImpl>() }
    factory { ObserveStatsTrendsUseCase(repository = get()) }
    factory { ObserveStatsStreaksUseCase(repository = get()) }
    factory { RefreshStatsUseCase(repository = get()) }
}
