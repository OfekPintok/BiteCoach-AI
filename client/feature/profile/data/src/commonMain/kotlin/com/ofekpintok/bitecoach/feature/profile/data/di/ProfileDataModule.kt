package com.ofekpintok.bitecoach.feature.profile.data.di

import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import com.ofekpintok.bitecoach.feature.profile.api.UserSummaryProvider
import com.ofekpintok.bitecoach.feature.profile.data.ProfileLocalDataSource
import com.ofekpintok.bitecoach.feature.profile.data.ProfileRemoteDataSource
import com.ofekpintok.bitecoach.feature.profile.data.ProfileRepositoryImpl
import com.ofekpintok.bitecoach.feature.profile.domain.ProfileRepository
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

public val profileDataModule: Module = module {
    single { ProfileRemoteDataSource(get()) }
    single { ProfileLocalDataSource(get()) }
    single {
        ProfileRepositoryImpl(
            remoteDataSource = get(),
            localDataSource = get()
        )
    } binds arrayOf(
        ProfileRepository::class,
        DailyGoalsProvider::class,
        UserSummaryProvider::class
    )
}
