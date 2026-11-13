package com.ofekpintok.bitecoach.feature.settings.presentation.di

import com.ofekpintok.bitecoach.feature.settings.domain.DefaultMockNotificationTrigger
import com.ofekpintok.bitecoach.feature.settings.domain.DeleteAccountUseCase
import com.ofekpintok.bitecoach.feature.settings.domain.LogOutFromSettingsUseCase
import com.ofekpintok.bitecoach.feature.settings.domain.MockNotificationTrigger
import com.ofekpintok.bitecoach.feature.settings.domain.QuietHoursEvaluator
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

public val settingsPresentationModule: Module = module {
    single { QuietHoursEvaluator() }
    single<MockNotificationTrigger> {
        DefaultMockNotificationTrigger(
            settingsRepository = get(),
            notificationNotifier = get(),
            contentProvider = get(),
            quietHoursEvaluator = get(),
            clockProvider = get(),
            timeZoneProvider = get()
        )
    }
    single { LogOutFromSettingsUseCase(sessionProvider = get()) }
    single {
        DeleteAccountUseCase(
            settingsRepository = get(),
            sessionProvider = get()
        )
    }
    viewModel {
        SettingsViewModel(
            settingsRepository = get(),
            mockNotificationTrigger = get(),
            userSummaryProvider = get(),
            sessionProvider = get(),
            logOutUseCase = get(),
            deleteAccountUseCase = get(),
            quietHoursEvaluator = get(),
            dispatcherProvider = get()
        )
    }
}
