package com.ofekpintok.bitecoach.feature.onboarding.data

import com.ofekpintok.bitecoach.feature.onboarding.api.NudgesChoice
import com.ofekpintok.bitecoach.feature.onboarding.domain.OnboardingRepository
import kotlinx.coroutines.flow.Flow

internal class OnboardingRepositoryImpl(
    private val localDataSource: OnboardingLocalDataSource
) : OnboardingRepository {

    override fun observeOnboardingCompleted(): Flow<Boolean> =
        localDataSource.observeOnboardingCompleted()

    override suspend fun markOnboardingCompleted() {
        localDataSource.markOnboardingCompleted()
    }

    override fun observeNudgesChoice(): Flow<NudgesChoice> =
        localDataSource.observeNudgesChoice()

    override suspend fun setNudgesChoice(choice: NudgesChoice) {
        localDataSource.setNudgesChoice(choice)
    }
}
