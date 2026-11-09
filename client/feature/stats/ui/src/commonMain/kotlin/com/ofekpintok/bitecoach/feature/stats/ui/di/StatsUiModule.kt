package com.ofekpintok.bitecoach.feature.stats.ui.di

import com.ofekpintok.bitecoach.feature.stats.api.StatsTabSlot
import com.ofekpintok.bitecoach.feature.stats.ui.DefaultStatsTabSlot
import org.koin.core.module.Module
import org.koin.dsl.module

public val statsUiModule: Module = module {
    single<StatsTabSlot> { DefaultStatsTabSlot() }
}
