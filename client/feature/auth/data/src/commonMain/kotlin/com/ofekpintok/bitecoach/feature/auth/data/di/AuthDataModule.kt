package com.ofekpintok.bitecoach.feature.auth.data.di

import com.ofekpintok.bitecoach.core.network.SessionTokenProvider
import com.ofekpintok.bitecoach.feature.auth.api.SessionProvider
import com.ofekpintok.bitecoach.feature.auth.data.AuthRemoteDataSource
import com.ofekpintok.bitecoach.feature.auth.data.AuthRepositoryImpl
import com.ofekpintok.bitecoach.feature.auth.data.SessionLocalDataSource
import com.ofekpintok.bitecoach.feature.auth.domain.AuthRepository
import com.ofekpintok.bitecoach.feature.auth.domain.GoogleIdTokenProvider
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

public val authDataModule: Module = module {
    single { AuthRemoteDataSource(get()) }
    single {
        SessionLocalDataSource(
            secureStorage = get(),
            json = get()
        )
    } binds arrayOf(
        SessionLocalDataSource::class,
        SessionTokenProvider::class
    )
    single {
        AuthRepositoryImpl(
            remoteDataSource = get(),
            localDataSource = get(),
            userSessionDataCleaner = getOrNull() ?: com.ofekpintok.bitecoach.feature.auth.domain.UserSessionDataCleaner {}
        )
    } binds arrayOf(
        AuthRepository::class,
        SessionProvider::class
    )
    single<GoogleIdTokenProvider> {
        GoogleIdTokenProvider { Result.success("mock-google-id-token") }
    }
}
