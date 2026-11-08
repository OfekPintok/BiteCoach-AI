package com.ofekpintok.bitecoach.feature.history.presentation.di

import com.ofekpintok.bitecoach.feature.history.presentation.HistoryDrawerViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

public val historyPresentationModule: Module = module {
    viewModel {
        HistoryDrawerViewModel(
            observeDailyThreadsUseCase = get(),
            observeUserSummaryUseCase = get(),
            refreshHistoryThreadsUseCase = get()
        )
    }
}
