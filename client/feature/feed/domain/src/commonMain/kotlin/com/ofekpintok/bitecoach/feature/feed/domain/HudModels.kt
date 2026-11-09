package com.ofekpintok.bitecoach.feature.feed.domain

import com.ofekpintok.bitecoach.core.model.MealSlot
import kotlinx.datetime.LocalDate

public data class MetricProgress(
    val consumed: Double,
    val goal: Double,
    val isOverGoal: Boolean
)

public data class HydrationHudProgress(
    val consumedMl: Int,
    val goalMl: Int,
    val glassesConsumed: Double,
    val glassGoal: Int,
    val isOverGoal: Boolean
)

public data class NutritionHudSnapshot(
    val date: LocalDate,
    val caloriesConsumed: Int,
    val calorieGoal: Int,
    val caloriesRemaining: Int,
    val isCaloriesOverGoal: Boolean,
    val protein: MetricProgress,
    val carbs: MetricProgress,
    val fat: MetricProgress,
    val hydration: HydrationHudProgress
)

public data class SlottedMeals(
    val slot: MealSlot,
    val meals: List<Meal>
) {
    public val uniqueChatInteractions: List<MealChatInteraction>
        get() = meals.flatMap { meal ->
            meal.chatInteractions.ifEmpty {
                listOf(
                    MealChatInteraction(
                        id = "chat_${meal.clientId}",
                        rawInput = meal.rawInput,
                        openingText = meal.openingText,
                        timestampEpochMillis = meal.timestampEpochMillis
                    )
                )
            }
        }.distinctBy { it.id }.sortedBy { it.timestampEpochMillis }
}
