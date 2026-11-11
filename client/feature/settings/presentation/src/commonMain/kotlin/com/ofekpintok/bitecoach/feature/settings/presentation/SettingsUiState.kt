package com.ofekpintok.bitecoach.feature.settings.presentation

import com.ofekpintok.bitecoach.feature.settings.api.QuietHours

public data class CoachNotificationsUiState(
    val skippedMealsEnabled: Boolean = true,
    val hydrationAlertsEnabled: Boolean = true,
    val quietHours: QuietHours = QuietHours(),
    val isQuietHoursDialogOpen: Boolean = false,
    val errorMessage: String? = null
)
