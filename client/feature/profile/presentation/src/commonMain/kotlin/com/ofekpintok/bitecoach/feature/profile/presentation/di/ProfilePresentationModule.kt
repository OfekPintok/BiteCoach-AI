package com.ofekpintok.bitecoach.feature.profile.presentation.di

import com.ofekpintok.bitecoach.core.navigation.ProfileMode
import com.ofekpintok.bitecoach.feature.profile.domain.CalculateBaselineGoalsUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.ObserveDailyGoalsUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.ObserveProfileUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.ObserveUserSummaryUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.RefreshProfileUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.SaveProfileGoalsUseCase
import com.ofekpintok.bitecoach.feature.profile.presentation.ProfileViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

public val profilePresentationModule: Module = module {
    factory { ObserveProfileUseCase(get()) }
    factory { ObserveDailyGoalsUseCase(get()) }
    factory { ObserveUserSummaryUseCase(get()) }
    factory { RefreshProfileUseCase(get()) }
    factory { SaveProfileGoalsUseCase(get()) }
    factory { CalculateBaselineGoalsUseCase() }
    viewModel { params ->
        ProfileViewModel(
            observeProfileUseCase = get(),
            refreshProfileUseCase = get(),
            saveProfileGoalsUseCase = get(),
            calculateBaselineGoalsUseCase = get(),
            mode = params.getOrNull() ?: ProfileMode.TAB,
        )
    }
}
