package com.ofekpintok.bitecoach.feature.suggestions.domain

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

private class FakeSuggestionsRepository(
    initialMeals: List<MealHistoryEntry> = emptyList(),
    initialWaterMl: Int = 2000,
    initialGoals: DailyGoals? = DailyGoals(
        calories = 2000,
        proteinGrams = 150.0,
        carbsGrams = 200.0,
        fatGrams = 65.0,
        waterMl = 2500
    )
) : SuggestionsRepository {
    val mealsFlow = MutableStateFlow(initialMeals)
    val waterFlow = MutableStateFlow(initialWaterMl)
    val goalsFlow = MutableStateFlow(initialGoals)

    override fun observeRecentMeals(days: Int): Flow<List<MealHistoryEntry>> = mealsFlow
    override fun observeTodayWaterIntakeMl(): Flow<Int> = waterFlow
    override fun observeDailyGoals(): Flow<DailyGoals?> = goalsFlow

    override fun getDefaultSuggestionsForSlot(slot: MealSlot): List<QuickSuggestion> =
        when (slot) {
            MealSlot.BREAKFAST -> listOf(
                QuickSuggestion("def_b1", "Oatmeal & berries", "1 bowl oatmeal with berries", SuggestionActionType.LOG_TEXT),
                QuickSuggestion("def_b2", "2 eggs & toast", "2 scrambled eggs with toast", SuggestionActionType.LOG_TEXT),
                QuickSuggestion("def_b3", "Greek yogurt", "1 cup greek yogurt with honey", SuggestionActionType.LOG_TEXT)
            )
            else -> listOf(
                QuickSuggestion("def_g1", "Protein shake (25g)", "Protein shake (25g)", SuggestionActionType.LOG_TEXT),
                QuickSuggestion("def_g2", "Chicken & rice", "Grilled chicken breast with rice", SuggestionActionType.LOG_TEXT),
                QuickSuggestion("def_g3", "Apple & almonds", "1 apple and a handful of almonds", SuggestionActionType.LOG_TEXT)
            )
        }
}

class SuggestionsDomainTest {

    private val utc = TimeZone.UTC

    private fun entryAt(
        id: String,
        date: LocalDate,
        hour: Int,
        minute: Int,
        rawInput: String,
        calories: Int = 200
    ): MealHistoryEntry {
        val dt = LocalDateTime(date, LocalTime(hour, minute))
        return MealHistoryEntry(
            clientId = id,
            timestampEpochMillis = dt.toInstant(utc).toEpochMilliseconds(),
            date = date,
            localTime = LocalTime(hour, minute),
            rawInput = rawInput,
            totals = MacroNutrients(calories, 15.0, 20.0, 8.0, 0)
        )
    }

    @Test
    fun `08_00 coffee habit appears at 08_10 within 90m window but NOT at 15_00`() = runTest {
        val coffeeEntries = listOf(
            entryAt("c1", LocalDate(2026, 5, 13), 8, 0, "1 cup of coffee"),
            entryAt("c2", LocalDate(2026, 5, 14), 8, 5, "1 cup of coffee")
        )
        val repo = FakeSuggestionsRepository(
            initialMeals = coffeeEntries,
            initialWaterMl = 2500 // Hydration goal met -> no water chip
        )

        val morningClock = ClockProvider {
            LocalDateTime(2026, 5, 15, 8, 10).toInstant(utc).toEpochMilliseconds()
        }
        val morningUseCase = ObserveQuickSuggestionsUseCase(repo, morningClock, TimeZoneProvider { utc })
        val morningChips = morningUseCase().first()

        assertEquals(3, morningChips.size)
        assertEquals("1 cup of coffee", morningChips.first().rawQuery)
        assertEquals(2, morningChips.first().frequencyCount)

        val afternoonClock = ClockProvider {
            LocalDateTime(2026, 5, 15, 15, 0).toInstant(utc).toEpochMilliseconds()
        }
        val afternoonUseCase = ObserveQuickSuggestionsUseCase(repo, afternoonClock, TimeZoneProvider { utc })
        val afternoonChips = afternoonUseCase().first()

        assertFalse(afternoonChips.any { it.rawQuery.contains("coffee", ignoreCase = true) })
    }

    @Test
    fun `frequency ranking orders habits by count and breaks ties by most recent timestamp`() = runTest {
        val entries = listOf(
            // "Avocado toast" logged twice (most recent on May 12)
            entryAt("a1", LocalDate(2026, 5, 10), 8, 0, "Avocado toast"),
            entryAt("a2", LocalDate(2026, 5, 12), 8, 15, "avocado toast "),
            // "Protein shake" logged twice, but more recently (May 14)
            entryAt("p1", LocalDate(2026, 5, 11), 8, 20, "Protein shake"),
            entryAt("p2", LocalDate(2026, 5, 14), 8, 10, "Protein shake"),
            // "3 eggs" logged 3 times
            entryAt("e1", LocalDate(2026, 5, 9), 7, 50, "3 eggs"),
            entryAt("e2", LocalDate(2026, 5, 11), 8, 0, "3 eggs"),
            entryAt("e3", LocalDate(2026, 5, 13), 8, 5, "3 eggs")
        )
        val repo = FakeSuggestionsRepository(
            initialMeals = entries,
            initialWaterMl = 2500 // Hydration goal met
        )
        val clock = ClockProvider {
            LocalDateTime(2026, 5, 15, 8, 10).toInstant(utc).toEpochMilliseconds()
        }
        val useCase = ObserveQuickSuggestionsUseCase(repo, clock, TimeZoneProvider { utc })

        val chips = useCase().first()
        assertEquals(3, chips.size)
        assertEquals("3 eggs", chips[0].label)
        assertEquals("Protein shake", chips[1].label)
        assertEquals("Avocado toast", chips[2].label)
    }

    @Test
    fun `habits and defaults already logged in the current slot today are excluded`() = runTest {
        val today = LocalDate(2026, 5, 15)
        val entries = listOf(
            entryAt("c1", LocalDate(2026, 5, 13), 8, 0, "1 cup of coffee"),
            entryAt("c2", LocalDate(2026, 5, 14), 8, 5, "1 cup of coffee"),
            // User already logged "1 cup of coffee" and "1 bowl oatmeal with berries" this morning!
            entryAt("c_today", today, 8, 2, "1 cup of coffee"),
            entryAt("o_today", today, 8, 5, "1 bowl oatmeal with berries")
        )
        val repo = FakeSuggestionsRepository(
            initialMeals = entries,
            initialWaterMl = 2500
        )
        val clock = ClockProvider {
            LocalDateTime(today, LocalTime(8, 10)).toInstant(utc).toEpochMilliseconds()
        }
        val useCase = ObserveQuickSuggestionsUseCase(repo, clock, TimeZoneProvider { utc })

        val chips = useCase().first()
        assertFalse(chips.any { it.rawQuery.equals("1 cup of coffee", ignoreCase = true) })
        assertFalse(chips.any { it.rawQuery.equals("1 bowl oatmeal with berries", ignoreCase = true) })
    }

    @Test
    fun `includes water glass chip when hydration is behind schedule and caps total at 3`() = runTest {
        val entries = listOf(
            entryAt("e1", LocalDate(2026, 5, 13), 13, 0, "Chicken salad"),
            entryAt("e2", LocalDate(2026, 5, 14), 13, 15, "Protein shake (25g)"),
            entryAt("e3", LocalDate(2026, 5, 14), 13, 30, "Greek yogurt")
        )
        val repo = FakeSuggestionsRepository(
            initialMeals = entries,
            initialWaterMl = 250 // At 13:15, 250ml out of 2500ml is behind schedule
        )
        val clock = ClockProvider {
            LocalDateTime(2026, 5, 15, 13, 15).toInstant(utc).toEpochMilliseconds()
        }
        val useCase = ObserveQuickSuggestionsUseCase(repo, clock, TimeZoneProvider { utc })

        val chips = useCase().first()
        assertEquals(3, chips.size)
        assertEquals(SuggestionActionType.ADD_WATER_GLASS, chips.first().actionType)
        assertTrue(chips.drop(1).all { it.actionType == SuggestionActionType.LOG_TEXT })
    }

    @Test
    fun `GetDailyRemainingSummaryUseCase returns null when goals are unconfigured and computes remaining when configured`() = runTest {
        val today = LocalDate(2026, 5, 15)
        val repo = FakeSuggestionsRepository(
            initialMeals = listOf(
                entryAt("t1", today, 8, 30, "Breakfast", calories = 650),
                entryAt("old", LocalDate(2026, 5, 14), 12, 0, "Yesterday Lunch", calories = 900)
            ),
            initialWaterMl = 1250, // 5 glasses consumed out of 10 (2500ml)
            initialGoals = null
        )
        val clock = ClockProvider {
            LocalDateTime(2026, 5, 15, 13, 0).toInstant(utc).toEpochMilliseconds()
        }
        val useCase = GetDailyRemainingSummaryUseCase(repo, clock, TimeZoneProvider { utc })

        kotlin.test.assertNull(useCase().first())

        repo.goalsFlow.value = DailyGoals(
            calories = 2000,
            proteinGrams = 150.0,
            carbsGrams = 200.0,
            fatGrams = 65.0,
            waterMl = 2500
        )

        val summary = useCase().first()!!
        assertEquals(1350, summary.caloriesRemaining)
        assertEquals(135, summary.proteinRemainingGrams)
        assertEquals(180, summary.carbsRemainingGrams)
        assertEquals(57, summary.fatRemainingGrams)
        assertEquals(5, summary.waterGlassesRemaining)
    }

    @Test
    fun `multi-line rawInput is broken into separate individual item chips`() = runTest {
        val multilineEntry = listOf(
            entryAt(
                id = "m1",
                date = LocalDate(2026, 5, 14),
                hour = 8,
                minute = 10,
                rawInput = "Protein shake (25g)\n1 handful of raw almonds (30g)\n+ 2 bananas"
            )
        )
        val repo = FakeSuggestionsRepository(
            initialMeals = multilineEntry,
            initialWaterMl = 2500
        )
        val clock = ClockProvider {
            LocalDateTime(2026, 5, 15, 8, 10).toInstant(utc).toEpochMilliseconds()
        }
        val useCase = ObserveQuickSuggestionsUseCase(repo, clock, TimeZoneProvider { utc })

        val chips = useCase().first()
        assertEquals(3, chips.size)
        assertEquals("Protein shake (25g)", chips[0].label)
        assertEquals("1 handful of raw almonds (30g)", chips[1].label)
        assertEquals("2 bananas", chips[2].label)
    }
}
