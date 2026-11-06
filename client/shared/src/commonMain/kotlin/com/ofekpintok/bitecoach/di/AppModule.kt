package com.ofekpintok.bitecoach.di

import com.ofekpintok.bitecoach.core.common.di.commonModule
import com.ofekpintok.bitecoach.core.database.di.databaseModule
import com.ofekpintok.bitecoach.core.datastore.di.dataStoreModule
import com.ofekpintok.bitecoach.core.navigation.di.navigationModule
import com.ofekpintok.bitecoach.core.network.di.networkModule
import com.ofekpintok.bitecoach.feature.auth.data.di.authDataModule
import com.ofekpintok.bitecoach.feature.auth.presentation.di.authPresentationModule
import com.ofekpintok.bitecoach.feature.onboarding.data.di.onboardingDataModule
import com.ofekpintok.bitecoach.feature.onboarding.presentation.di.onboardingPresentationModule
import com.ofekpintok.bitecoach.feature.profile.data.di.profileDataModule
import com.ofekpintok.bitecoach.feature.profile.presentation.di.profilePresentationModule
import com.ofekpintok.bitecoach.navigation.AppStartResolver
import org.koin.core.module.Module
import org.koin.dsl.module

private val appStartModule: Module = module {
    single { AppStartResolver(get(), get(), get()) }
}

public fun sharedCoreModules(
    extraModules: List<Module> = emptyList()
): List<Module> = listOf(
    commonModule,
    networkModule,
    dataStoreModule,
    databaseModule,
    navigationModule,
    onboardingDataModule,
    onboardingPresentationModule,
    authDataModule,
    authPresentationModule,
    profileDataModule,
    profilePresentationModule,
    appStartModule,
) + extraModules
