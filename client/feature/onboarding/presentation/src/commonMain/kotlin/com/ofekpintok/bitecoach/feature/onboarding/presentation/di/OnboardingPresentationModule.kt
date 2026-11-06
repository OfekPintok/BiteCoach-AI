package com.ofekpintok.bitecoach.feature.onboarding.presentation.di

import com.ofekpintok.bitecoach.feature.onboarding.domain.CompleteOnboardingUseCase
import com.ofekpintok.bitecoach.feature.onboarding.domain.ObserveOnboardingStateUseCase
import com.ofekpintok.bitecoach.feature.onboarding.domain.RecordNudgesChoiceUseCase
import com.ofekpintok.bitecoach.feature.onboarding.presentation.OnboardingViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

public val onboardingPresentationModule: Module = module {
    factory { ObserveOnboardingStateUseCase(get()) }
    factory { CompleteOnboardingUseCase(get()) }
    factory { RecordNudgesChoiceUseCase(get()) }
    viewModelOf(::OnboardingViewModel)
}
