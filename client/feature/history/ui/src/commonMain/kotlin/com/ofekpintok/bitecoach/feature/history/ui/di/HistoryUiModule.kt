package com.ofekpintok.bitecoach.feature.history.ui.di

import com.ofekpintok.bitecoach.feature.history.api.HistoryDrawerSlot
import com.ofekpintok.bitecoach.feature.history.ui.DefaultHistoryDrawerSlot
import org.koin.core.module.Module
import org.koin.dsl.module

public val historyUiModule: Module = module {
    single<HistoryDrawerSlot> { DefaultHistoryDrawerSlot() }
}
