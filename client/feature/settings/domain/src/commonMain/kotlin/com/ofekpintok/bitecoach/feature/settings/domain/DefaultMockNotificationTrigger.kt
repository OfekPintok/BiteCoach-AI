package com.ofekpintok.bitecoach.feature.settings.domain

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotification
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType
import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier
import com.ofekpintok.bitecoach.feature.settings.api.NotificationTriggerOutcome
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

public class DefaultMockNotificationTrigger(
    private val settingsRepository: SettingsRepository,
    private val notificationNotifier: NotificationNotifier,
    private val contentProvider: NotificationContentProvider,
    private val quietHoursEvaluator: QuietHoursEvaluator = QuietHoursEvaluator(),
    private val clockProvider: ClockProvider = ClockProvider { kotlin.time.Clock.System.now().toEpochMilliseconds() },
    private val timeZoneProvider: TimeZoneProvider = TimeZoneProvider { TimeZone.currentSystemDefault() }
) : MockNotificationTrigger {

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun triggerMockNotification(type: CoachNotificationType): Result<NotificationTriggerOutcome> {
        return try {
            val prefs = settingsRepository.observeNotificationPreferences().first()

            val isEnabled = when (type) {
                CoachNotificationType.SKIPPED_MEAL -> prefs.skippedMealsEnabled
                CoachNotificationType.HYDRATION_ALERT -> prefs.hydrationAlertsEnabled
            }

            if (!isEnabled) {
                return Result.success(NotificationTriggerOutcome.SUPPRESSED_PREFERENCE_DISABLED)
            }

            val nowMillis = clockProvider.nowEpochMillis()
            val tz = timeZoneProvider.currentTimeZone()
            val localDateTime = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(tz)

            val inQuietHours = quietHoursEvaluator.isQuietTime(
                quietHours = prefs.quietHours,
                hour = localDateTime.hour,
                minute = localDateTime.minute
            )

            if (inQuietHours) {
                return Result.success(NotificationTriggerOutcome.SUPPRESSED_QUIET_HOURS)
            }

            val content = contentProvider.getContent(type)

            val notification = CoachNotification(
                id = Uuid.random().toString(),
                type = type,
                title = content.title,
                body = content.body,
                deeplinkDate = localDateTime.date.toString(),
                timestampMillis = nowMillis
            )

            val postResult = notificationNotifier.postNotification(notification)
            postResult.getOrThrow()
            Result.success(NotificationTriggerOutcome.POSTED)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
