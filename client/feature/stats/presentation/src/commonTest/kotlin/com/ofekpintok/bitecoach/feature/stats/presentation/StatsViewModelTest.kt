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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class StatsViewModelTest {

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
    fun initialState_loadsDataAndEmitsContent() = runTest {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        val dispatchers = TestDispatcherProvider(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.uiState.test {
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertEquals(StatsRange.SEVEN_DAYS, state.selectedRange)
            assertEquals(StatsMetric.CALORIES, state.selectedMetric)
            assertNotNull(state.chart)
            assertEquals(7, state.chart?.points?.size)
            assertEquals(2100.0, state.chart?.goalValue)
            assertEquals("kcal", state.chart?.unit)
        }
    }

    @Test
    fun selectMetric_recalculatesChartWithoutRefetch() = runTest {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        val dispatchers = TestDispatcherProvider(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.uiState.test {
            awaitItem() // initial calories

            vm.onAction(StatsAction.SelectMetric(StatsMetric.PROTEIN))
            val updated = awaitItem()
            assertEquals(StatsMetric.PROTEIN, updated.selectedMetric)
            assertEquals("g", updated.chart?.unit)
            assertEquals(150.0, updated.chart?.goalValue)
            assertEquals(150.0, updated.chart?.points?.last()?.value)
        }
    }

    @Test
    fun selectRange_switchesRangeAndTriggersRefresh() = runTest {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        repo.trends30DFlow.value = fixture30D
        val dispatchers = TestDispatcherProvider(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.uiState.test {
            awaitItem() // 7D

            vm.onAction(StatsAction.SelectRange(StatsRange.THIRTY_DAYS))
            val state30D = awaitItem()
            assertEquals(StatsRange.THIRTY_DAYS, state30D.selectedRange)
            assertEquals(StatsRange.THIRTY_DAYS, repo.refreshedRange)
            assertEquals(2, state30D.chart?.points?.size)
        }
    }

    @Test
    fun refreshFailure_keepsExistingDataAndEmitsSnackbar() = runTest {
        val repo = FakeStatsRepository()
        repo.trends7DFlow.value = fixture7D
        repo.refreshResult = Result.failure(RuntimeException("Network error"))
        val dispatchers = TestDispatcherProvider(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val vm = StatsViewModel(
            observeStatsTrendsUseCase = ObserveStatsTrendsUseCase(repo),
            refreshStatsUseCase = RefreshStatsUseCase(repo),
            dispatcherProvider = dispatchers
        )

        vm.effects.test {
            vm.uiState.test {
                val initial = awaitItem()
                assertNotNull(initial.chart)

                vm.onAction(StatsAction.Refresh)

                // When refreshing starts
                val refreshingState = awaitItem()
                assertTrue(refreshingState.isRefreshing)

                // When refresh fails
                val failedState = awaitItem()
                assertFalse(failedState.isRefreshing)
                assertNotNull(failedState.chart) // Cached data preserved!
                assertNotNull(failedState.errorMessage)
            }

            val effect = awaitItem()
            assertTrue(effect is StatsEffect.ShowSnackbar)
        }
    }
}
