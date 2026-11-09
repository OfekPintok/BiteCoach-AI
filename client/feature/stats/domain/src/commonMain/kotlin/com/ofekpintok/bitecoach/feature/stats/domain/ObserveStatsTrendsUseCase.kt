package com.ofekpintok.bitecoach.feature.stats.domain

import kotlinx.coroutines.flow.Flow

public class ObserveStatsTrendsUseCase(
    private val repository: StatsRepository,
) {
    public operator fun invoke(range: StatsRange): Flow<StatsTrends?> {
        return repository.observeTrends(range)
    }
}
