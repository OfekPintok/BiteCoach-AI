package com.ofekpintok.bitecoach.feature.settings.api

public data class QuietHours(
    val startTime: String = DEFAULT_START_TIME,
    val endTime: String = DEFAULT_END_TIME
) {
    public companion object {
        public const val DEFAULT_START_TIME: String = "22:00"
        public const val DEFAULT_END_TIME: String = "08:00"
    }
}

public data class NotificationPreferences(
    val skippedMealsEnabled: Boolean = true,
    val hydrationAlertsEnabled: Boolean = true,
    val quietHours: QuietHours = QuietHours()
)

public enum class CoachNotificationType {
    SKIPPED_MEAL,
    HYDRATION_ALERT
}

public data class CoachNotification(
    val id: String,
    val type: CoachNotificationType,
    val title: String,
    val body: String,
    val deeplinkDate: String? = null,
    val timestampMillis: Long
)

public enum class NotificationTriggerOutcome {
    POSTED,
    SUPPRESSED_PREFERENCE_DISABLED,
    SUPPRESSED_QUIET_HOURS
}

public interface NotificationNotifier {
    public suspend fun postNotification(notification: CoachNotification): Result<Unit>
    public fun areNotificationsEnabled(): Boolean
}

public fun interface SettingsCacheCleaner {
    public suspend fun clearSettingsCache()
}
