package com.ofekpintok.bitecoach.feature.settings.data.di

import com.ofekpintok.bitecoach.feature.settings.api.LanguagePreferenceProvider
import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier
import com.ofekpintok.bitecoach.feature.settings.api.SettingsCacheCleaner
import com.ofekpintok.bitecoach.feature.settings.data.DefaultNotificationContentProvider
import com.ofekpintok.bitecoach.feature.settings.data.SettingsLocalDataSource
import com.ofekpintok.bitecoach.feature.settings.data.SettingsRemoteDataSource
import com.ofekpintok.bitecoach.feature.settings.data.SettingsRepositoryImpl
import com.ofekpintok.bitecoach.feature.settings.domain.NotificationContentProvider
import com.ofekpintok.bitecoach.feature.settings.domain.SettingsRepository
import org.koin.core.module.Module
import org.koin.dsl.module

public val settingsDataModule: Module = module {
    single<NotificationNotifier> { createPlatformNotificationNotifier() }
    single<NotificationContentProvider> { DefaultNotificationContentProvider() }
    single { SettingsLocalDataSource(get()) }
    single { SettingsRemoteDataSource(get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get(), get()) }
    single<LanguagePreferenceProvider> { get<SettingsRepository>() }
    single<SettingsCacheCleaner> {
        val local = get<SettingsLocalDataSource>()
        SettingsCacheCleaner { local.clearSettings() }
    }
}
