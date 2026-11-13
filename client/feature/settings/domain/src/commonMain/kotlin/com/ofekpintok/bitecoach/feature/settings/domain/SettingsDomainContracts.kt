package com.ofekpintok.bitecoach.feature.settings.domain

import com.ofekpintok.bitecoach.feature.auth.api.SessionProvider
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType
import com.ofekpintok.bitecoach.feature.settings.api.LanguagePreferenceProvider
import com.ofekpintok.bitecoach.feature.settings.api.NotificationPreferences
import com.ofekpintok.bitecoach.feature.settings.api.NotificationTriggerOutcome
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import kotlinx.coroutines.flow.Flow

public interface SettingsRepository : LanguagePreferenceProvider {
    public fun observeNotificationPreferences(): Flow<NotificationPreferences>
    public suspend fun setSkippedMealsEnabled(enabled: Boolean): Result<Unit>
    public suspend fun setHydrationAlertsEnabled(enabled: Boolean): Result<Unit>
    public suspend fun setQuietHours(quietHours: QuietHours): Result<Unit>
    public suspend fun setAppLanguage(language: AppLanguage): Result<Unit>
    public suspend fun deleteAccount(): Result<Unit>
}

public class LogOutFromSettingsUseCase(
    private val sessionProvider: SessionProvider
) {
    public suspend operator fun invoke(): Result<Unit> = runCatching {
        sessionProvider.clearSession()
    }
}

public class DeleteAccountUseCase(
    private val settingsRepository: SettingsRepository,
    private val sessionProvider: SessionProvider
) {
    public suspend operator fun invoke(): Result<Unit> {
        val result = settingsRepository.deleteAccount()
        if (result.isSuccess) {
            sessionProvider.clearSession()
        }
        return result
    }
}

public interface MockNotificationTrigger {
    public suspend fun triggerMockNotification(type: CoachNotificationType): Result<NotificationTriggerOutcome>
}

public class QuietHoursEvaluator {

    public fun isValidTimeFormat(time: String): Boolean {
        if (!TIME_REGEX.matches(time)) return false
        val parts = time.split(":")
        val hour = parts[0].toIntOrNull() ?: return false
        val minute = parts[1].toIntOrNull() ?: return false
        return hour in 0..23 && minute in 0..59
    }

    public fun isQuietTime(
        quietHours: QuietHours,
        hour: Int,
        minute: Int
    ): Boolean {
        if (!isValidTimeFormat(quietHours.startTime) || !isValidTimeFormat(quietHours.endTime)) {
            return false
        }
        val currentMinutes = hour * 60 + minute
        val startParts = quietHours.startTime.split(":")
        val endParts = quietHours.endTime.split(":")
        val startMinutes = startParts[0].toInt() * 60 + startParts[1].toInt()
        val endMinutes = endParts[0].toInt() * 60 + endParts[1].toInt()

        return if (startMinutes <= endMinutes) {
            currentMinutes in startMinutes until endMinutes
        } else {
            // Wraps overnight (e.g. 22:00 to 08:00)
            currentMinutes >= startMinutes || currentMinutes < endMinutes
        }
    }

    public companion object {
        private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    }
}
