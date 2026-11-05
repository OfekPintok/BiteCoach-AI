package com.ofekpintok.bitecoach.di

import com.ofekpintok.bitecoach.core.common.di.commonModule
import com.ofekpintok.bitecoach.core.database.di.databaseModule
import com.ofekpintok.bitecoach.core.datastore.di.dataStoreModule
import com.ofekpintok.bitecoach.core.navigation.di.navigationModule
import com.ofekpintok.bitecoach.core.network.di.networkModule
import com.ofekpintok.bitecoach.feature.profile.data.di.profileDataModule
import com.ofekpintok.bitecoach.feature.profile.presentation.di.profilePresentationModule
import org.koin.core.module.Module

public fun sharedCoreModules(
    extraModules: List<Module> = emptyList()
): List<Module> = listOf(
    commonModule,
    networkModule,
    dataStoreModule,
    databaseModule,
    navigationModule,
    profileDataModule,
    profilePresentationModule
) + extraModules
