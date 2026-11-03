package com.ofekpintok.bitecoach.core.aiparser

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import kotlinx.coroutines.flow.Flow

public data class ParsedMealItem(
    val name: String,
    val emoji: String,
    val portionDescription: String,
    val grams: Int,
    val macros: MacroNutrients
)

public data class ParsedMeal(
    val openingText: String,
    val items: List<ParsedMealItem>,
    val totals: MacroNutrients,
    val coachTip: String
)

public sealed interface ParseMealStreamEvent {
    public data class Status(val message: String) : ParseMealStreamEvent
    public data class Completed(val meal: ParsedMeal) : ParseMealStreamEvent
    public data class Failed(val exception: AppException) : ParseMealStreamEvent
}

public interface MealParser {
    public suspend fun parseMeal(rawText: String): Result<ParsedMeal>
    public fun parseMealStream(rawText: String): Flow<ParseMealStreamEvent>
}
