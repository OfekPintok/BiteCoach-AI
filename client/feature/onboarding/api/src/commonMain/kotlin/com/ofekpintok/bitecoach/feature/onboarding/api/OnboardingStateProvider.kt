package com.ofekpintok.bitecoach.feature.onboarding.api

import kotlinx.coroutines.flow.Flow

public enum class NudgesChoice {
    UNSET,
    ENABLED,
    DECLINED
}

public interface OnboardingStateProvider {
    public fun observeOnboardingCompleted(): Flow<Boolean>
    public fun observeNudgesChoice(): Flow<NudgesChoice>
}
