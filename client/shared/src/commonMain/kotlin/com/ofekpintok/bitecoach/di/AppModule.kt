package com.ofekpintok.bitecoach.di

import com.ofekpintok.bitecoach.core.common.di.commonModule
import com.ofekpintok.bitecoach.core.database.di.databaseModule
import com.ofekpintok.bitecoach.core.datastore.di.dataStoreModule
import com.ofekpintok.bitecoach.core.navigation.di.navigationModule
import com.ofekpintok.bitecoach.core.network.UnauthorizedHandler
import com.ofekpintok.bitecoach.core.network.di.networkModule
import com.ofekpintok.bitecoach.core.sync.di.syncModule
import com.ofekpintok.bitecoach.feature.auth.data.di.authDataModule
import com.ofekpintok.bitecoach.feature.auth.domain.AuthRepository
import com.ofekpintok.bitecoach.feature.auth.domain.UserSessionDataCleaner
import com.ofekpintok.bitecoach.feature.auth.presentation.di.authPresentationModule
import com.ofekpintok.bitecoach.feature.feed.api.FeedCacheCleaner
import com.ofekpintok.bitecoach.feature.feed.data.di.feedDataModule
import com.ofekpintok.bitecoach.feature.feed.presentation.di.feedPresentationModule
import com.ofekpintok.bitecoach.feature.history.data.di.historyDataModule
import com.ofekpintok.bitecoach.feature.history.presentation.di.historyPresentationModule
import com.ofekpintok.bitecoach.feature.history.ui.di.historyUiModule
import com.ofekpintok.bitecoach.feature.onboarding.data.di.onboardingDataModule
import com.ofekpintok.bitecoach.feature.onboarding.presentation.di.onboardingPresentationModule
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import com.ofekpintok.bitecoach.feature.profile.data.di.profileDataModule
import com.ofekpintok.bitecoach.feature.profile.presentation.di.profilePresentationModule
import com.ofekpintok.bitecoach.feature.settings.api.SettingsCacheCleaner
import com.ofekpintok.bitecoach.feature.settings.data.di.settingsDataModule
import com.ofekpintok.bitecoach.feature.settings.presentation.di.settingsPresentationModule
import com.ofekpintok.bitecoach.feature.stats.api.StatsCacheCleaner
import com.ofekpintok.bitecoach.feature.stats.data.di.statsDataModule
import com.ofekpintok.bitecoach.feature.stats.presentation.di.statsPresentationModule
import com.ofekpintok.bitecoach.feature.stats.ui.di.statsUiModule
import com.ofekpintok.bitecoach.feature.suggestions.data.di.suggestionsDataModule
import com.ofekpintok.bitecoach.feature.suggestions.presentation.di.suggestionsPresentationModule
import com.ofekpintok.bitecoach.feature.suggestions.ui.di.suggestionsUiModule
import com.ofekpintok.bitecoach.navigation.AppStartResolver
import org.koin.core.module.Module
import org.koin.dsl.module

private val appStartModule: Module = module {
    single { AppStartResolver(get(), get(), get()) }
    single<UserSessionDataCleaner> {
        val dailyGoalsProvider = get<DailyGoalsProvider>()
        val feedCacheCleaner = get<FeedCacheCleaner>()
        val statsCacheCleaner = get<StatsCacheCleaner>()
        val settingsCacheCleaner = getOrNull<SettingsCacheCleaner>()
        UserSessionDataCleaner {
            dailyGoalsProvider.clearProfileCache()
            feedCacheCleaner.clearFeedCache()
            statsCacheCleaner.clearStatsCache()
            settingsCacheCleaner?.clearSettingsCache()
        }
    }
    single<UnauthorizedHandler> {
        val authRepository = get<AuthRepository>()
        val userSessionDataCleaner = get<UserSessionDataCleaner>()
        UnauthorizedHandler {
            authRepository.clearSession()
            userSessionDataCleaner.clearUserData()
        }
    }
}

public fun sharedCoreModules(
    extraModules: List<Module> = emptyList()
): List<Module> = listOf(
    commonModule,
    networkModule,
    dataStoreModule,
    databaseModule,
    syncModule,
    navigationModule,
    onboardingDataModule,
    onboardingPresentationModule,
    authDataModule,
    authPresentationModule,
    profileDataModule,
    profilePresentationModule,
    feedDataModule,
    feedPresentationModule,
    suggestionsDataModule,
    suggestionsPresentationModule,
    suggestionsUiModule,
    historyDataModule,
    historyPresentationModule,
    historyUiModule,
    statsDataModule,
    statsPresentationModule,
    statsUiModule,
    settingsDataModule,
    settingsPresentationModule,
    appStartModule,
) + extraModules

