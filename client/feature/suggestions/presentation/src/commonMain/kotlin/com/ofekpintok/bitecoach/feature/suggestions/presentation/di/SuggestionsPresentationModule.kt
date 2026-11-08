package com.ofekpintok.bitecoach.feature.suggestions.presentation.di

import com.ofekpintok.bitecoach.feature.suggestions.domain.GetDailyRemainingSummaryUseCase
import com.ofekpintok.bitecoach.feature.suggestions.domain.ObserveQuickSuggestionsUseCase
import com.ofekpintok.bitecoach.feature.suggestions.presentation.QuickSuggestionsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

public val suggestionsPresentationModule: Module = module {
    factory { ObserveQuickSuggestionsUseCase(get(), get(), get()) }
    factory { GetDailyRemainingSummaryUseCase(get(), get(), get()) }
    viewModel {
        QuickSuggestionsViewModel(
            observeQuickSuggestionsUseCase = get(),
            getDailyRemainingSummaryUseCase = get(),
            mealLogger = get()
        )
    }
}
