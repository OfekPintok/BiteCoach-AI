package com.ofekpintok.bitecoach.feature.settings.data

import com.ofekpintok.bitecoach.feature.settings.api.CoachNotification
import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier

public class RecordingNotificationNotifier : NotificationNotifier {
    private val _notifications = mutableListOf<CoachNotification>()
    public val notifications: List<CoachNotification> get() = _notifications

    override suspend fun postNotification(notification: CoachNotification): Result<Unit> {
        _notifications.add(notification)
        return Result.success(Unit)
    }

    override fun areNotificationsEnabled(): Boolean = true
}
