package com.ofekpintok.bitecoach.navigation

import com.ofekpintok.bitecoach.core.navigation.AuthKey
import com.ofekpintok.bitecoach.core.navigation.LogKey
import com.ofekpintok.bitecoach.core.navigation.NavKey
import com.ofekpintok.bitecoach.core.navigation.OnboardingKey
import com.ofekpintok.bitecoach.core.navigation.ProfileKey
import com.ofekpintok.bitecoach.core.navigation.ProfileMode
import com.ofekpintok.bitecoach.feature.auth.api.SessionProvider
import com.ofekpintok.bitecoach.feature.onboarding.api.OnboardingStateProvider
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

public class AppStartResolver(
    private val onboardingStateProvider: OnboardingStateProvider,
    private val sessionProvider: SessionProvider,
    private val dailyGoalsProvider: DailyGoalsProvider,
) {
    public fun observeStartDestination(): Flow<NavKey> = combine(
        onboardingStateProvider.observeOnboardingCompleted(),
        sessionProvider.observeSession(),
        dailyGoalsProvider.observeGoalsConfigured(),
    ) { onboardingCompleted, session, goalsConfigured ->
        when {
            !onboardingCompleted -> OnboardingKey
            session == null -> AuthKey()
            !goalsConfigured -> ProfileKey(ProfileMode.ONBOARDING)
            else -> LogKey()
        }
    }.distinctUntilChanged()
}
