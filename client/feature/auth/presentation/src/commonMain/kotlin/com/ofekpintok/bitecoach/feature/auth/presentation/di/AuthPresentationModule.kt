package com.ofekpintok.bitecoach.feature.auth.presentation.di

import com.ofekpintok.bitecoach.feature.auth.domain.LogInUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.LogOutUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.ObserveSessionUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.SignInWithGoogleUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.SignUpUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.ValidateCredentialsUseCase
import com.ofekpintok.bitecoach.feature.auth.presentation.AuthViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

public val authPresentationModule: Module = module {
    factory { ValidateCredentialsUseCase() }
    factory { ObserveSessionUseCase(get()) }
    factory { SignUpUseCase(get(), get()) }
    factory { LogInUseCase(get(), get()) }
    factory { SignInWithGoogleUseCase(get(), get()) }
    factory {
        LogOutUseCase(
            repository = get(),
            userSessionDataCleaner = getOrNull() ?: com.ofekpintok.bitecoach.feature.auth.domain.UserSessionDataCleaner {}
        )
    }
    viewModel { AuthViewModel(get(), get(), get(), get()) }
}

