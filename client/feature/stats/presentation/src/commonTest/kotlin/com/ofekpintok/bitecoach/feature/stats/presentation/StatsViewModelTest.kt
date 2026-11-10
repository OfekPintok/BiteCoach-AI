package com.ofekpintok.bitecoach.feature.stats.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.testing.TestDispatcherProvider
import com.ofekpintok.bitecoach.feature.stats.domain.ObserveStatsTrendsUseCase
import com.ofekpintok.bitecoach.feature.stats.domain.RefreshStatsUseCase
import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsPoint
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRepository
import com.ofekpintok.bitecoach.feature.stats.domain.StatsTrends
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = TestDispatcherProvider(testDispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeStatsRepository : StatsRepository {
        val trends7DFlow = MutableStateFlow<StatsTrends?>(null)
        val trends30DFlow = MutableStateFlow<StatsTrends?>(null)
        var refreshedRange: StatsRange? = null
        var refreshResult: Result<Unit> = Result.success(Unit)

        override fun observeTrends(range: StatsRange): Flow<StatsTrends?> {
            return when (range) {
                StatsRange.SEVEN_DAYS -> trends7DFlow
                StatsRange.THIRTY_DAYS -> trends30DFlow
            }
        }

        override suspend fun refresh(range: StatsRange): Result<Unit> {
            refreshedRange = range
            return refreshResult
        }
    }

    private val fixture7D = StatsTrends(
        range = StatsRange.SEVEN_DAYS,
        metricPoints = mapOf(
            StatsMetric.CALORIES to listOf(
                StatsPoint("2026-11-02", 2000.0),
                StatsPoint("2026-11-03", 2150.0),
                StatsPoint("2026-11-04", 1950.0),
                StatsPoint("2026-11-05", 2200.0),
                StatsPoint("2026-11-06", 2050.0),
                StatsPoint("2026-11-07", 2300.0),
                StatsPoint("2026-11-08", 2100.0)
            ),
            StatsMetric.PROTEIN to listOf(
                StatsPoint("2026-11-02", 140.0),
                StatsPoint("2026-11-03", 155.0),
                StatsPoint("2026-11-04", 130.0),
                StatsPoint("2026-11-05", 160.0),
                StatsPoint("2026-11-06", 145.0),
                StatsPoint("2026-11-07", 170.0),
                StatsPoint("2026-11-08", 150.0)
            ),
            StatsMetric.CARBS to emptyList(),
            StatsMetric.FAT to emptyList(),
            StatsMetric.WATER to listOf(
                StatsPoint("2026-11-08", 2250.0)
            )
        ),
        goals = mapOf(
            StatsMetric.CALORIES to 2100.0,
            StatsMetric.PROTEIN to 150.0,
            StatsMetric.WATER to 2500.0
        ),
        streaks = com.ofekpintok.bitecoach.feature.stats.domain.StreaksInfo(
            bronze = com.ofekpintok.bitecoach.feature.stats.domain.StreakSummary(14, 14, true),
            silver = com.ofekpintok.bitecoach.feature.stats.domain.StreakSummary(5, 7, false),
            gold = com.ofekpintok.bitecoach.feature.stats.domain.StreakSummary(9, 12, false),
        ),
        activityStrip = listOf(
            com.ofekpintok.bitecoach.feature.stats.domain.DayActivity("2026-11-08", com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.GOLD, isToday = true)
        ),
        badges = listOf(
            com.ofekpintok.bitecoach.feature.stats.domain.Badge(
                id = "streak_7d",
                tier = com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.BRONZE,
                title = "Consistency Starter",
                description = "Log meals for 7 days in a row",
                isUnlocked = true,
                currentProgress = 14,
                target = 7,
            ),
            com.ofekpintok.bitecoach.feature.stats.domain.Badge(
                id = "water_5d",
                tier = com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.SILVER,
                title = "Hydration Hero",
                description = "Hit your hydration target for 5 days",
                isUnlocked = false,
                currentProgress = 3,
                target = 5,
            )
        )
    )

    private val fixture30D = StatsTrends(
        range = StatsRange.THIRTY_DAYS,
        metricPoints = mapOf(
            StatsMetric.CALORIES to listOf(
                StatsPoint("2026-11-01", 1900.0),
                StatsPoint("2026-11-08", 2100.0)
            )
        ),
        goals = mapOf(StatsMetric.CALORIES to 2100.0)
    )

    @Test
    fun initialState_loadsDataAndEmitsContent() = runTest(testDispatcher) {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.uiState.test {
            val initial = awaitItem()
            val state = if (initial.isLoading) awaitItem() else initial
            assertFalse(state.isLoading)
            assertEquals(StatsRange.SEVEN_DAYS, state.selectedRange)
            assertEquals(StatsMetric.CALORIES, state.selectedMetric)
            assertNotNull(state.chart)
            assertEquals(7, state.chart.points.size)
            assertEquals(2100.0, state.chart.goalValue)
            assertEquals("kcal", state.chart.unit)

            // Streaks assertions
            assertNotNull(state.streaks)
            assertEquals(14, state.streaks.bronze.currentStreakDays)
            assertEquals(5, state.streaks.silver.currentStreakDays)
            assertEquals(9, state.streaks.gold.currentStreakDays)
            assertEquals(1, state.activityStrip.size)
            assertEquals(com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.GOLD, state.activityStrip[0].highestTier)
            assertTrue(state.activityStrip[0].isToday)

            // Badges assertions
            assertEquals(2, state.badges.size)
            val badge1 = state.badges[0]
            assertEquals("streak_7d", badge1.id)
            assertTrue(badge1.isUnlocked)
            assertEquals(1.0f, badge1.progressPercent)
            val badge2 = state.badges[1]
            assertEquals("water_5d", badge2.id)
            assertFalse(badge2.isUnlocked)
            assertEquals("3/5", badge2.progressFraction)
            assertEquals(0.6f, badge2.progressPercent, 0.001f)
        }
    }

    @Test
    fun selectMetric_recalculatesChartWithoutRefetch() = runTest(testDispatcher) {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.uiState.test {
            val initial = awaitItem()
            if (initial.isLoading) awaitItem()

            vm.onAction(StatsAction.SelectMetric(StatsMetric.PROTEIN))
            val updated = awaitItem()
            assertEquals(StatsMetric.PROTEIN, updated.selectedMetric)
            assertEquals("g", updated.chart?.unit)
            assertEquals(150.0, updated.chart?.goalValue)
            assertEquals(150.0, updated.chart?.points?.last()?.value)
        }
    }

    @Test
    fun selectRange_switchesRangeAndTriggersRefresh() = runTest(testDispatcher) {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        repo.trends30DFlow.value = fixture30D
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.uiState.test {
            val initial = awaitItem()
            if (initial.isLoading) awaitItem()

            vm.onAction(StatsAction.SelectRange(StatsRange.THIRTY_DAYS))
            advanceUntilIdle()

            val intermediate = awaitItem()
            val state30D = if (intermediate.chart == null) awaitItem() else intermediate
            assertEquals(StatsRange.THIRTY_DAYS, state30D.selectedRange)
            assertEquals(StatsRange.THIRTY_DAYS, repo.refreshedRange)
            assertEquals(2, state30D.chart?.points?.size)
        }
    }

    @Test
    fun refreshFailure_keepsExistingData() = runTest(testDispatcher) {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        repo.refreshResult = Result.failure(RuntimeException("Network error"))
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.uiState.test {
            val initial = awaitItem()
            val loaded = if (initial.isLoading) awaitItem() else initial
            assertNotNull(loaded.chart)

            vm.onAction(StatsAction.Refresh)

            val refreshingState = awaitItem()
            assertTrue(refreshingState.isRefreshing)

            advanceUntilIdle()

            val failedState = awaitItem()
            assertFalse(failedState.isRefreshing)
            assertNotNull(failedState.chart) // Cached data preserved!
            assertEquals("Network error", failedState.errorMessage)
        }
    }

    @Test
    fun refreshFailure_emitsSnackbarEffect() = runTest(testDispatcher) {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        repo.refreshResult = Result.failure(RuntimeException("Network error"))
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.effects.test {
            vm.onAction(StatsAction.Refresh)
            advanceUntilIdle()
            val effect = awaitItem()
            assertTrue(effect is StatsEffect.ShowSnackbar)
            assertEquals("Network error", effect.message)
        }
    }

    @Test
    fun rapidRefresh_cancelsPreviousJobAndCompletesLatest() = runTest(testDispatcher) {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        // Rapidly dispatch multiple refreshes
        vm.onAction(StatsAction.Refresh)
        vm.onAction(StatsAction.Refresh)
        advanceUntilIdle()

        // Should complete without error
        assertFalse(vm.uiState.value.isRefreshing)
    }

    @Test
    fun screenAppeared_triggersSilentRefreshWithoutSettingIsRefreshing() = runTest(testDispatcher) {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )
        advanceUntilIdle()

        // Clear refreshedRange from init
        repo.refreshedRange = null

        vm.onAction(StatsAction.ScreenAppeared)
        advanceUntilIdle()

        assertEquals(StatsRange.SEVEN_DAYS, repo.refreshedRange)
        assertFalse(vm.uiState.value.isRefreshing)
    }
}
