package com.ofekpintok.bitecoach.feature.stats.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StreakRulesTest {

    private val fixedToday = LocalDate(2026, 11, 8)

    @Test
    fun bronze_qualifiesWhenEntryExists() {
        val qualifiedWithEntry = StreakRules.qualifyDay(
            calories = 0.0,
            waterMl = 0.0,
            hasEntry = true,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertTrue(StreakTier.BRONZE in qualifiedWithEntry)

        val qualifiedWithCalories = StreakRules.qualifyDay(
            calories = 500.0,
            waterMl = 0.0,
            hasEntry = false,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertTrue(StreakTier.BRONZE in qualifiedWithCalories)

        val qualifiedWithWater = StreakRules.qualifyDay(
            calories = 0.0,
            waterMl = 250.0,
            hasEntry = false,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertTrue(StreakTier.BRONZE in qualifiedWithWater)

        val noneWhenEmpty = StreakRules.qualifyDay(
            calories = 0.0,
            waterMl = 0.0,
            hasEntry = false,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertFalse(StreakTier.BRONZE in noneWhenEmpty)
    }

    @Test
    fun silver_qualifiesWhenWaterMeetsGoal_andGuardedAgainstZeroGoal() {
        val met = StreakRules.qualifyDay(
            calories = 0.0,
            waterMl = 2500.0,
            hasEntry = true,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertTrue(StreakTier.SILVER in met)

        val unMet = StreakRules.qualifyDay(
            calories = 0.0,
            waterMl = 2499.0,
            hasEntry = true,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertFalse(StreakTier.SILVER in unMet)

        // Zero goal guardrail
        val zeroGoal = StreakRules.qualifyDay(
            calories = 0.0,
            waterMl = 0.0,
            hasEntry = false,
            calGoal = 2000.0,
            waterGoal = 0.0,
        )
        assertFalse(StreakTier.SILVER in zeroGoal)
    }

    @Test
    fun gold_qualifiesWhenCaloriesWithin15Percent_andGuardedAgainstZeroGoal() {
        // Goal 2000: range [1700, 2300]
        val lowerBound = StreakRules.qualifyDay(
            calories = 1700.0,
            waterMl = 0.0,
            hasEntry = true,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertTrue(StreakTier.GOLD in lowerBound)

        val upperBound = StreakRules.qualifyDay(
            calories = 2300.0,
            waterMl = 0.0,
            hasEntry = true,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertTrue(StreakTier.GOLD in upperBound)

        val tooLow = StreakRules.qualifyDay(
            calories = 1699.0,
            waterMl = 0.0,
            hasEntry = true,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertFalse(StreakTier.GOLD in tooLow)

        val tooHigh = StreakRules.qualifyDay(
            calories = 2301.0,
            waterMl = 0.0,
            hasEntry = true,
            calGoal = 2000.0,
            waterGoal = 2500.0,
        )
        assertFalse(StreakTier.GOLD in tooHigh)

        // Zero goal guardrail
        val zeroGoal = StreakRules.qualifyDay(
            calories = 0.0,
            waterMl = 0.0,
            hasEntry = false,
            calGoal = 0.0,
            waterGoal = 2500.0,
        )
        assertFalse(StreakTier.GOLD in zeroGoal)
    }

    @Test
    fun highestTier_precedence() {
        assertEquals(StreakTier.NONE, StreakRules.highestTier(emptySet()))
        assertEquals(StreakTier.BRONZE, StreakRules.highestTier(setOf(StreakTier.BRONZE)))
        assertEquals(StreakTier.SILVER, StreakRules.highestTier(setOf(StreakTier.BRONZE, StreakTier.SILVER)))
        assertEquals(StreakTier.GOLD, StreakRules.highestTier(setOf(StreakTier.BRONZE, StreakTier.SILVER, StreakTier.GOLD)))
        assertEquals(StreakTier.GOLD, StreakRules.highestTier(setOf(StreakTier.BRONZE, StreakTier.GOLD)))
    }

    @Test
    fun calculateStreaks_todayCompleted_incrementsCurrentStreak() {
        val history = listOf(
            DailyMetricRecord("2026-11-06", calories = 2000.0, waterMl = 2500.0, hasEntry = true),
            DailyMetricRecord("2026-11-07", calories = 2000.0, waterMl = 2500.0, hasEntry = true),
            DailyMetricRecord("2026-11-08", calories = 2000.0, waterMl = 2500.0, hasEntry = true), // today
        )

        val streaks = StreakRules.calculateStreaks(history, calGoal = 2000.0, waterGoal = 2500.0, todayDate = fixedToday)
        assertEquals(3, streaks.bronze.currentStreakDays)
        assertTrue(streaks.bronze.isTodayCompleted)
        assertEquals(3, streaks.silver.currentStreakDays)
        assertTrue(streaks.silver.isTodayCompleted)
        assertEquals(3, streaks.gold.currentStreakDays)
        assertTrue(streaks.gold.isTodayCompleted)
    }

    @Test
    fun calculateStreaks_todayInProgress_preservesYesterdayStreak() {
        val history = listOf(
            DailyMetricRecord("2026-11-06", calories = 2000.0, waterMl = 2500.0, hasEntry = true),
            DailyMetricRecord("2026-11-07", calories = 2000.0, waterMl = 2500.0, hasEntry = true),
            DailyMetricRecord("2026-11-08", calories = 0.0, waterMl = 0.0, hasEntry = false), // today in progress
        )

        val streaks = StreakRules.calculateStreaks(history, calGoal = 2000.0, waterGoal = 2500.0, todayDate = fixedToday)
        assertEquals(2, streaks.gold.currentStreakDays)
        assertFalse(streaks.gold.isTodayCompleted)
        assertEquals(2, streaks.gold.bestStreakDays)
    }

    @Test
    fun calculateStreaks_yesterdayMissed_resetsCurrentStreakToZero() {
        val history = listOf(
            DailyMetricRecord("2026-11-05", calories = 2000.0, waterMl = 2500.0, hasEntry = true),
            DailyMetricRecord("2026-11-06", calories = 2000.0, waterMl = 2500.0, hasEntry = true),
            DailyMetricRecord("2026-11-07", calories = 0.0, waterMl = 0.0, hasEntry = false), // missed yesterday
            DailyMetricRecord("2026-11-08", calories = 0.0, waterMl = 0.0, hasEntry = false), // today in progress
        )

        val streaks = StreakRules.calculateStreaks(history, calGoal = 2000.0, waterGoal = 2500.0, todayDate = fixedToday)
        assertEquals(0, streaks.gold.currentStreakDays)
        assertEquals(2, streaks.gold.bestStreakDays)
    }

    @Test
    fun buildActivityStrip_returnsSevenDaysEndingToday() {
        val history = listOf(
            DailyMetricRecord("2026-11-02", calories = 2000.0, waterMl = 2500.0, hasEntry = true), // Gold
            DailyMetricRecord("2026-11-03", calories = 500.0, waterMl = 2500.0, hasEntry = true),  // Silver
            DailyMetricRecord("2026-11-04", calories = 500.0, waterMl = 500.0, hasEntry = true),   // Bronze
            DailyMetricRecord("2026-11-05", calories = 0.0, waterMl = 0.0, hasEntry = false),       // None
            DailyMetricRecord("2026-11-06", calories = 2000.0, waterMl = 0.0, hasEntry = true),     // Gold
            DailyMetricRecord("2026-11-07", calories = 2000.0, waterMl = 2500.0, hasEntry = true), // Gold
            DailyMetricRecord("2026-11-08", calories = 0.0, waterMl = 0.0, hasEntry = false),       // Today, None yet
        )

        val strip = StreakRules.buildActivityStrip(history, calGoal = 2000.0, waterGoal = 2500.0, todayDate = fixedToday)
        assertEquals(7, strip.size)
        assertEquals("2026-11-02", strip.first().dateIso)
        assertEquals(StreakTier.GOLD, strip.first().highestTier)
        assertFalse(strip.first().isToday)

        val today = strip.last()
        assertEquals("2026-11-08", today.dateIso)
        assertTrue(today.isToday)
        assertEquals(StreakTier.NONE, today.highestTier)
    }
}
