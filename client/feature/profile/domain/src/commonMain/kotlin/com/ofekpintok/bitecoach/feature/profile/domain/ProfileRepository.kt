package com.ofekpintok.bitecoach.feature.profile.domain

import com.ofekpintok.bitecoach.core.model.DailyGoals
import kotlinx.coroutines.flow.Flow

public interface ProfileRepository {
    public fun observeProfile(): Flow<UserProfile?>
    public suspend fun refreshProfile(): Result<UserProfile>
    public suspend fun updateGoals(
        dailyGoals: DailyGoals,
        bodyMetrics: BodyMetrics?
    ): Result<UserProfile>
    public suspend fun clearCache() {}
}
