package com.ofekpintok.bitecoach.feature.settings.domain

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotification
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType
import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier
import com.ofekpintok.bitecoach.feature.settings.api.NotificationPreferences
import com.ofekpintok.bitecoach.feature.settings.api.NotificationTriggerOutcome
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MockNotificationTriggerTest {

    private class FakeSettingsRepository(
        initialPrefs: NotificationPreferences = NotificationPreferences()
    ) : SettingsRepository {
        val prefsFlow = MutableStateFlow(initialPrefs)
        val languageFlow = MutableStateFlow(AppLanguage.SYSTEM)

        override fun observeNotificationPreferences(): Flow<NotificationPreferences> = prefsFlow

        override fun observeAppLanguage(): Flow<AppLanguage> = languageFlow

        override suspend fun setSkippedMealsEnabled(enabled: Boolean): Result<Unit> {
            prefsFlow.value = prefsFlow.value.copy(skippedMealsEnabled = enabled)
            return Result.success(Unit)
        }

        override suspend fun setHydrationAlertsEnabled(enabled: Boolean): Result<Unit> {
            prefsFlow.value = prefsFlow.value.copy(hydrationAlertsEnabled = enabled)
            return Result.success(Unit)
        }

        override suspend fun setQuietHours(quietHours: QuietHours): Result<Unit> {
            prefsFlow.value = prefsFlow.value.copy(quietHours = quietHours)
            return Result.success(Unit)
        }

        override suspend fun setAppLanguage(language: AppLanguage): Result<Unit> {
            languageFlow.value = language
            return Result.success(Unit)
        }

        override suspend fun syncSettings(): Result<Unit> = Result.success(Unit)

        override suspend fun deleteAccount(): Result<Unit> = Result.success(Unit)
    }

    private class FakeNotificationNotifier : NotificationNotifier {
        val postedNotifications = mutableListOf<CoachNotification>()

        override suspend fun postNotification(notification: CoachNotification): Result<Unit> {
            postedNotifications.add(notification)
            return Result.success(Unit)
        }

        override fun areNotificationsEnabled(): Boolean = true
    }

    // 2026-11-10T14:30:00Z -> 14:30 (outside 22:00-08:00)
    private val afternoonMillis = Instant.parse("2026-11-10T14:30:00Z").toEpochMilliseconds()
    // 2026-11-10T23:30:00Z -> 23:30 (inside 22:00-08:00)
    private val nighttimeMillis = Instant.parse("2026-11-10T23:30:00Z").toEpochMilliseconds()
    private val utcTzProvider = TimeZoneProvider { TimeZone.UTC }

    private val fakeContentProvider = NotificationContentProvider { type ->
        NotificationContent(title = "Title for $type", body = "Body for $type")
    }

    @Test
    fun `triggerMockNotification posts notification when enabled and outside quiet hours`() = runTest {
        val repository = FakeSettingsRepository()
        val notifier = FakeNotificationNotifier()
        val trigger = DefaultMockNotificationTrigger(
            settingsRepository = repository,
            notificationNotifier = notifier,
            contentProvider = fakeContentProvider,
            clockProvider = ClockProvider { afternoonMillis },
            timeZoneProvider = utcTzProvider
        )

        val result = trigger.triggerMockNotification(CoachNotificationType.SKIPPED_MEAL)

        assertTrue(result.isSuccess)
        assertEquals(NotificationTriggerOutcome.POSTED, result.getOrNull())
        assertEquals(1, notifier.postedNotifications.size)
        assertEquals(CoachNotificationType.SKIPPED_MEAL, notifier.postedNotifications[0].type)
        assertEquals("Title for SKIPPED_MEAL", notifier.postedNotifications[0].title)
    }

    @Test
    fun `triggerMockNotification suppresses when corresponding toggle is disabled`() = runTest {
        val repository = FakeSettingsRepository(
            NotificationPreferences(skippedMealsEnabled = false)
        )
        val notifier = FakeNotificationNotifier()
        val trigger = DefaultMockNotificationTrigger(
            settingsRepository = repository,
            notificationNotifier = notifier,
            contentProvider = fakeContentProvider,
            clockProvider = ClockProvider { afternoonMillis },
            timeZoneProvider = utcTzProvider
        )

        val result = trigger.triggerMockNotification(CoachNotificationType.SKIPPED_MEAL)

        assertTrue(result.isSuccess)
        assertEquals(NotificationTriggerOutcome.SUPPRESSED_PREFERENCE_DISABLED, result.getOrNull())
        assertTrue(notifier.postedNotifications.isEmpty())
    }

    @Test
    fun `triggerMockNotification suppresses when current time is in quiet hours`() = runTest {
        val repository = FakeSettingsRepository(
            NotificationPreferences(
                skippedMealsEnabled = true,
                quietHours = QuietHours("22:00", "08:00")
            )
        )
        val notifier = FakeNotificationNotifier()
        val trigger = DefaultMockNotificationTrigger(
            settingsRepository = repository,
            notificationNotifier = notifier,
            contentProvider = fakeContentProvider,
            clockProvider = ClockProvider { nighttimeMillis },
            timeZoneProvider = utcTzProvider
        )

        val result = trigger.triggerMockNotification(CoachNotificationType.SKIPPED_MEAL)

        assertTrue(result.isSuccess)
        assertEquals(NotificationTriggerOutcome.SUPPRESSED_QUIET_HOURS, result.getOrNull())
        assertTrue(notifier.postedNotifications.isEmpty())
    }

    @Test
    fun `triggerMockNotification propagates failure when notificationNotifier fails`() = runTest {
        val repository = FakeSettingsRepository()
        val notifier = object : NotificationNotifier {
            override suspend fun postNotification(notification: CoachNotification): Result<Unit> =
                Result.failure(IllegalStateException("Notification dispatch failed"))

            override fun areNotificationsEnabled(): Boolean = true
        }
        val trigger = DefaultMockNotificationTrigger(
            settingsRepository = repository,
            notificationNotifier = notifier,
            contentProvider = fakeContentProvider,
            clockProvider = ClockProvider { afternoonMillis },
            timeZoneProvider = utcTzProvider
        )

        val result = trigger.triggerMockNotification(CoachNotificationType.SKIPPED_MEAL)

        assertTrue(result.isFailure)
        assertEquals("Notification dispatch failed", result.exceptionOrNull()?.message)
    }
}
