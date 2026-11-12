package com.ofekpintok.bitecoach.feature.settings.presentation

import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours

public data class SettingsUiState(
    val skippedMealsEnabled: Boolean = true,
    val hydrationAlertsEnabled: Boolean = true,
    val quietHours: QuietHours = QuietHours(),
    val isQuietHoursDialogOpen: Boolean = false,
    val selectedLanguage: AppLanguage = AppLanguage.SYSTEM
)

public typealias CoachNotificationsUiState = SettingsUiState
