package com.ofekpintok.bitecoach.feature.suggestions.data

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.api.DailyThreadSummary
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryReader
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import com.ofekpintok.bitecoach.feature.suggestions.domain.SuggestionActionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

class SuggestionsRepositoryTest {

    @Test
    fun `observeRecentMeals requests 14-day window ending today and returns defaults when history is empty`() = runTest {
        val tz = TimeZone.UTC
        val nowInstant = LocalDateTime(2026, 5, 15, 8, 30).toInstant(tz)
        var capturedStart: LocalDate? = null
        var capturedEnd: LocalDate? = null

        val fakeHistoryReader = object : MealHistoryReader {
            override fun observeMeals(startDate: LocalDate, endDate: LocalDate): Flow<List<MealHistoryEntry>> {
                capturedStart = startDate
                capturedEnd = endDate
                return flowOf(
                    listOf(
                        MealHistoryEntry(
                            clientId = "m1",
                            timestampEpochMillis = nowInstant.toEpochMilliseconds(),
                            date = LocalDate(2026, 5, 15),
                            localTime = LocalTime(8, 15),
                            rawInput = "1 cup of coffee",
                            totals = MacroNutrients(5, 0.3, 0.0, 0.0, 240)
                        )
                    )
                )
            }

            override fun observeDailyWaterIntakeMl(date: LocalDate): Flow<Int> = flowOf(750)
            override fun observeDailySummaries(): Flow<List<DailyThreadSummary>> = flowOf(emptyList())
            override suspend fun refreshHistory(days: Int): Result<Unit> = Result.success(Unit)
        }

        val fakeGoalsProvider = object : DailyGoalsProvider {
            override fun observeDailyGoals(): Flow<DailyGoals?> =
                flowOf(DailyGoals(calories = 2000, proteinGrams = 150.0, carbsGrams = 200.0, fatGrams = 65.0, waterMl = 2500))
            override suspend fun clearProfileCache() = Unit
        }

        val repository = SuggestionsRepositoryImpl(
            mealHistoryReader = fakeHistoryReader,
            dailyGoalsProvider = fakeGoalsProvider,
            clockProvider = ClockProvider { nowInstant.toEpochMilliseconds() },
            timeZoneProvider = TimeZoneProvider { tz }
        )

        val entries = repository.observeRecentMeals(days = 14).first()
        assertEquals(LocalDate(2026, 5, 1), capturedStart)
        assertEquals(LocalDate(2026, 5, 15), capturedEnd)
        assertEquals(1, entries.size)
        assertEquals(750, repository.observeTodayWaterIntakeMl().first())

        MealSlot.entries.forEach { slot ->
            val slotDefaults = repository.getDefaultSuggestionsForSlot(slot)
            assertEquals(3, slotDefaults.size)
            assertTrue(slotDefaults.all { it.actionType == SuggestionActionType.LOG_TEXT })
        }
    }
}
