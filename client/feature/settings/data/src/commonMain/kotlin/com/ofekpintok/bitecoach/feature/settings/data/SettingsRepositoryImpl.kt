package com.ofekpintok.bitecoach.feature.settings.data

import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.NotificationPreferences
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import com.ofekpintok.bitecoach.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

public class SettingsRepositoryImpl(
    private val localDataSource: SettingsLocalDataSource,
    private val remoteDataSource: SettingsRemoteDataSource
) : SettingsRepository {

    private val settingsMutex = Mutex()

    override fun observeNotificationPreferences(): Flow<NotificationPreferences> =
        localDataSource.observeNotificationPreferences()

    override fun observeAppLanguage(): Flow<AppLanguage> =
        localDataSource.observeAppLanguage()

    override suspend fun syncSettings(): Result<Unit> = settingsMutex.withLock {
        remoteDataSource.fetchUserSettings().map { remoteDto ->
            val localLanguage = localDataSource.getAppLanguage()
            val remoteLanguageCode = remoteDto.language
            val isRemoteDefaultOrUnset = remoteLanguageCode == null ||
                remoteLanguageCode == AppLanguage.SYSTEM.code ||
                remoteLanguageCode.isBlank()

            val languageToApply = if (localLanguage != AppLanguage.SYSTEM && isRemoteDefaultOrUnset) {
                remoteDataSource.patchUserSettings(
                    PatchUserSettingsRequestDto(language = localLanguage.code)
                )
                null
            } else {
                remoteLanguageCode
            }

            localDataSource.applyRemoteSettings(
                languageCode = languageToApply,
                preferencesDto = remoteDto.notificationPreferences
            )
        }
    }

    override suspend fun setAppLanguage(language: AppLanguage): Result<Unit> = settingsMutex.withLock {
        localDataSource.setAppLanguage(language)
        val remoteResult = remoteDataSource.patchUserSettings(
            PatchUserSettingsRequestDto(
                language = language.code
            )
        )
        remoteResult.map { }
    }

    override suspend fun setSkippedMealsEnabled(enabled: Boolean): Result<Unit> = settingsMutex.withLock {
        localDataSource.setSkippedMealsEnabled(enabled)
        val remoteResult = remoteDataSource.patchUserSettings(
            PatchUserSettingsRequestDto(
                notificationPreferences = NotificationPreferencesDto(skippedMealsEnabled = enabled)
            )
        )
        remoteResult.map { }
    }

    override suspend fun setHydrationAlertsEnabled(enabled: Boolean): Result<Unit> = settingsMutex.withLock {
        localDataSource.setHydrationAlertsEnabled(enabled)
        val remoteResult = remoteDataSource.patchUserSettings(
            PatchUserSettingsRequestDto(
                notificationPreferences = NotificationPreferencesDto(hydrationAlertsEnabled = enabled)
            )
        )
        remoteResult.map { }
    }

    override suspend fun setQuietHours(quietHours: QuietHours): Result<Unit> = settingsMutex.withLock {
        localDataSource.setQuietHours(quietHours)
        val remoteResult = remoteDataSource.patchUserSettings(
            PatchUserSettingsRequestDto(
                notificationPreferences = NotificationPreferencesDto(
                    quietHours = QuietHoursDto(
                        startTime = quietHours.startTime,
                        endTime = quietHours.endTime
                    )
                )
            )
        )
        remoteResult.map { }
    }

    override suspend fun deleteAccount(): Result<Unit> = settingsMutex.withLock {
        remoteDataSource.deleteAccount()
    }
}
