package com.ofekpintok.bitecoach.feature.settings.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotification
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType
import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier

public data class NotificationChannelStrings(
    val skippedMealsName: String = "Meal Reminders",
    val skippedMealsDescription: String = "Proactive reminders when meals are skipped",
    val hydrationName: String = "Hydration Alerts",
    val hydrationDescription: String = "Reminders to stay hydrated and hit daily water goals"
)

public class AndroidNotificationNotifier(
    private val context: Context,
    private val channelStrings: NotificationChannelStrings = NotificationChannelStrings()
) : NotificationNotifier {

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val skippedMealsChannel = NotificationChannel(
                CHANNEL_SKIPPED_MEALS,
                channelStrings.skippedMealsName,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = channelStrings.skippedMealsDescription
            }

            val hydrationChannel = NotificationChannel(
                CHANNEL_HYDRATION,
                channelStrings.hydrationName,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = channelStrings.hydrationDescription
            }

            notificationManager.createNotificationChannel(skippedMealsChannel)
            notificationManager.createNotificationChannel(hydrationChannel)
        }
    }

    override suspend fun postNotification(notification: CoachNotification): Result<Unit> {
        return try {
            val channelId = when (notification.type) {
                CoachNotificationType.SKIPPED_MEAL -> CHANNEL_SKIPPED_MEALS
                CoachNotificationType.HYDRATION_ALERT -> CHANNEL_HYDRATION
            }

            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent().apply {
                    setPackage(context.packageName)
                }
            launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            notification.deeplinkDate?.let { launchIntent.putExtra(EXTRA_DEEPLINK_DATE, it) }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notification.id.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(notification.title)
                .setContentText(notification.body)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            val notificationManager = NotificationManagerCompat.from(context)
            if (areNotificationsEnabled()) {
                try {
                    notificationManager.notify(notification.id.hashCode(), builder.build())
                } catch (_: SecurityException) {
                    // OS permission revoked
                }
            }
            Result.success(Unit)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun areNotificationsEnabled(): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    public companion object {
        public const val CHANNEL_SKIPPED_MEALS: String = "bitecoach_skipped_meals"
        public const val CHANNEL_HYDRATION: String = "bitecoach_hydration"
        public const val EXTRA_DEEPLINK_DATE: String = "extra_deeplink_date"
    }
}
