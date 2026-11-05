package com.ofekpintok.bitecoach.feature.profile.api

import com.ofekpintok.bitecoach.core.model.DailyGoals
import kotlinx.coroutines.flow.Flow

public fun interface DailyGoalsProvider {
    public fun observeDailyGoals(): Flow<DailyGoals?>
}

public fun interface UserSummaryProvider {
    public fun observeUserSummary(): Flow<UserSummary?>
}
