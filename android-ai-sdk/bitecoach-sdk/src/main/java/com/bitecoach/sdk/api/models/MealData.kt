package com.bitecoach.sdk.api.models

/**
 * A single food item identified in a meal.
 *
 * @property name the food name, e.g. "cream cheese".
 * @property quantity the amount as a person would say it, for display, e.g. "1 tbsp" or "2 large".
 * @property grams the estimated weight of the whole [quantity], in grams.
 */
public data class MealItem(
    val name: String,
    val quantity: String,
    val grams: Int,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val water: Int
)

/**
 * The parsed result of a meal. The top-level nutrition values are always the sum of [items].
 */
public data class MealData(
    val items: List<MealItem>,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val water: Int
)