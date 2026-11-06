package com.ofekpintok.bitecoach.feature.onboarding.domain

import app.cash.turbine.test
import com.ofekpintok.bitecoach.feature.onboarding.api.NudgesChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingDomainTest {

    private class FakeOnboardingRepository : OnboardingRepository {
        val completed = MutableStateFlow(false)
        val nudgesChoice = MutableStateFlow(NudgesChoice.UNSET)

        override fun observeOnboardingCompleted(): Flow<Boolean> = completed
        override fun observeNudgesChoice(): Flow<NudgesChoice> = nudgesChoice

        override suspend fun markOnboardingCompleted() {
            completed.value = true
        }

        override suspend fun setNudgesChoice(choice: NudgesChoice) {
            nudgesChoice.value = choice
        }
    }

    @Test
    fun `CompleteOnboardingUseCase marks onboarding completed`() = runTest {
        val repo = FakeOnboardingRepository()
        val observeUseCase = ObserveOnboardingStateUseCase(repo)
        val completeUseCase = CompleteOnboardingUseCase(repo)

        observeUseCase.observeCompleted().test {
            assertFalse(awaitItem())
            completeUseCase()
            assertTrue(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `RecordNudgesChoiceUseCase maps granted to ENABLED and false or decline to DECLINED`() = runTest {
        val repo = FakeOnboardingRepository()
        val observeUseCase = ObserveOnboardingStateUseCase(repo)
        val recordUseCase = RecordNudgesChoiceUseCase(repo)

        observeUseCase.observeNudgesChoice().test {
            assertEquals(NudgesChoice.UNSET, awaitItem())

            recordUseCase(granted = true)
            assertEquals(NudgesChoice.ENABLED, awaitItem())

            recordUseCase(granted = false)
            assertEquals(NudgesChoice.DECLINED, awaitItem())

            recordUseCase(granted = true)
            assertEquals(NudgesChoice.ENABLED, awaitItem())

            recordUseCase.decline()
            assertEquals(NudgesChoice.DECLINED, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }
}
