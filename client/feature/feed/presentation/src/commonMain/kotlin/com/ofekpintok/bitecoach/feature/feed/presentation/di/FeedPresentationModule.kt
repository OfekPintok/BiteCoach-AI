package com.ofekpintok.bitecoach.feature.feed.presentation.di

import com.ofekpintok.bitecoach.feature.feed.api.MealLogger
import com.ofekpintok.bitecoach.feature.feed.domain.AddMealNoteUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.AddWaterGlassUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.DeleteMealUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.GroupMealsBySlotUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.MealLoggerImpl
import com.ofekpintok.bitecoach.feature.feed.domain.ObserveDailyLogUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.ObserveHudUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.ParseAndLogMealUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RefreshDailyLogUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RescaleMealItemUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RetrySyncUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.UpdateMealPortionsUseCase
import com.ofekpintok.bitecoach.feature.feed.presentation.FeedViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

public val feedPresentationModule: Module = module {
    factory { ObserveDailyLogUseCase(get()) }
    factory { RefreshDailyLogUseCase(get()) }
    factory { ObserveHudUseCase(get(), get()) }
    single { ParseAndLogMealUseCase(get(), get(), get(), get()) }
    factory { RescaleMealItemUseCase() }
    factory { UpdateMealPortionsUseCase(get(), get()) }
    factory { DeleteMealUseCase(get()) }
    factory { AddMealNoteUseCase(get()) }
    factory { AddWaterGlassUseCase(get(), get(), get()) }
    factory { RetrySyncUseCase(get()) }
    factory { GroupMealsBySlotUseCase(get()) }
    single<MealLogger> { MealLoggerImpl(get(), get(), get()) }

    viewModel { params ->
        FeedViewModel(
            observeDailyLogUseCase = get(),
            refreshDailyLogUseCase = get(),
            observeHudUseCase = get(),
            parseAndLogMealUseCase = get(),
            rescaleMealItemUseCase = get(),
            updateMealPortionsUseCase = get(),
            addMealNoteUseCase = get(),
            addWaterGlassUseCase = get(),
            retrySyncUseCase = get(),
            groupMealsBySlotUseCase = get(),
            clockProvider = get(),
            timeZoneProvider = get(),
            currentDateProvider = get(),
            deleteMealUseCase = get(),
            dateIso = params.getOrNull()
        )
    }
}
