package com.ofekpintok.bitecoach.feature.history.data

import app.cash.turbine.test
import com.ofekpintok.bitecoach.feature.feed.api.DailyThreadSummary
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryReader
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import com.ofekpintok.bitecoach.feature.profile.api.UserSummaryProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HistoryRepositoryImplTest {

    private class FakeMealHistoryReader : MealHistoryReader {
        val summariesFlow = MutableStateFlow<List<DailyThreadSummary>>(emptyList())
        var refreshedDays: Int? = null
        var refreshResult: Result<Unit> = Result.success(Unit)

        override fun observeMeals(
            startDate: LocalDate,
            endDate: LocalDate
        ): Flow<List<MealHistoryEntry>> = flowOf(emptyList())

        override fun observeDailySummaries(): Flow<List<DailyThreadSummary>> = summariesFlow

        override suspend fun refreshHistory(days: Int): Result<Unit> {
            refreshedDays = days
            return refreshResult
        }
    }

    @Test
    fun `observeDailySummaries delegates to MealHistoryReader and emits updates`() = runTest {
        val mealHistoryReader = FakeMealHistoryReader()
        val userSummaryFlow = MutableStateFlow<UserSummary?>(null)
        val repository = HistoryRepositoryImpl(
            mealHistoryReader = mealHistoryReader,
            userSummaryProvider = UserSummaryProvider { userSummaryFlow }
        )

        val expected = listOf(
            DailyThreadSummary(
                date = LocalDate(2026, 11, 8),
                mealCount = 2,
                totalCalories = 950,
                lastMealPreview = "Chicken bowl"
            ),
            DailyThreadSummary(
                date = LocalDate(2026, 11, 7),
                mealCount = 3,
                totalCalories = 1820,
                lastMealPreview = "Greek yogurt with berries"
            )
        )

        repository.observeDailySummaries().test {
            assertEquals(emptyList(), awaitItem())
            mealHistoryReader.summariesFlow.value = expected
            assertEquals(expected, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeUserSummary delegates to UserSummaryProvider`() = runTest {
        val mealHistoryReader = FakeMealHistoryReader()
        val userSummaryFlow = MutableStateFlow<UserSummary?>(null)
        val repository = HistoryRepositoryImpl(
            mealHistoryReader = mealHistoryReader,
            userSummaryProvider = UserSummaryProvider { userSummaryFlow }
        )

        val summary = UserSummary(
            id = "u-1",
            name = "Ofek Pintok",
            email = "ofek@bitecoach.ai"
        )

        repository.observeUserSummary().test {
            assertEquals(null, awaitItem())
            userSummaryFlow.value = summary
            assertEquals(summary, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `refreshHistory forwards requested days to MealHistoryReader`() = runTest {
        val mealHistoryReader = FakeMealHistoryReader()
        val repository = HistoryRepositoryImpl(
            mealHistoryReader = mealHistoryReader,
            userSummaryProvider = UserSummaryProvider { flowOf(null) }
        )

        val result = repository.refreshHistory(days = 30)

        assertTrue(result.isSuccess)
        assertEquals(30, mealHistoryReader.refreshedDays)
    }
}
