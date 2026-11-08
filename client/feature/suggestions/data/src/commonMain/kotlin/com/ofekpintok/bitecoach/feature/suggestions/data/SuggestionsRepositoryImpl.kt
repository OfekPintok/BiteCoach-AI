package com.ofekpintok.bitecoach.feature.suggestions.data

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryReader
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import com.ofekpintok.bitecoach.feature.suggestions.domain.QuickSuggestion
import com.ofekpintok.bitecoach.feature.suggestions.domain.SuggestionActionType
import com.ofekpintok.bitecoach.feature.suggestions.domain.SuggestionsRepository
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

public class SuggestionsRepositoryImpl(
    private val mealHistoryReader: MealHistoryReader,
    private val dailyGoalsProvider: DailyGoalsProvider,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider
) : SuggestionsRepository {

    override fun observeRecentMeals(days: Int): Flow<List<MealHistoryEntry>> {
        val today = currentLocalDate()
        val startDate = today.minus(days.coerceAtLeast(1), DateTimeUnit.DAY)
        return mealHistoryReader.observeMeals(startDate = startDate, endDate = today)
    }

    override fun observeTodayWaterIntakeMl(): Flow<Int> =
        mealHistoryReader.observeDailyWaterIntakeMl(currentLocalDate())

    override fun observeDailyGoals(): Flow<DailyGoals?> =
        dailyGoalsProvider.observeDailyGoals()

    override fun getDefaultSuggestionsForSlot(slot: MealSlot): List<QuickSuggestion> =
        when (slot) {
            MealSlot.BREAKFAST -> listOf(
                QuickSuggestion(
                    id = "def_breakfast_oats",
                    label = "Oatmeal & berries",
                    rawQuery = "1 bowl oatmeal with blueberries",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_breakfast_eggs",
                    label = "2 eggs & toast",
                    rawQuery = "2 scrambled eggs with avocado toast",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_breakfast_coffee",
                    label = "1 cup of coffee",
                    rawQuery = "1 cup of black coffee",
                    actionType = SuggestionActionType.LOG_TEXT
                )
            )
            MealSlot.LUNCH -> listOf(
                QuickSuggestion(
                    id = "def_lunch_chicken",
                    label = "Chicken & rice",
                    rawQuery = "Grilled chicken breast with rice and salad",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_lunch_salad",
                    label = "Salmon salad",
                    rawQuery = "Grilled salmon salad with olive oil",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_lunch_shake",
                    label = "Protein shake (25g)",
                    rawQuery = "Protein shake (25g)",
                    actionType = SuggestionActionType.LOG_TEXT
                )
            )
            MealSlot.AFTERNOON_SNACK -> listOf(
                QuickSuggestion(
                    id = "def_snack_shake",
                    label = "Protein shake (25g)",
                    rawQuery = "Protein shake (25g)",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_snack_yogurt",
                    label = "Greek yogurt",
                    rawQuery = "Greek yogurt with honey",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_snack_apple",
                    label = "1 cup of coffee",
                    rawQuery = "1 cup of black coffee",
                    actionType = SuggestionActionType.LOG_TEXT
                )
            )
            MealSlot.DINNER -> listOf(
                QuickSuggestion(
                    id = "def_dinner_salmon",
                    label = "Salmon & veggies",
                    rawQuery = "Baked salmon fillet with roasted vegetables",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_dinner_chicken",
                    label = "Chicken stir-fry",
                    rawQuery = "Chicken breast stir-fry with rice",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_dinner_shake",
                    label = "Protein shake (25g)",
                    rawQuery = "Protein shake (25g)",
                    actionType = SuggestionActionType.LOG_TEXT
                )
            )
            MealSlot.LATE_SNACK -> listOf(
                QuickSuggestion(
                    id = "def_late_yogurt",
                    label = "Greek yogurt",
                    rawQuery = "Greek yogurt with honey",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_late_shake",
                    label = "Protein shake (25g)",
                    rawQuery = "Protein shake (25g)",
                    actionType = SuggestionActionType.LOG_TEXT
                ),
                QuickSuggestion(
                    id = "def_late_almonds",
                    label = "Handful of almonds",
                    rawQuery = "1 handful of raw almonds (30g)",
                    actionType = SuggestionActionType.LOG_TEXT
                )
            )
        }

    private fun currentLocalDate(): LocalDate =
        Instant.fromEpochMilliseconds(clockProvider.nowEpochMillis())
            .toLocalDateTime(timeZoneProvider.currentTimeZone())
            .date
}
