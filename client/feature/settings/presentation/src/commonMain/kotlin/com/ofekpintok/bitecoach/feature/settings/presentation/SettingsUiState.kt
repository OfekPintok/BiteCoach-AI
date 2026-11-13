package com.ofekpintok.bitecoach.feature.settings.presentation

import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours

public data class SettingsAccountState(
    val email: String = "",
    val initials: String = "",
    val authProvider: AuthProvider = AuthProvider.EMAIL
)

public data class SettingsUiState(
    val skippedMealsEnabled: Boolean = true,
    val hydrationAlertsEnabled: Boolean = true,
    val quietHours: QuietHours = QuietHours(),
    val isQuietHoursDialogOpen: Boolean = false,
    val selectedLanguage: AppLanguage = AppLanguage.SYSTEM,
    val account: SettingsAccountState? = null,
    val isDeleteDialogOpen: Boolean = false,
    val isDeletingAccount: Boolean = false
)

public typealias CoachNotificationsUiState = SettingsUiState
