package com.bitecoach.sdk.api.models

/**
 * Aggregated macronutrients and hydration for a meal.
 */
public data class MacroNutrients(
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val water: Int
)

/**
 * A single food item identified in a meal.
 *
 * @property name the food name, e.g. "Honeycrisp Apple".
 * @property emoji single emoji representing the item, e.g. "🍎".
 * @property portionDescription the amount as a person would say it, for display, e.g. "2 units (~364g)".
 * @property grams the estimated weight of the whole [portionDescription], in grams.
 */
public data class MealItem(
    val name: String,
    val emoji: String,
    val portionDescription: String,
    val grams: Int,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val water: Int
)

/**
 * The parsed result of a meal. [totals] are always computed from the sum of [items].
 */
public data class MealData(
    val openingText: String,
    val items: List<MealItem>,
    val totals: MacroNutrients,
    val coachTip: String
)