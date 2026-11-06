package com.ofekpintok.bitecoach.navigation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.navigation.AuthKey
import com.ofekpintok.bitecoach.core.navigation.LogKey
import com.ofekpintok.bitecoach.core.navigation.OnboardingKey
import com.ofekpintok.bitecoach.core.navigation.ProfileKey
import com.ofekpintok.bitecoach.core.navigation.ProfileMode
import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.auth.api.Session
import com.ofekpintok.bitecoach.feature.auth.api.SessionProvider
import com.ofekpintok.bitecoach.feature.onboarding.api.NudgesChoice
import com.ofekpintok.bitecoach.feature.onboarding.api.OnboardingStateProvider
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppStartResolverTest {

    private class FakeOnboardingStateProvider(initialCompleted: Boolean) : OnboardingStateProvider {
        val completed = MutableStateFlow(initialCompleted)
        override fun observeOnboardingCompleted(): Flow<Boolean> = completed
        override fun observeNudgesChoice(): Flow<NudgesChoice> = MutableStateFlow(NudgesChoice.UNSET)
    }

    private class FakeSessionProvider(initialSession: Session?) : SessionProvider {
        val session = MutableStateFlow(initialSession)
        override fun observeSession(): Flow<Session?> = session
        override suspend fun clearSession() {
            session.value = null
        }
    }

    private class FakeDailyGoalsProvider(initialConfigured: Boolean) : DailyGoalsProvider {
        val configured = MutableStateFlow(initialConfigured)
        override fun observeDailyGoals(): Flow<DailyGoals?> = MutableStateFlow(null)
        override fun observeGoalsConfigured(): Flow<Boolean> = configured
    }

    private val testSession = Session(
        userId = "usr_1",
        email = "alex@bitecoach.ai",
        accessToken = "tok_1",
        authProvider = AuthProvider.EMAIL,
    )

    @Test
    fun `emits OnboardingKey when onboardingCompleted is false regardless of session or goalsConfigured`() = runTest {
        val resolver = AppStartResolver(
            onboardingStateProvider = FakeOnboardingStateProvider(false),
            sessionProvider = FakeSessionProvider(testSession),
            dailyGoalsProvider = FakeDailyGoalsProvider(true),
        )
        resolver.observeStartDestination().test {
            assertEquals(OnboardingKey, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits AuthKey when onboardingCompleted is true and session is null`() = runTest {
        val resolver = AppStartResolver(
            onboardingStateProvider = FakeOnboardingStateProvider(true),
            sessionProvider = FakeSessionProvider(null),
            dailyGoalsProvider = FakeDailyGoalsProvider(true),
        )
        resolver.observeStartDestination().test {
            assertEquals(AuthKey(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits ProfileKey ONBOARDING when onboardingCompleted is true, session is non-null, and goalsConfigured is false`() = runTest {
        val resolver = AppStartResolver(
            onboardingStateProvider = FakeOnboardingStateProvider(true),
            sessionProvider = FakeSessionProvider(testSession),
            dailyGoalsProvider = FakeDailyGoalsProvider(false),
        )
        resolver.observeStartDestination().test {
            assertEquals(ProfileKey(ProfileMode.ONBOARDING), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits LogKey when onboardingCompleted is true, session is non-null, and goalsConfigured is true`() = runTest {
        val resolver = AppStartResolver(
            onboardingStateProvider = FakeOnboardingStateProvider(true),
            sessionProvider = FakeSessionProvider(testSession),
            dailyGoalsProvider = FakeDailyGoalsProvider(true),
        )
        resolver.observeStartDestination().test {
            assertEquals(LogKey(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `transitions reactively through OnboardingKey to AuthKey to ProfileKey ONBOARDING to LogKey and back to AuthKey on logout`() = runTest {
        val onboarding = FakeOnboardingStateProvider(false)
        val session = FakeSessionProvider(null)
        val goals = FakeDailyGoalsProvider(false)
        val resolver = AppStartResolver(onboarding, session, goals)

        resolver.observeStartDestination().test {
            assertEquals(OnboardingKey, awaitItem())

            onboarding.completed.value = true
            assertEquals(AuthKey(), awaitItem())

            session.session.value = testSession
            assertEquals(ProfileKey(ProfileMode.ONBOARDING), awaitItem())

            goals.configured.value = true
            assertEquals(LogKey(), awaitItem())

            // Logout clears session and goalsConfigured
            session.session.value = null
            goals.configured.value = false
            assertEquals(AuthKey(), awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }
}
