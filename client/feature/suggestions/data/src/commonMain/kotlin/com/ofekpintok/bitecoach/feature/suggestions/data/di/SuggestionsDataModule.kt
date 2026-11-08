package com.ofekpintok.bitecoach.feature.suggestions.data.di

import com.ofekpintok.bitecoach.feature.suggestions.data.SuggestionsRepositoryImpl
import com.ofekpintok.bitecoach.feature.suggestions.domain.SuggestionsRepository
import org.koin.core.module.Module
import org.koin.dsl.module

public val suggestionsDataModule: Module = module {
    single<SuggestionsRepository> {
        SuggestionsRepositoryImpl(
            mealHistoryReader = get(),
            dailyGoalsProvider = get(),
            clockProvider = get(),
            timeZoneProvider = get()
        )
    }
}
