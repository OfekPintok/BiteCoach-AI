package com.ofekpintok.bitecoach.feature.settings.domain

import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType

public data class NotificationContent(
    val title: String,
    val body: String
)

public fun interface NotificationContentProvider {
    public fun getContent(type: CoachNotificationType): NotificationContent
}
