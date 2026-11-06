package com.ofekpintok.bitecoach.feature.onboarding.data

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.feature.onboarding.api.NudgesChoice
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingRepositoryImplTest {

    @Test
    fun `observeOnboardingCompleted emits false initially and true after markOnboardingCompleted`() = runTest {
        val store = InMemoryPreferencesStore()
        val repository = OnboardingRepositoryImpl(OnboardingLocalDataSource(store))

        repository.observeOnboardingCompleted().test {
            assertFalse(awaitItem())

            repository.markOnboardingCompleted()
            assertTrue(awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeNudgesChoice emits UNSET initially and persists ENABLED and DECLINED`() = runTest {
        val store = InMemoryPreferencesStore()
        val repository = OnboardingRepositoryImpl(OnboardingLocalDataSource(store))

        repository.observeNudgesChoice().test {
            assertEquals(NudgesChoice.UNSET, awaitItem())

            repository.setNudgesChoice(NudgesChoice.ENABLED)
            assertEquals(NudgesChoice.ENABLED, awaitItem())

            repository.setNudgesChoice(NudgesChoice.DECLINED)
            assertEquals(NudgesChoice.DECLINED, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }
}
