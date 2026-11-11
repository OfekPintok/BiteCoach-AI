package com.ofekpintok.bitecoach.feature.suggestions.domain

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime

public class ObserveQuickSuggestionsUseCase(
    private val repository: SuggestionsRepository,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider
) {
    public operator fun invoke(): Flow<List<QuickSuggestion>> =
        combine(
            repository.observeRecentMeals(days = LOOKBACK_DAYS),
            repository.observeTodayWaterIntakeMl(),
            repository.observeDailyGoals()
        ) { recentMeals, todayWaterMl, dailyGoals ->
            val nowDateTime = currentLocalDateTime()
            val today = nowDateTime.date
            val nowTime = nowDateTime.time
            val currentSlot = MealSlot.fromLocalTime(nowTime.hour)

            val loggedInCurrentSlotToday = recentMeals
                .asSequence()
                .filter { entry ->
                    entry.date == today && MealSlot.fromLocalTime(entry.localTime.hour) == currentSlot
                }
                .flatMap { entry ->
                    entry.rawInput.lines().map { line ->
                        line.trim().removePrefix("+").trim().lowercase()
                    }
                }
                .filter { it.isNotEmpty() }
                .toSet()

            val rankedHabits = rankHabitSuggestions(
                recentMeals = recentMeals,
                today = today,
                nowTime = nowTime,
                excludedNormalizedInputs = loggedInCurrentSlotToday
            )
            val waterGoalMl = dailyGoals?.waterMl ?: 0
            val includeWater = isHydrationBehindSchedule(
                consumedWaterMl = todayWaterMl,
                goalWaterMl = waterGoalMl,
                nowTime = nowTime
            )

            val result = mutableListOf<QuickSuggestion>()
            if (includeWater) {
                result += QuickSuggestion(
                    id = "water_glass_chip",
                    label = "1 glass of water",
                    rawQuery = "+ 1 glass of water",
                    actionType = SuggestionActionType.ADD_WATER_GLASS
                )
            }

            for (habit in rankedHabits) {
                if (result.size >= MAX_SUGGESTIONS) break
                if (result.none { it.rawQuery.equals(habit.rawQuery, ignoreCase = true) }) {
                    result += habit
                }
            }

            if (result.size < MAX_SUGGESTIONS) {
                val defaults = repository.getDefaultSuggestionsForSlot(currentSlot)
                for (defaultChip in defaults) {
                    if (result.size >= MAX_SUGGESTIONS) break
                    val normalizedQuery = defaultChip.rawQuery.trim().lowercase()
                    val normalizedLabel = defaultChip.label.trim().lowercase()
                    val alreadyLoggedToday = normalizedQuery in loggedInCurrentSlotToday ||
                        normalizedLabel in loggedInCurrentSlotToday
                    if (!alreadyLoggedToday &&
                        result.none { it.rawQuery.equals(defaultChip.rawQuery, ignoreCase = true) }
                    ) {
                        result += defaultChip
                    }
                }
            }

            result.take(MAX_SUGGESTIONS)
        }

    internal fun rankHabitSuggestions(
        recentMeals: List<MealHistoryEntry>,
        today: LocalDate,
        nowTime: LocalTime,
        excludedNormalizedInputs: Set<String>
    ): List<QuickSuggestion> {
        val windowEntries = recentMeals.filter { entry ->
            entry.date < today &&
                circularMinutesDistance(entry.localTime, nowTime) <= WINDOW_MINUTES
        }

        val items = windowEntries.flatMap { entry ->
            entry.rawInput.lines().mapNotNull { line ->
                val cleanLine = line.trim().removePrefix("+").trim()
                val normalized = cleanLine.lowercase()
                if (normalized.isNotEmpty() && normalized !in excludedNormalizedInputs) {
                    HabitSubItem(
                        display = cleanLine.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                        normalizedKey = normalized,
                        timestampEpochMillis = entry.timestampEpochMillis
                    )
                } else null
            }
        }

        return items
            .groupBy { it.normalizedKey }
            .map { (normalizedKey, group) ->
                val mostRecent = group.maxBy { it.timestampEpochMillis }
                QuickSuggestion(
                    id = "habit_$normalizedKey",
                    label = mostRecent.display,
                    rawQuery = mostRecent.display,
                    actionType = SuggestionActionType.LOG_TEXT,
                    frequencyCount = group.size,
                    lastUsedEpochMillis = mostRecent.timestampEpochMillis
                )
            }
            .sortedWith(
                compareByDescending<QuickSuggestion> { it.frequencyCount }
                    .thenByDescending { it.lastUsedEpochMillis }
            )
    }

    private data class HabitSubItem(
        val display: String,
        val normalizedKey: String,
        val timestampEpochMillis: Long
    )

    private fun isHydrationBehindSchedule(
        consumedWaterMl: Int,
        goalWaterMl: Int,
        nowTime: LocalTime
    ): Boolean {
        if (goalWaterMl <= 0 || consumedWaterMl >= goalWaterMl) return false
        val minutesSinceMidnight = nowTime.hour * 60 + nowTime.minute
        // Active waking window: 08:00 (480m) to 22:00 (1320m) = 840 minutes
        val expectedFraction = ((minutesSinceMidnight - 480).toDouble() / 840.0).coerceIn(0.15, 1.0)
        val expectedWaterMl = (goalWaterMl * expectedFraction).roundToInt()
        return consumedWaterMl < expectedWaterMl
    }

    private fun circularMinutesDistance(a: LocalTime, b: LocalTime): Int {
        val minutesA = a.hour * 60 + a.minute
        val minutesB = b.hour * 60 + b.minute
        val diff = abs(minutesA - minutesB)
        return min(diff, 24 * 60 - diff)
    }

    private fun currentLocalDateTime(): LocalDateTime =
        Instant.fromEpochMilliseconds(clockProvider.nowEpochMillis())
            .toLocalDateTime(timeZoneProvider.currentTimeZone())

    public companion object {
        public const val LOOKBACK_DAYS: Int = 14
        public const val WINDOW_MINUTES: Int = 90
        public const val MAX_SUGGESTIONS: Int = 3
    }
}

public class GetDailyRemainingSummaryUseCase(
    private val repository: SuggestionsRepository,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider
) {
    public operator fun invoke(): Flow<DailyRemainingSummary?> =
        combine(
            repository.observeRecentMeals(days = 2),
            repository.observeTodayWaterIntakeMl(),
            repository.observeDailyGoals()
        ) { recentMeals, todayWaterMl, maybeGoals ->
            val dailyGoals = maybeGoals ?: return@combine null
            val today = Instant.fromEpochMilliseconds(clockProvider.nowEpochMillis())
                .toLocalDateTime(timeZoneProvider.currentTimeZone())
                .date
            val todayMeals = recentMeals.filter { it.date == today }

            val consumedCalories = todayMeals.sumOf { it.totals.calories }
            val consumedProtein = todayMeals.sumOf { it.totals.proteinGrams }
            val consumedCarbs = todayMeals.sumOf { it.totals.carbsGrams }
            val consumedFat = todayMeals.sumOf { it.totals.fatGrams }

            val glassGoal = HydrationConstants.glassGoal(dailyGoals.waterMl)
            val glassesConsumed = (todayWaterMl / HydrationConstants.WATER_GLASS_ML)

            DailyRemainingSummary(
                caloriesRemaining = (dailyGoals.calories - consumedCalories).coerceAtLeast(0),
                proteinRemainingGrams = (dailyGoals.proteinGrams - consumedProtein).roundToInt().coerceAtLeast(0),
                carbsRemainingGrams = (dailyGoals.carbsGrams - consumedCarbs).roundToInt().coerceAtLeast(0),
                fatRemainingGrams = (dailyGoals.fatGrams - consumedFat).roundToInt().coerceAtLeast(0),
                waterGlassesRemaining = (glassGoal - glassesConsumed).coerceAtLeast(0)
            )
        }
}
