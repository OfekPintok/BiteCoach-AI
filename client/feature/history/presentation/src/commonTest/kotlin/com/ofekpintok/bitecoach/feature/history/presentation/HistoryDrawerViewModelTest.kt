package com.ofekpintok.bitecoach.feature.history.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.feature.feed.api.DailyThreadSummary
import com.ofekpintok.bitecoach.feature.history.domain.HistoryRepository
import com.ofekpintok.bitecoach.feature.history.domain.ObserveDailyThreadsUseCase
import com.ofekpintok.bitecoach.feature.history.domain.ObserveHistoryUserSummaryUseCase
import com.ofekpintok.bitecoach.feature.history.domain.RefreshHistoryThreadsUseCase
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryDrawerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val utc = TimeZone.UTC
    private val today = LocalDate(2026, 11, 8)
    private val yesterday = LocalDate(2026, 11, 7)

    private val fixedClock = ClockProvider {
        LocalDateTime(today, LocalTime(14, 0)).toInstant(utc).toEpochMilliseconds()
    }
    private val fixedTimeZone = TimeZoneProvider { utc }

    private class FakeHistoryRepository : HistoryRepository {
        val summariesFlow = MutableStateFlow<List<DailyThreadSummary>>(emptyList())
        val userSummaryFlow = MutableStateFlow<UserSummary?>(null)
        var refreshCallCount = 0

        override fun observeDailySummaries(): Flow<List<DailyThreadSummary>> = summariesFlow

        override fun observeUserSummary(): Flow<UserSummary?> = userSummaryFlow

        override suspend fun refreshHistory(days: Int): Result<Unit> {
            refreshCallCount++
            return Result.success(Unit)
        }
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state refreshes history and exposes user summary plus chronological threads`() = runTest(testDispatcher) {
        val repository = FakeHistoryRepository()
        repository.userSummaryFlow.value = UserSummary(
            id = "u-1",
            name = "Ofek Pintok",
            email = "ofek@bitecoach.ai"
        )
        repository.summariesFlow.value = listOf(
            DailyThreadSummary(
                date = yesterday,
                mealCount = 3,
                totalCalories = 1950,
                lastMealPreview = "Grilled chicken salad"
            )
        )

        val viewModel = createViewModel(repository)

        viewModel.uiState.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertEquals("ofek@bitecoach.ai", state.userSummary?.email)
            assertEquals("OP", state.userSummary?.initials)
            assertEquals(2, state.threads.size)
            assertEquals(today, state.threads[0].date)
            assertTrue(state.threads[0].isToday)
            assertEquals(yesterday, state.threads[1].date)
            assertTrue(state.threads[1].isYesterday)
            assertNull(state.selectedDateIso)
            assertTrue(repository.refreshCallCount >= 1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `SelectDay for past date updates selectedDateIso and emits NavigateToDay with date string`() = runTest(testDispatcher) {
        val repository = FakeHistoryRepository()
        val viewModel = createViewModel(repository)

        viewModel.uiState.test {
            awaitItem()
            viewModel.effects.test {
                viewModel.onAction(HistoryDrawerAction.SelectDay(date = yesterday, isToday = false))
                advanceUntilIdle()

                assertEquals(
                    HistoryDrawerEffect.NavigateToDay(dateIso = "2026-11-07"),
                    awaitItem()
                )
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals("2026-11-07", expectMostRecentItem().selectedDateIso)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `SelectDay for Today resets selectedDateIso to null and emits NavigateToDay with null`() = runTest(testDispatcher) {
        val repository = FakeHistoryRepository()
        val viewModel = createViewModel(repository)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onAction(HistoryDrawerAction.SyncSelectedDate("2026-11-07"))
            advanceUntilIdle()
            assertEquals("2026-11-07", expectMostRecentItem().selectedDateIso)

            viewModel.effects.test {
                viewModel.onAction(HistoryDrawerAction.SelectDay(date = today, isToday = true))
                advanceUntilIdle()

                assertEquals(
                    HistoryDrawerEffect.NavigateToDay(dateIso = null),
                    awaitItem()
                )
                cancelAndIgnoreRemainingEvents()
            }
            assertNull(expectMostRecentItem().selectedDateIso)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `OpenSettings emits NavigateToSettings effect`() = runTest(testDispatcher) {
        val repository = FakeHistoryRepository()
        val viewModel = createViewModel(repository)

        viewModel.effects.test {
            viewModel.onAction(HistoryDrawerAction.OpenSettings)
            advanceUntilIdle()

            assertEquals(HistoryDrawerEffect.NavigateToSettings, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun createViewModel(repository: FakeHistoryRepository): HistoryDrawerViewModel =
        HistoryDrawerViewModel(
            observeDailyThreadsUseCase = ObserveDailyThreadsUseCase(
                repository = repository,
                clock = fixedClock,
                timeZoneProvider = fixedTimeZone
            ),
            observeUserSummaryUseCase = ObserveHistoryUserSummaryUseCase(repository),
            refreshHistoryThreadsUseCase = RefreshHistoryThreadsUseCase(repository)
        )
}
