package com.ofekpintok.bitecoach.feature.onboarding.domain

import com.ofekpintok.bitecoach.feature.onboarding.api.NudgesChoice
import com.ofekpintok.bitecoach.feature.onboarding.api.OnboardingStateProvider

public interface OnboardingRepository : OnboardingStateProvider {
    public suspend fun markOnboardingCompleted()
    public suspend fun setNudgesChoice(choice: NudgesChoice)
}
