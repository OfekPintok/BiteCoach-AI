package com.ofekpintok.bitecoach.feature.stats.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

public class ObserveStatsStreaksUseCase(
    private val repository: StatsRepository,
) {
    public operator fun invoke(range: StatsRange = StatsRange.SEVEN_DAYS): Flow<StatsStreaksData?> {
        return repository.observeTrends(range).map { trends ->
            if (trends != null && trends.streaks != null && trends.activityStrip.isNotEmpty()) {
                StatsStreaksData(
                    streaks = trends.streaks,
                    activityStrip = trends.activityStrip,
                )
            } else {
                null
            }
        }
    }
}
