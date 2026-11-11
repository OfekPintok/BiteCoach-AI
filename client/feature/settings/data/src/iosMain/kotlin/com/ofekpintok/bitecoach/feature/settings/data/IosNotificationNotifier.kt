package com.ofekpintok.bitecoach.feature.settings.data

import com.ofekpintok.bitecoach.feature.settings.api.CoachNotification
import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier

public class IosNotificationNotifier : NotificationNotifier {
    override suspend fun postNotification(notification: CoachNotification): Result<Unit> {
        // Local notification delivery for iOS will be integrated via UNUserNotificationCenter in Epic 9.
        return Result.success(Unit)
    }

    override fun areNotificationsEnabled(): Boolean = false
}
