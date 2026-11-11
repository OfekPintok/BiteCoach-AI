package com.ofekpintok.bitecoach.feature.settings.data

import kotlinx.serialization.Serializable

@Serializable
public data class PatchUserSettingsRequestDto(
    val notificationPreferences: NotificationPreferencesDto? = null
)

@Serializable
public data class NotificationPreferencesDto(
    val skippedMealsEnabled: Boolean? = null,
    val hydrationAlertsEnabled: Boolean? = null,
    val quietHours: QuietHoursDto? = null
)

@Serializable
public data class QuietHoursDto(
    val startTime: String,
    val endTime: String
)
