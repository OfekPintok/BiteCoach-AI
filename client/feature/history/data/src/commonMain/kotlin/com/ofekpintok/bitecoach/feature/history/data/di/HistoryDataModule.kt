package com.ofekpintok.bitecoach.feature.history.data.di

import com.ofekpintok.bitecoach.feature.history.data.HistoryRepositoryImpl
import com.ofekpintok.bitecoach.feature.history.domain.HistoryRepository
import com.ofekpintok.bitecoach.feature.history.domain.ObserveDailyThreadsUseCase
import com.ofekpintok.bitecoach.feature.history.domain.ObserveHistoryUserSummaryUseCase
import com.ofekpintok.bitecoach.feature.history.domain.RefreshHistoryThreadsUseCase
import org.koin.core.module.Module
import org.koin.dsl.module

public val historyDataModule: Module = module {
    single<HistoryRepository> {
        HistoryRepositoryImpl(
            mealHistoryReader = get(),
            userSummaryProvider = get()
        )
    }
    factory {
        ObserveDailyThreadsUseCase(
            repository = get(),
            clock = get(),
            timeZoneProvider = get()
        )
    }
    factory { ObserveHistoryUserSummaryUseCase(get()) }
    factory { RefreshHistoryThreadsUseCase(get()) }
}
