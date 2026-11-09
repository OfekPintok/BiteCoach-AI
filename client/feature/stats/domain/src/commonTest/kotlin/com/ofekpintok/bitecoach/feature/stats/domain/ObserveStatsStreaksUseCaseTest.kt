package com.ofekpintok.bitecoach.feature.stats.domain

import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ObserveStatsStreaksUseCaseTest {

    private class FakeRepository : StatsRepository {
        val flow = MutableStateFlow<StatsTrends?>(null)
        override fun observeTrends(range: StatsRange): Flow<StatsTrends?> = flow
        override suspend fun refresh(range: StatsRange): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun emitsNullWhenTrendsNull() = runTest {
        val repo = FakeRepository()
        val useCase = ObserveStatsStreaksUseCase(repo)

        useCase().test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun emitsStreaksDataWhenTrendsHasStreaks() = runTest {
        val repo = FakeRepository()
        val streaks = StreaksInfo(
            bronze = StreakSummary(3, 5, true),
            silver = StreakSummary(2, 4, false),
            gold = StreakSummary(1, 3, false),
        )
        val activity = listOf(
            DayActivity("2026-11-08", StreakTier.GOLD, isToday = true)
        )
        repo.flow.value = StatsTrends(
            range = StatsRange.SEVEN_DAYS,
            metricPoints = emptyMap(),
            goals = emptyMap(),
            streaks = streaks,
            activityStrip = activity,
        )

        val useCase = ObserveStatsStreaksUseCase(repo)

        useCase().test {
            val data = awaitItem()
            assertNotNull(data)
            assertEquals(3, data.streaks.bronze.currentStreakDays)
            assertEquals(1, data.activityStrip.size)
            assertEquals(StreakTier.GOLD, data.activityStrip[0].highestTier)
        }
    }
}
