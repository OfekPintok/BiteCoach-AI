package com.ofekpintok.bitecoach.feature.profile.api

import com.ofekpintok.bitecoach.core.model.DailyGoals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

public fun interface DailyGoalsProvider {
    public fun observeDailyGoals(): Flow<DailyGoals?>
    public fun observeGoalsConfigured(): Flow<Boolean> = flowOf(true)
    public suspend fun clearProfileCache() {}
}

public fun interface UserSummaryProvider {
    public fun observeUserSummary(): Flow<UserSummary?>
}
