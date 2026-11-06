package com.ofekpintok.bitecoach.feature.onboarding.domain

import com.ofekpintok.bitecoach.feature.onboarding.api.NudgesChoice
import kotlinx.coroutines.flow.Flow

public class ObserveOnboardingStateUseCase(
    private val repository: OnboardingRepository
) {
    public fun observeCompleted(): Flow<Boolean> = repository.observeOnboardingCompleted()
    public fun observeNudgesChoice(): Flow<NudgesChoice> = repository.observeNudgesChoice()
}

public class CompleteOnboardingUseCase(
    private val repository: OnboardingRepository
) {
    public suspend operator fun invoke() {
        repository.markOnboardingCompleted()
    }
}

public class RecordNudgesChoiceUseCase(
    private val repository: OnboardingRepository
) {
    public suspend operator fun invoke(granted: Boolean) {
        val choice = if (granted) NudgesChoice.ENABLED else NudgesChoice.DECLINED
        repository.setNudgesChoice(choice)
    }

    public suspend fun decline() {
        repository.setNudgesChoice(NudgesChoice.DECLINED)
    }
}
