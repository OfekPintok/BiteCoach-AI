package com.ofekpintok.bitecoach.feature.suggestions.ui.di

import com.ofekpintok.bitecoach.feature.suggestions.api.QuickSuggestionsSlot
import com.ofekpintok.bitecoach.feature.suggestions.ui.DefaultQuickSuggestionsSlot
import org.koin.core.module.Module
import org.koin.dsl.module

public val suggestionsUiModule: Module = module {
    single<QuickSuggestionsSlot> { DefaultQuickSuggestionsSlot() }
}
