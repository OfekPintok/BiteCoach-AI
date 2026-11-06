package com.ofekpintok.bitecoach.feature.onboarding.data.di

import com.ofekpintok.bitecoach.feature.onboarding.api.OnboardingStateProvider
import com.ofekpintok.bitecoach.feature.onboarding.data.OnboardingLocalDataSource
import com.ofekpintok.bitecoach.feature.onboarding.data.OnboardingRepositoryImpl
import com.ofekpintok.bitecoach.feature.onboarding.domain.OnboardingRepository
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

public val onboardingDataModule: Module = module {
    single { OnboardingLocalDataSource(get()) }
    single {
        OnboardingRepositoryImpl(localDataSource = get())
    } binds arrayOf(
        OnboardingRepository::class,
        OnboardingStateProvider::class
    )
}
