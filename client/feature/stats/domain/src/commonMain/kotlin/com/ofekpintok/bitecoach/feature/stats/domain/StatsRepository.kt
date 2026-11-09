package com.ofekpintok.bitecoach.feature.stats.domain

import kotlinx.coroutines.flow.Flow

public interface StatsRepository {
    public fun observeTrends(range: StatsRange): Flow<StatsTrends?>
    public suspend fun refresh(range: StatsRange): Result<Unit>
}
