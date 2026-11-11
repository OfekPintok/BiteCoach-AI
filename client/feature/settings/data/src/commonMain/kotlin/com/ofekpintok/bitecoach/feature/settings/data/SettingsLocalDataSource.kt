package com.ofekpintok.bitecoach.feature.settings.data

import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import com.ofekpintok.bitecoach.feature.settings.api.NotificationPreferences
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

public class SettingsLocalDataSource(
    private val preferencesStore: PreferencesStore
) {
    public fun observeNotificationPreferences(): Flow<NotificationPreferences> = combine(
        preferencesStore.observeString(KEY_SKIPPED_MEALS_ENABLED),
        preferencesStore.observeString(KEY_HYDRATION_ALERTS_ENABLED),
        preferencesStore.observeString(KEY_QUIET_HOURS_START),
        preferencesStore.observeString(KEY_QUIET_HOURS_END)
    ) { skipped, hydration, start, end ->
        NotificationPreferences(
            skippedMealsEnabled = skipped?.toBooleanStrictOrNull() ?: true,
            hydrationAlertsEnabled = hydration?.toBooleanStrictOrNull() ?: true,
            quietHours = QuietHours(
                startTime = start ?: QuietHours.DEFAULT_START_TIME,
                endTime = end ?: QuietHours.DEFAULT_END_TIME
            )
        )
    }.distinctUntilChanged()

    public suspend fun setSkippedMealsEnabled(enabled: Boolean) {
        preferencesStore.putString(KEY_SKIPPED_MEALS_ENABLED, enabled.toString())
    }

    public suspend fun setHydrationAlertsEnabled(enabled: Boolean) {
        preferencesStore.putString(KEY_HYDRATION_ALERTS_ENABLED, enabled.toString())
    }

    public suspend fun setQuietHours(quietHours: QuietHours) {
        preferencesStore.putString(KEY_QUIET_HOURS_START, quietHours.startTime)
        preferencesStore.putString(KEY_QUIET_HOURS_END, quietHours.endTime)
    }

    public suspend fun clearSettings() {
        preferencesStore.remove(KEY_SKIPPED_MEALS_ENABLED)
        preferencesStore.remove(KEY_HYDRATION_ALERTS_ENABLED)
        preferencesStore.remove(KEY_QUIET_HOURS_START)
        preferencesStore.remove(KEY_QUIET_HOURS_END)
    }

    public companion object {
        public const val KEY_SKIPPED_MEALS_ENABLED: String = "settings_skipped_meals_enabled_v1"
        public const val KEY_HYDRATION_ALERTS_ENABLED: String = "settings_hydration_alerts_enabled_v1"
        public const val KEY_QUIET_HOURS_START: String = "settings_quiet_hours_start_v1"
        public const val KEY_QUIET_HOURS_END: String = "settings_quiet_hours_end_v1"
    }
}
