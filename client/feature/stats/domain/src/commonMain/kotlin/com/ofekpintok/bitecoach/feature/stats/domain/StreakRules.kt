package com.ofekpintok.bitecoach.feature.stats.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.math.max

public object StreakRules {

    public fun qualifyDay(
        calories: Double,
        waterMl: Double,
        hasEntry: Boolean,
        calGoal: Double,
        waterGoal: Double,
    ): Set<StreakTier> {
        val tiers = mutableSetOf<StreakTier>()

        if (hasEntry || calories > 0.0 || waterMl > 0.0) {
            tiers.add(StreakTier.BRONZE)
        }

        if (waterGoal > 0.0 && waterMl >= waterGoal) {
            tiers.add(StreakTier.SILVER)
        }

        if (calGoal > 0.0 && calories >= (calGoal * 0.85) && calories <= (calGoal * 1.15)) {
            tiers.add(StreakTier.GOLD)
        }

        return tiers
    }

    public fun highestTier(tiers: Set<StreakTier>): StreakTier = when {
        StreakTier.GOLD in tiers -> StreakTier.GOLD
        StreakTier.SILVER in tiers -> StreakTier.SILVER
        StreakTier.BRONZE in tiers -> StreakTier.BRONZE
        else -> StreakTier.NONE
    }

    public fun calculateStreaks(
        history: List<DailyMetricRecord>,
        calGoal: Double,
        waterGoal: Double,
        todayDate: LocalDate,
    ): StreaksInfo {
        val recordsByDate = history.associateBy { it.dateIso }
        return StreaksInfo(
            bronze = computeSummaryForTier(StreakTier.BRONZE, recordsByDate, calGoal, waterGoal, todayDate),
            silver = computeSummaryForTier(StreakTier.SILVER, recordsByDate, calGoal, waterGoal, todayDate),
            gold = computeSummaryForTier(StreakTier.GOLD, recordsByDate, calGoal, waterGoal, todayDate),
        )
    }

    public fun buildActivityStrip(
        history: List<DailyMetricRecord>,
        calGoal: Double,
        waterGoal: Double,
        todayDate: LocalDate,
    ): List<DayActivity> {
        val recordsByDate = history.associateBy { it.dateIso }
        return (6 downTo 0).map { offset ->
            val date = todayDate.minus(offset, DateTimeUnit.DAY)
            val dateIso = date.toString()
            val record = recordsByDate[dateIso]
            val tiers = if (record != null) {
                qualifyDay(record.calories, record.waterMl, record.hasEntry, calGoal, waterGoal)
            } else {
                emptySet()
            }
            DayActivity(
                dateIso = dateIso,
                highestTier = highestTier(tiers),
                isToday = offset == 0,
            )
        }
    }

    private fun computeSummaryForTier(
        tier: StreakTier,
        recordsByDate: Map<String, DailyMetricRecord>,
        calGoal: Double,
        waterGoal: Double,
        todayDate: LocalDate,
    ): StreakSummary {
        val todayIso = todayDate.toString()
        val yesterdayIso = todayDate.minus(1, DateTimeUnit.DAY).toString()

        val todayRecord = recordsByDate[todayIso]
        val isTodayCompleted = todayRecord != null && tier in qualifyDay(
            todayRecord.calories,
            todayRecord.waterMl,
            todayRecord.hasEntry,
            calGoal,
            waterGoal,
        )

        val yesterdayRecord = recordsByDate[yesterdayIso]
        val isYesterdayCompleted = yesterdayRecord != null && tier in qualifyDay(
            yesterdayRecord.calories,
            yesterdayRecord.waterMl,
            yesterdayRecord.hasEntry,
            calGoal,
            waterGoal,
        )

        // Calculate current streak
        val currentStreakDays = when {
            isTodayCompleted -> {
                // Streak runs through today
                countConsecutiveDaysEndingAt(todayDate, tier, recordsByDate, calGoal, waterGoal)
            }
            isYesterdayCompleted -> {
                // Today in-progress, preserve streak through yesterday
                countConsecutiveDaysEndingAt(todayDate.minus(1, DateTimeUnit.DAY), tier, recordsByDate, calGoal, waterGoal)
            }
            else -> 0
        }

        // Calculate best streak across all historical records
        val allDates = recordsByDate.keys.mapNotNull {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }.sorted()

        var bestStreak = 0
        var currentRun = 0
        var prevDate: LocalDate? = null

        for (date in allDates) {
            val record = recordsByDate[date.toString()]
            val qualified = record != null && tier in qualifyDay(
                record.calories,
                record.waterMl,
                record.hasEntry,
                calGoal,
                waterGoal,
            )

            if (qualified) {
                if (prevDate != null && date == prevDate.minus(-1, DateTimeUnit.DAY)) {
                    currentRun++
                } else {
                    currentRun = 1
                }
                prevDate = date
                bestStreak = max(bestStreak, currentRun)
            } else {
                currentRun = 0
                prevDate = null
            }
        }

        bestStreak = max(bestStreak, currentStreakDays)

        return StreakSummary(
            currentStreakDays = currentStreakDays,
            bestStreakDays = bestStreak,
            isTodayCompleted = isTodayCompleted,
        )
    }

    private fun countConsecutiveDaysEndingAt(
        endDate: LocalDate,
        tier: StreakTier,
        recordsByDate: Map<String, DailyMetricRecord>,
        calGoal: Double,
        waterGoal: Double,
    ): Int {
        var count = 0
        var checkDate = endDate
        while (true) {
            val rec = recordsByDate[checkDate.toString()]
            val qualified = rec != null && tier in qualifyDay(
                rec.calories,
                rec.waterMl,
                rec.hasEntry,
                calGoal,
                waterGoal,
            )
            if (qualified) {
                count++
                checkDate = checkDate.minus(1, DateTimeUnit.DAY)
            } else {
                break
            }
        }
        return count
    }
}
