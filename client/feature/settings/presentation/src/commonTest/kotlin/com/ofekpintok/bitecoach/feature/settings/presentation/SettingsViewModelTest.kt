package com.ofekpintok.bitecoach.feature.settings.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.testing.TestDispatcherProvider
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType
import com.ofekpintok.bitecoach.feature.settings.api.NotificationPreferences
import com.ofekpintok.bitecoach.feature.settings.api.NotificationTriggerOutcome
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import com.ofekpintok.bitecoach.feature.settings.domain.MockNotificationTrigger
import com.ofekpintok.bitecoach.feature.settings.domain.QuietHoursEvaluator
import com.ofekpintok.bitecoach.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = TestDispatcherProvider(testDispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeSettingsRepository : SettingsRepository {
        val prefsFlow = MutableStateFlow(NotificationPreferences())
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
    }

    private class FakeMockNotificationTrigger : MockNotificationTrigger {
        var triggeredType: CoachNotificationType? = null
        var outcomeToReturn: NotificationTriggerOutcome = NotificationTriggerOutcome.POSTED

        override suspend fun triggerMockNotification(type: CoachNotificationType): Result<NotificationTriggerOutcome> {
            triggeredType = type
            return Result.success(outcomeToReturn)
        }
    }

    @Test
    fun `initial uiState reflects repository flow including language`() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val trigger = FakeMockNotificationTrigger()
        val vm = SettingsViewModel(repo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.skippedMealsEnabled)
            assertTrue(initial.hydrationAlertsEnabled)
            assertEquals("22:00", initial.quietHours.startTime)
            assertEquals("08:00", initial.quietHours.endTime)
            assertFalse(initial.isQuietHoursDialogOpen)
            assertEquals(AppLanguage.SYSTEM, initial.selectedLanguage)
        }
    }

    @Test
    fun `toggle actions invoke repository and update state`() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val trigger = FakeMockNotificationTrigger()
        val vm = SettingsViewModel(repo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.uiState.test {
            awaitItem() // initial

            vm.onAction(SettingsAction.ToggleSkippedMeals(false))
            advanceUntilIdle()
            val stateAfterSkipped = awaitItem()
            assertFalse(stateAfterSkipped.skippedMealsEnabled)
            assertTrue(stateAfterSkipped.hydrationAlertsEnabled)

            vm.onAction(SettingsAction.ToggleHydrationAlerts(false))
            advanceUntilIdle()
            val stateAfterHydration = awaitItem()
            assertFalse(stateAfterHydration.hydrationAlertsEnabled)
        }
    }

    @Test
    fun `selectLanguage updates repository and uiState`() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val trigger = FakeMockNotificationTrigger()
        val vm = SettingsViewModel(repo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.uiState.test {
            awaitItem() // initial SYSTEM

            vm.onAction(SettingsAction.SelectLanguage(AppLanguage.HEBREW))
            advanceUntilIdle()
            val stateAfterHebrew = awaitItem()
            assertEquals(AppLanguage.HEBREW, stateAfterHebrew.selectedLanguage)

            vm.onAction(SettingsAction.SelectLanguage(AppLanguage.ENGLISH))
            advanceUntilIdle()
            val stateAfterEnglish = awaitItem()
            assertEquals(AppLanguage.ENGLISH, stateAfterEnglish.selectedLanguage)
        }
    }

    @Test
    fun `selectLanguage failure emits ShowSnackbar error effect`() = runTest(testDispatcher) {
        val failingRepo = object : SettingsRepository {
            override fun observeNotificationPreferences(): Flow<NotificationPreferences> =
                MutableStateFlow(NotificationPreferences())
            override fun observeAppLanguage(): Flow<AppLanguage> =
                MutableStateFlow(AppLanguage.SYSTEM)
            override suspend fun setSkippedMealsEnabled(enabled: Boolean): Result<Unit> = Result.success(Unit)
            override suspend fun setHydrationAlertsEnabled(enabled: Boolean): Result<Unit> = Result.success(Unit)
            override suspend fun setQuietHours(quietHours: QuietHours): Result<Unit> = Result.success(Unit)
            override suspend fun setAppLanguage(language: AppLanguage): Result<Unit> =
                Result.failure(IllegalStateException("Server unreachable"))
            override suspend fun syncSettings(): Result<Unit> = Result.success(Unit)
        }
        val trigger = FakeMockNotificationTrigger()
        val vm = SettingsViewModel(failingRepo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.effects.test {
            vm.onAction(SettingsAction.SelectLanguage(AppLanguage.HEBREW))
            advanceUntilIdle()
            val effect = awaitItem()
            assertTrue(effect is SettingsEffect.ShowSnackbar)
            val msg = effect.message
            assertTrue(msg is SettingsSnackbarMessage.Error)
            assertEquals("Server unreachable", msg.message)
        }
    }

    @Test
    fun `open and dismiss dialog actions update isQuietHoursDialogOpen`() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val trigger = FakeMockNotificationTrigger()
        val vm = SettingsViewModel(repo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.uiState.test {
            awaitItem() // initial false

            vm.onAction(SettingsAction.OpenQuietHoursDialog)
            advanceUntilIdle()
            assertTrue(awaitItem().isQuietHoursDialogOpen)

            vm.onAction(SettingsAction.DismissQuietHoursDialog)
            advanceUntilIdle()
            assertFalse(awaitItem().isQuietHoursDialogOpen)
        }
    }

    @Test
    fun `save quiet hours with invalid time emits snackbar and does not save`() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val trigger = FakeMockNotificationTrigger()
        val vm = SettingsViewModel(repo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.effects.test {
            vm.onAction(SettingsAction.SaveQuietHours("invalid", "08:00"))
            advanceUntilIdle()
            val effect = awaitItem()
            assertTrue(effect is SettingsEffect.ShowSnackbar)
            assertEquals(SettingsSnackbarMessage.InvalidTimeFormat, effect.message)
            assertEquals("22:00", repo.prefsFlow.value.quietHours.startTime)
        }
    }

    @Test
    fun `save quiet hours with valid time updates repository and closes dialog`() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val trigger = FakeMockNotificationTrigger()
        val vm = SettingsViewModel(repo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.uiState.test {
            awaitItem() // initial

            vm.onAction(SettingsAction.OpenQuietHoursDialog)
            advanceUntilIdle()
            awaitItem() // open

            vm.onAction(SettingsAction.SaveQuietHours("23:00", "07:00"))
            advanceUntilIdle()
            val savedState = awaitItem()
            assertEquals("23:00", savedState.quietHours.startTime)
            assertEquals("07:00", savedState.quietHours.endTime)
            assertFalse(savedState.isQuietHoursDialogOpen)
        }
    }

    @Test
    fun `trigger mock notification emits snackbar with outcome`() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val trigger = FakeMockNotificationTrigger()
        trigger.outcomeToReturn = NotificationTriggerOutcome.POSTED
        val vm = SettingsViewModel(repo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.effects.test {
            vm.onAction(SettingsAction.TriggerMockNotification(CoachNotificationType.SKIPPED_MEAL))
            advanceUntilIdle()
            val effect = awaitItem()
            assertTrue(effect is SettingsEffect.ShowSnackbar)
            assertEquals(SettingsSnackbarMessage.NudgeDispatched, effect.message)
        }
    }

    @Test
    fun `toggle failure emits ShowSnackbar error effect`() = runTest(testDispatcher) {
        val failingRepo = object : SettingsRepository {
            override fun observeNotificationPreferences(): Flow<NotificationPreferences> =
                MutableStateFlow(NotificationPreferences())
            override fun observeAppLanguage(): Flow<AppLanguage> =
                MutableStateFlow(AppLanguage.SYSTEM)
            override suspend fun setSkippedMealsEnabled(enabled: Boolean): Result<Unit> =
                Result.failure(IllegalStateException("Network failure"))
            override suspend fun setHydrationAlertsEnabled(enabled: Boolean): Result<Unit> =
                Result.failure(IllegalStateException("Network failure"))
            override suspend fun setQuietHours(quietHours: QuietHours): Result<Unit> =
                Result.failure(IllegalStateException("Network failure"))
            override suspend fun setAppLanguage(language: AppLanguage): Result<Unit> = Result.success(Unit)
            override suspend fun syncSettings(): Result<Unit> = Result.success(Unit)
        }
        val trigger = FakeMockNotificationTrigger()
        val vm = SettingsViewModel(failingRepo, trigger, QuietHoursEvaluator(), dispatchers)

        vm.effects.test {
            vm.onAction(SettingsAction.ToggleSkippedMeals(false))
            advanceUntilIdle()
            val effect = awaitItem()
            assertTrue(effect is SettingsEffect.ShowSnackbar)
            val msg = effect.message
            assertTrue(msg is SettingsSnackbarMessage.Error)
            assertEquals("Network failure", msg.message)
        }
    }
}
