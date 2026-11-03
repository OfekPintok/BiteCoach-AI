package com.ofekpintok.bitecoach.mockbackend

import com.ofekpintok.bitecoach.core.aiparser.MealParser
import com.ofekpintok.bitecoach.core.aiparser.ParseMealStreamEvent
import com.ofekpintok.bitecoach.core.aiparser.ParsedMeal
import com.ofekpintok.bitecoach.core.aiparser.ParsedMealItem
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

public class FakeMealParser(
    private val streamDelayMs: Long = 0L
) : MealParser {

    override suspend fun parseMeal(rawText: String): Result<ParsedMeal> {
        val normalized = rawText.trim().lowercase()
        if (normalized.isBlank()) {
            return Result.failure(AppException.ValidationException("Meal text cannot be blank"))
        }
        if ("hallucinate" in normalized) {
            return Result.failure(
                AppException.HallucinationException("Couldn't verify macros for '$rawText'")
            )
        }
        if ("network_error" in normalized) {
            return Result.failure(
                AppException.NetworkException("Simulated network failure while parsing meal")
            )
        }
        return Result.success(buildFixtureFor(rawText, normalized))
    }

    override fun parseMealStream(rawText: String): Flow<ParseMealStreamEvent> = flow {
        emit(ParseMealStreamEvent.Status("Analyzing your meal..."))
        if (streamDelayMs > 0L) delay(streamDelayMs)
        emit(ParseMealStreamEvent.Status("Calculating macros & coach tip..."))
        if (streamDelayMs > 0L) delay(streamDelayMs)

        parseMeal(rawText).fold(
            onSuccess = { meal -> emit(ParseMealStreamEvent.Completed(meal)) },
            onFailure = { err ->
                val appErr = err as? AppException
                    ?: AppException.UnknownException(err.message ?: "Parse failed", err)
                emit(ParseMealStreamEvent.Failed(appErr))
            }
        )
    }

    private fun buildFixtureFor(rawText: String, normalized: String): ParsedMeal {
        return when {
            "apple" in normalized -> {
                val item = ParsedMealItem(
                    name = "Apple",
                    emoji = "🍎",
                    portionDescription = "2 medium",
                    grams = 360,
                    macros = MacroNutrients(
                        calories = 190,
                        proteinGrams = 1.1,
                        carbsGrams = 50.0,
                        fatGrams = 0.4,
                        waterMl = 0
                    )
                )
                ParsedMeal(
                    openingText = "Great afternoon snack! 🍎 Apples are packed with soluble fiber to keep your energy steady.",
                    items = listOf(item),
                    totals = item.macros,
                    coachTip = "Pair with a handful of almonds next time for extra protein and healthy fats."
                )
            }
            "avocado" in normalized -> {
                val toast = ParsedMealItem(
                    name = "Sourdough Toast",
                    emoji = "🍞",
                    portionDescription = "2 slices",
                    grams = 120,
                    macros = MacroNutrients(260, 9.0, 50.0, 2.0, 0)
                )
                val avocado = ParsedMealItem(
                    name = "Mashed Avocado",
                    emoji = "🥑",
                    portionDescription = "1 medium",
                    grams = 150,
                    macros = MacroNutrients(280, 3.0, 12.0, 25.0, 0)
                )
                val totals = toast.macros + avocado.macros
                ParsedMeal(
                    openingText = "Logged your Avocado Toast! 🥑 Healthy monounsaturated fats on deck.",
                    items = listOf(toast, avocado),
                    totals = totals,
                    coachTip = "Great source of potassium and heart-healthy fats."
                )
            }
            "coffee" in normalized -> {
                val item = ParsedMealItem(
                    name = "Coffee with Milk",
                    emoji = "☕",
                    portionDescription = "1 mug",
                    grams = 240,
                    macros = MacroNutrients(45, 2.5, 3.8, 2.0, 220)
                )
                ParsedMeal(
                    openingText = "Logged your coffee! ☕",
                    items = listOf(item),
                    totals = item.macros,
                    coachTip = "Counts toward your daily hydration too!"
                )
            }
            "water" in normalized || "bottle" in normalized -> {
                val ml = if ("half" in normalized) 250 else 500
                val item = ParsedMealItem(
                    name = "Water",
                    emoji = "💧",
                    portionDescription = "${ml}ml",
                    grams = ml,
                    macros = MacroNutrients(0, 0.0, 0.0, 0.0, ml)
                )
                ParsedMeal(
                    openingText = "Hydration logged! 💧",
                    items = listOf(item),
                    totals = item.macros,
                    coachTip = "Staying hydrated supports metabolism and focus."
                )
            }
            else -> {
                val item = ParsedMealItem(
                    name = rawText.trim().replaceFirstChar { it.uppercase() },
                    emoji = "🍽️",
                    portionDescription = "1 serving",
                    grams = 250,
                    macros = MacroNutrients(
                        calories = 320,
                        proteinGrams = 18.0,
                        carbsGrams = 35.0,
                        fatGrams = 12.0,
                        waterMl = 0
                    )
                )
                ParsedMeal(
                    openingText = "Got it! Logged your ${item.name}.",
                    items = listOf(item),
                    totals = item.macros,
                    coachTip = "Tap the portion badge if you want to adjust the gram weight."
                )
            }
        }
    }
}
