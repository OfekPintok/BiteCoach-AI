package com.ofekpintok.bitecoach.feature.onboarding.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.feature.onboarding.api.NudgesChoice
import com.ofekpintok.bitecoach.feature.onboarding.domain.CompleteOnboardingUseCase
import com.ofekpintok.bitecoach.feature.onboarding.domain.OnboardingRepository
import com.ofekpintok.bitecoach.feature.onboarding.domain.RecordNudgesChoiceUseCase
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
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeOnboardingRepository : OnboardingRepository {
        val completed = MutableStateFlow(false)
        val nudges = MutableStateFlow(NudgesChoice.UNSET)
        override fun observeOnboardingCompleted(): Flow<Boolean> = completed
        override fun observeNudgesChoice(): Flow<NudgesChoice> = nudges
        override suspend fun markOnboardingCompleted() {
            completed.value = true
        }
        override suspend fun setNudgesChoice(choice: NudgesChoice) {
            nudges.value = choice
        }
    }

    private fun createViewModel(repo: FakeOnboardingRepository): OnboardingViewModel =
        OnboardingViewModel(
            completeOnboardingUseCase = CompleteOnboardingUseCase(repo),
            recordNudgesChoiceUseCase = RecordNudgesChoiceUseCase(repo),
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state starts at step 0 with showSkipButton true and isLastStep false`() = runTest(testDispatcher) {
        val repo = FakeOnboardingRepository()
        val viewModel = createViewModel(repo)

        val initial = viewModel.uiState.value
        assertEquals(0, initial.currentStep)
        assertTrue(initial.showSkipButton)
        assertFalse(initial.isLastStep)
    }

    @Test
    fun `NextStep advances from 0 to 1 to 2 and hides skip button on step 2`() = runTest(testDispatcher) {
        val repo = FakeOnboardingRepository()
        val viewModel = createViewModel(repo)

        viewModel.onAction(OnboardingAction.NextStep)
        assertEquals(1, viewModel.uiState.value.currentStep)
        assertTrue(viewModel.uiState.value.showSkipButton)
        assertFalse(viewModel.uiState.value.isLastStep)

        viewModel.onAction(OnboardingAction.NextStep)
        assertEquals(2, viewModel.uiState.value.currentStep)
        assertFalse(viewModel.uiState.value.showSkipButton)
        assertTrue(viewModel.uiState.value.isLastStep)
    }

    @Test
    fun `SkipToEnd persists DECLINED nudges choice and emits NavigateToAuth without RequestNotificationPermission`() = runTest(testDispatcher) {
        val repo = FakeOnboardingRepository()
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.onAction(OnboardingAction.SkipToEnd)
            advanceUntilIdle()

            assertEquals(OnboardingEffect.NavigateToAuth, awaitItem())
            assertTrue(repo.completed.value)
            assertEquals(NudgesChoice.DECLINED, repo.nudges.value)
            expectNoEvents()
        }
    }

    @Test
    fun `EnableSmartNudges emits RequestNotificationPermission, persists ENABLED choice, and emits NavigateToAuth`() = runTest(testDispatcher) {
        val repo = FakeOnboardingRepository()
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.onAction(OnboardingAction.EnableSmartNudges)
            advanceUntilIdle()

            assertEquals(OnboardingEffect.RequestNotificationPermission, awaitItem())
            assertEquals(OnboardingEffect.NavigateToAuth, awaitItem())
            assertTrue(repo.completed.value)
            assertEquals(NudgesChoice.ENABLED, repo.nudges.value)
            expectNoEvents()
        }
    }

    @Test
    fun `MaybeLater persists DECLINED choice and emits NavigateToAuth`() = runTest(testDispatcher) {
        val repo = FakeOnboardingRepository()
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.onAction(OnboardingAction.MaybeLater)
            advanceUntilIdle()

            assertEquals(OnboardingEffect.NavigateToAuth, awaitItem())
            assertTrue(repo.completed.value)
            assertEquals(NudgesChoice.DECLINED, repo.nudges.value)
            expectNoEvents()
        }
    }
}
