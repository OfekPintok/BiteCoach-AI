package com.ofekpintok.bitecoach.feature.settings.presentation

import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType

public sealed interface SettingsAction {
    public data class SelectLanguage(val language: AppLanguage) : SettingsAction
    public data class ToggleSkippedMeals(val enabled: Boolean) : SettingsAction
    public data class ToggleHydrationAlerts(val enabled: Boolean) : SettingsAction
    public data object OpenQuietHoursDialog : SettingsAction
    public data object DismissQuietHoursDialog : SettingsAction
    public data class SaveQuietHours(val startTime: String, val endTime: String) : SettingsAction
    public data class TriggerMockNotification(val type: CoachNotificationType) : SettingsAction
    public data object ClickLogOut : SettingsAction
    public data object ClickDeleteAccount : SettingsAction
    public data object DismissDeleteAccountDialog : SettingsAction
    public data object ConfirmDeleteAccount : SettingsAction
    public data class OpenUri(val uri: String) : SettingsAction
}
