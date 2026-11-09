package com.ofekpintok.bitecoach.feature.stats.domain

public class RefreshStatsUseCase(
    private val repository: StatsRepository,
) {
    public suspend operator fun invoke(range: StatsRange): Result<Unit> {
        return repository.refresh(range)
    }
}
