package com.ofekpintok.bitecoach.feature.stats.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StatsDomainTest {

    private class FakeStatsRepository : StatsRepository {
        var observedRange: StatsRange? = null
        var refreshedRange: StatsRange? = null
        var trendsToReturn: StatsTrends? = null
        var refreshResult: Result<Unit> = Result.success(Unit)

        override fun observeTrends(range: StatsRange): Flow<StatsTrends?> {
            observedRange = range
            return flowOf(trendsToReturn)
        }

        override suspend fun refresh(range: StatsRange): Result<Unit> {
            refreshedRange = range
            return refreshResult
        }
    }

    @Test
    fun observeStatsTrendsUseCase_delegatesToRepository() = runTest {
        val repo = FakeStatsRepository()
        val expected = StatsTrends(
            range = StatsRange.SEVEN_DAYS,
            metricPoints = mapOf(
                StatsMetric.CALORIES to listOf(StatsPoint("2026-11-08", 2100.0))
            ),
            goals = mapOf(StatsMetric.CALORIES to 2200.0)
        )
        repo.trendsToReturn = expected
        val useCase = ObserveStatsTrendsUseCase(repo)

        var emitted: StatsTrends? = null
        useCase(StatsRange.SEVEN_DAYS).collect { emitted = it }

        assertEquals(StatsRange.SEVEN_DAYS, repo.observedRange)
        assertEquals(expected, emitted)
    }

    @Test
    fun refreshStatsUseCase_delegatesToRepository() = runTest {
        val repo = FakeStatsRepository()
        val useCase = RefreshStatsUseCase(repo)

        val result = useCase(StatsRange.THIRTY_DAYS)

        assertEquals(StatsRange.THIRTY_DAYS, repo.refreshedRange)
        assertTrue(result.isSuccess)
    }
}
