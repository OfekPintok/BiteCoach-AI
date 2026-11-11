package com.ofekpintok.bitecoach.feature.settings.data

import com.ofekpintok.bitecoach.feature.settings.api.NotificationPreferences
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import com.ofekpintok.bitecoach.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.flow.Flow

public class SettingsRepositoryImpl(
    private val localDataSource: SettingsLocalDataSource,
    private val remoteDataSource: SettingsRemoteDataSource
) : SettingsRepository {

    override fun observeNotificationPreferences(): Flow<NotificationPreferences> =
        localDataSource.observeNotificationPreferences()

    override suspend fun setSkippedMealsEnabled(enabled: Boolean): Result<Unit> {
        localDataSource.setSkippedMealsEnabled(enabled)
        val remoteResult = remoteDataSource.patchUserSettings(
            PatchUserSettingsRequestDto(
                notificationPreferences = NotificationPreferencesDto(skippedMealsEnabled = enabled)
            )
        )
        return remoteResult.map { }
    }

    override suspend fun setHydrationAlertsEnabled(enabled: Boolean): Result<Unit> {
        localDataSource.setHydrationAlertsEnabled(enabled)
        val remoteResult = remoteDataSource.patchUserSettings(
            PatchUserSettingsRequestDto(
                notificationPreferences = NotificationPreferencesDto(hydrationAlertsEnabled = enabled)
            )
        )
        return remoteResult.map { }
    }

    override suspend fun setQuietHours(quietHours: QuietHours): Result<Unit> {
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
        return remoteResult.map { }
    }
}
