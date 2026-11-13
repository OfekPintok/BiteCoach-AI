package com.ofekpintok.bitecoach.feature.settings.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.testing.TestDispatcherProvider
import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.auth.api.Session
import com.ofekpintok.bitecoach.feature.auth.api.SessionProvider
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import com.ofekpintok.bitecoach.feature.profile.api.UserSummaryProvider
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType
import com.ofekpintok.bitecoach.feature.settings.api.NotificationPreferences
import com.ofekpintok.bitecoach.feature.settings.api.NotificationTriggerOutcome
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import com.ofekpintok.bitecoach.feature.settings.domain.DeleteAccountUseCase
import com.ofekpintok.bitecoach.feature.settings.domain.LogOutFromSettingsUseCase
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
        var deleteAccountResult: Result<Unit> = Result.success(Unit)
        var deleteAccountCallCount = 0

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

        override suspend fun deleteAccount(): Result<Unit> {
            deleteAccountCallCount++
            return deleteAccountResult
        }
    }

    private class FakeSessionProvider : SessionProvider {
        val sessionFlow = MutableStateFlow<Session?>(null)
        var clearSessionCallCount = 0

        override fun observeSession(): Flow<Session?> = sessionFlow

        override suspend fun clearSession() {
            clearSessionCallCount++
            sessionFlow.value = null
        }
    }

    private class FakeUserSummaryProvider : UserSummaryProvider {
        val userSummaryFlow = MutableStateFlow<UserSummary?>(null)

        override fun observeUserSummary(): Flow<UserSummary?> = userSummaryFlow
    }

    private class FakeMockNotificationTrigger : MockNotificationTrigger {
        var triggeredType: CoachNotificationType? = null
        var outcomeToReturn: NotificationTriggerOutcome = NotificationTriggerOutcome.POSTED

        override suspend fun triggerMockNotification(type: CoachNotificationType): Result<NotificationTriggerOutcome> {
            triggeredType = type
            return Result.success(outcomeToReturn)
        }
    }

    private fun createViewModel(
        repository: SettingsRepository = FakeSettingsRepository(),
        mockNotificationTrigger: MockNotificationTrigger = FakeMockNotificationTrigger(),
        userSummaryProvider: UserSummaryProvider = FakeUserSummaryProvider(),
        sessionProvider: SessionProvider = FakeSessionProvider(),
        deleteAccountUseCase: DeleteAccountUseCase = DeleteAccountUseCase(repository, sessionProvider),
        logOutUseCase: LogOutFromSettingsUseCase = LogOutFromSettingsUseCase(sessionProvider)
    ): SettingsViewModel = SettingsViewModel(
        settingsRepository = repository,
        mockNotificationTrigger = mockNotificationTrigger,
        userSummaryProvider = userSummaryProvider,
        sessionProvider = sessionProvider,
        logOutUseCase = logOutUseCase,
        deleteAccountUseCase = deleteAccountUseCase,
        quietHoursEvaluator = QuietHoursEvaluator(),
        dispatcherProvider = dispatchers
    )

    @Test
    fun `initial uiState reflects repository flow including language`() = runTest(testDispatcher) {
        val repo = FakeSettingsRepository()
        val trigger = FakeMockNotificationTrigger()
        val vm = createViewModel(repository = repo, mockNotificationTrigger = trigger)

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
        val vm = createViewModel(repository = repo, mockNotificationTrigger = trigger)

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
        val vm = createViewModel(repository = repo, mockNotificationTrigger = trigger)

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
            override suspend fun deleteAccount(): Result<Unit> = Result.success(Unit)
        }
        val trigger = FakeMockNotificationTrigger()
        val vm = createViewModel(repository = failingRepo, mockNotificationTrigger = trigger)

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
        val vm = createViewModel(repository = repo, mockNotificationTrigger = trigger)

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
        val vm = createViewModel(repository = repo, mockNotificationTrigger = trigger)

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
        val vm = createViewModel(repository = repo, mockNotificationTrigger = trigger)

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
        val vm = createViewModel(repository = repo, mockNotificationTrigger = trigger)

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
            override suspend fun deleteAccount(): Result<Unit> = Result.failure(IllegalStateException("Network failure"))
        }
        val trigger = FakeMockNotificationTrigger()
        val vm = createViewModel(repository = failingRepo, mockNotificationTrigger = trigger)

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

    @Test
    fun `account state combines session and userSummary`() = runTest(testDispatcher) {
        val sessionProvider = FakeSessionProvider()
        val userSummaryProvider = FakeUserSummaryProvider()
        val vm = createViewModel(
            sessionProvider = sessionProvider,
            userSummaryProvider = userSummaryProvider
        )

        vm.uiState.test {
            val initial = awaitItem()
            assertEquals(null, initial.account)

            sessionProvider.sessionFlow.value = Session(
                userId = "u1",
                email = "user@test.com",
                accessToken = "token123",
                authProvider = AuthProvider.EMAIL
            )
            userSummaryProvider.userSummaryFlow.value = UserSummary(
                id = "u1",
                name = "Ofek P",
                email = "user@test.com"
            )
            advanceUntilIdle()

            val updated = awaitItem()
            val account = kotlin.test.assertNotNull(updated.account)
            assertEquals("user@test.com", account.email)
            assertEquals("OP", account.initials)
            assertEquals(AuthProvider.EMAIL, account.authProvider)
        }
    }

    @Test
    fun `ClickLogOut invokes logOutUseCase and emits NavigateToAuth`() = runTest(testDispatcher) {
        val sessionProvider = FakeSessionProvider()
        val vm = createViewModel(sessionProvider = sessionProvider)

        vm.effects.test {
            vm.onAction(SettingsAction.ClickLogOut)
            advanceUntilIdle()

            val effect = awaitItem()
            assertEquals(SettingsEffect.NavigateToAuth, effect)
            assertEquals(1, sessionProvider.clearSessionCallCount)
        }
    }

    @Test
    fun `ClickDeleteAccount and DismissDeleteAccountDialog toggle isDeleteDialogOpen`() = runTest(testDispatcher) {
        val vm = createViewModel()

        vm.uiState.test {
            val initial = awaitItem()
            assertFalse(initial.isDeleteDialogOpen)

            vm.onAction(SettingsAction.ClickDeleteAccount)
            advanceUntilIdle()
            val opened = awaitItem()
            assertTrue(opened.isDeleteDialogOpen)

            vm.onAction(SettingsAction.DismissDeleteAccountDialog)
            advanceUntilIdle()
            val dismissed = awaitItem()
            assertFalse(dismissed.isDeleteDialogOpen)
        }
    }

    @Test
    fun `ConfirmDeleteAccount on success calls deleteAccount and emits NavigateToAuth`() = runTest(testDispatcher) {
        val sessionProvider = FakeSessionProvider()
        val repo = FakeSettingsRepository().apply {
            deleteAccountResult = Result.success(Unit)
        }
        val vm = createViewModel(repository = repo, sessionProvider = sessionProvider)

        vm.uiState.test {
            awaitItem() // initial

            vm.onAction(SettingsAction.ClickDeleteAccount)
            advanceUntilIdle()
            awaitItem() // dialog opened

            vm.effects.test {
                vm.onAction(SettingsAction.ConfirmDeleteAccount)
                advanceUntilIdle()

                val effect = awaitItem()
                assertEquals(SettingsEffect.NavigateToAuth, effect)
                assertEquals(1, repo.deleteAccountCallCount)
                assertEquals(1, sessionProvider.clearSessionCallCount)
            }

            val deletingState = awaitItem()
            assertTrue(deletingState.isDeletingAccount)

            val finalState = awaitItem()
            assertFalse(finalState.isDeleteDialogOpen)
            assertFalse(finalState.isDeletingAccount)
        }
    }

    @Test
    fun `ConfirmDeleteAccount on failure resets isDeletingAccount and emits error snackbar`() = runTest(testDispatcher) {
        val sessionProvider = FakeSessionProvider()
        val repo = FakeSettingsRepository().apply {
            deleteAccountResult = Result.failure(IllegalStateException("Deletion failed"))
        }
        val vm = createViewModel(repository = repo, sessionProvider = sessionProvider)

        vm.effects.test {
            vm.onAction(SettingsAction.ConfirmDeleteAccount)
            advanceUntilIdle()

            val effect = awaitItem()
            assertTrue(effect is SettingsEffect.ShowSnackbar)
            val msg = effect.message
            assertTrue(msg is SettingsSnackbarMessage.Error)
            assertEquals("Deletion failed", msg.message)
            assertEquals(1, repo.deleteAccountCallCount)
            assertEquals(0, sessionProvider.clearSessionCallCount)
        }

        assertFalse(vm.uiState.value.isDeletingAccount)
    }

    @Test
    fun `OpenUri emits OpenUri effect with uri`() = runTest(testDispatcher) {
        val vm = createViewModel()

        vm.effects.test {
            vm.onAction(SettingsAction.OpenUri("mailto:support@bitecoach.ai"))
            advanceUntilIdle()

            val effect = awaitItem()
            assertEquals(SettingsEffect.OpenUri("mailto:support@bitecoach.ai"), effect)
        }
    }
}
