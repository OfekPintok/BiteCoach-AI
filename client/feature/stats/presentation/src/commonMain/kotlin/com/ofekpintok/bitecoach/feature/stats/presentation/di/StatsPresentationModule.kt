package com.ofekpintok.bitecoach.feature.stats.presentation.di

import com.ofekpintok.bitecoach.feature.stats.presentation.StatsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

public val statsPresentationModule: Module = module {
    viewModel {
        StatsViewModel(
            observeStatsTrendsUseCase = get(),
            refreshStatsUseCase = get(),
            dispatcherProvider = get(),
        )
    }
}
