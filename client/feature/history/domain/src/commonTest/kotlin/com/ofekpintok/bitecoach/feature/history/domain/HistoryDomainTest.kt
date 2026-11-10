package com.ofekpintok.bitecoach.feature.history.domain

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.CurrentDateProvider
import com.ofekpintok.bitecoach.feature.feed.api.DailyThreadSummary
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HistoryDomainTest {

    private val fixedToday = LocalDate(2026, 11, 8)
    private val fixedDateProvider = object : CurrentDateProvider {
        override fun currentDate(): LocalDate = fixedToday
        override fun observeCurrentDate(): Flow<LocalDate> = kotlinx.coroutines.flow.flowOf(fixedToday)
    }

    private class FakeHistoryRepository : HistoryRepository {
        val summariesFlow = MutableStateFlow<List<DailyThreadSummary>>(emptyList())
        val userSummaryFlow = MutableStateFlow<UserSummary?>(null)
        var refreshDaysCalled: Int? = null
        var refreshResult: Result<Unit> = Result.success(Unit)

        override fun observeDailySummaries(): Flow<List<DailyThreadSummary>> = summariesFlow

        override fun observeUserSummary(): Flow<UserSummary?> = userSummaryFlow

        override suspend fun refreshHistory(days: Int): Result<Unit> {
            refreshDaysCalled = days
            return refreshResult
        }
    }

    @Test
    fun `ObserveDailyThreadsUseCase always includes Today at the top even when history is empty`() = runTest {
        val repository = FakeHistoryRepository()
        val useCase = ObserveDailyThreadsUseCase(
            repository = repository,
            currentDateProvider = fixedDateProvider
        )

        useCase().test {
            val items = awaitItem()
            assertEquals(1, items.size)
            val todayItem = items.first()
            assertEquals(fixedToday, todayItem.date)
            assertTrue(todayItem.isToday)
            assertFalse(todayItem.isYesterday)
            assertEquals(0, todayItem.mealCount)
            assertEquals(0, todayItem.totalCalories)
            assertNull(todayItem.lastMealPreview)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ObserveDailyThreadsUseCase sorts newest first marks Today and Yesterday and omits empty past days`() = runTest {
        val repository = FakeHistoryRepository()
        repository.summariesFlow.value = listOf(
            DailyThreadSummary(
                date = LocalDate(2026, 11, 3),
                mealCount = 2,
                totalCalories = 1400,
                lastMealPreview = "Salmon and rice"
            ),
            DailyThreadSummary(
                date = LocalDate(2026, 11, 7),
                mealCount = 3,
                totalCalories = 1890,
                lastMealPreview = "Protein shake"
            ),
            DailyThreadSummary(
                date = LocalDate(2026, 11, 5),
                mealCount = 0,
                totalCalories = 0,
                lastMealPreview = null
            ),
            DailyThreadSummary(
                date = LocalDate(2026, 11, 8),
                mealCount = 1,
                totalCalories = 420,
                lastMealPreview = "Oatmeal with blueberries"
            )
        )

        val useCase = ObserveDailyThreadsUseCase(
            repository = repository,
            currentDateProvider = fixedDateProvider
        )

        useCase().test {
            val items = awaitItem()
            assertEquals(
                listOf(
                    LocalDate(2026, 11, 8),
                    LocalDate(2026, 11, 7),
                    LocalDate(2026, 11, 3)
                ),
                items.map { it.date }
            )

            assertTrue(items[0].isToday)
            assertFalse(items[0].isYesterday)
            assertEquals(1, items[0].mealCount)
            assertEquals(420, items[0].totalCalories)
            assertEquals("Oatmeal with blueberries", items[0].lastMealPreview)

            assertFalse(items[1].isToday)
            assertTrue(items[1].isYesterday)
            assertEquals(3, items[1].mealCount)
            assertEquals(1890, items[1].totalCalories)
            assertEquals("Protein shake", items[1].lastMealPreview)

            assertFalse(items[2].isToday)
            assertFalse(items[2].isYesterday)
            assertEquals(2, items[2].mealCount)
            assertEquals(1400, items[2].totalCalories)
            assertEquals("Salmon and rice", items[2].lastMealPreview)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ObserveHistoryUserSummaryUseCase and RefreshHistoryThreadsUseCase delegate to repository`() = runTest {
        val repository = FakeHistoryRepository()
        val observeUserUseCase = ObserveHistoryUserSummaryUseCase(repository)
        val refreshUseCase = RefreshHistoryThreadsUseCase(repository)

        val expectedUser = UserSummary(
            id = "u-42",
            name = "Dana Cohen",
            email = "dana@bitecoach.ai"
        )
        repository.userSummaryFlow.value = expectedUser

        observeUserUseCase().test {
            assertEquals(expectedUser, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val result = refreshUseCase()
        assertTrue(result.isSuccess)
        assertEquals(HistoryRepository.DEFAULT_HISTORY_DAYS, repository.refreshDaysCalled)
    }

    @Test
    fun `ObserveDailyThreadsUseCase updates today and yesterday dynamically when date provider emits midnight rollover`() = runTest {
        val repository = FakeHistoryRepository()
        val yesterdayDate = LocalDate(2026, 11, 9)
        val todayDate = LocalDate(2026, 11, 10)
        repository.summariesFlow.value = listOf(
            DailyThreadSummary(
                date = yesterdayDate,
                mealCount = 2,
                totalCalories = 1200,
                lastMealPreview = "Pasta with chicken"
            )
        )

        val dateFlow = MutableStateFlow(yesterdayDate)
        val testDateProvider = object : CurrentDateProvider {
            override fun currentDate(): LocalDate = dateFlow.value
            override fun observeCurrentDate(): Flow<LocalDate> = dateFlow
        }

        val useCase = ObserveDailyThreadsUseCase(
            repository = repository,
            currentDateProvider = testDateProvider
        )

        useCase().test {
            // Before midnight: 2026-11-09 is Today
            val beforeMidnight = awaitItem()
            assertEquals(1, beforeMidnight.size)
            assertEquals(yesterdayDate, beforeMidnight[0].date)
            assertTrue(beforeMidnight[0].isToday)
            assertFalse(beforeMidnight[0].isYesterday)
            assertEquals(2, beforeMidnight[0].mealCount)

            // Midnight rollover to 2026-11-10
            dateFlow.value = todayDate

            val afterMidnight = awaitItem()
            assertEquals(2, afterMidnight.size)
            // Today (2026-11-10) is now at top
            assertEquals(todayDate, afterMidnight[0].date)
            assertTrue(afterMidnight[0].isToday)
            assertFalse(afterMidnight[0].isYesterday)
            assertEquals(0, afterMidnight[0].mealCount)

            // Yesterday (2026-11-09) is second with all progress intact
            assertEquals(yesterdayDate, afterMidnight[1].date)
            assertFalse(afterMidnight[1].isToday)
            assertTrue(afterMidnight[1].isYesterday)
            assertEquals(2, afterMidnight[1].mealCount)
            assertEquals(1200, afterMidnight[1].totalCalories)
            assertEquals("Pasta with chicken", afterMidnight[1].lastMealPreview)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
