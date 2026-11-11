package com.ofekpintok.bitecoach.feature.settings.data

import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType
import com.ofekpintok.bitecoach.feature.settings.domain.NotificationContent
import com.ofekpintok.bitecoach.feature.settings.domain.NotificationContentProvider

public class DefaultNotificationContentProvider : NotificationContentProvider {
    override fun getContent(type: CoachNotificationType): NotificationContent = when (type) {
        CoachNotificationType.SKIPPED_MEAL -> NotificationContent(
            title = "Time for a meal check-in?",
            body = "You haven't logged food in a while. Keep your streak on track!"
        )
        CoachNotificationType.HYDRATION_ALERT -> NotificationContent(
            title = "Hydration check 💧",
            body = "Remember to drink water to reach your daily goal."
        )
    }
}
