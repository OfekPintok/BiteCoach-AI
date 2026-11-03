package com.ofekpintok.bitecoach.core.aiparser

import com.bitecoach.sdk.BiteCoachSdkClient
import com.bitecoach.sdk.api.events.ParseMealEvent
import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.api.models.MealItem
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

public class SdkMealParserAdapter(
    private val sdkClient: BiteCoachSdkClient
) : MealParser {

    override suspend fun parseMeal(rawText: String): Result<ParsedMeal> {
        return sdkClient.parseMeal(rawText).fold(
            onSuccess = { mealData -> Result.success(mealData.toParsedMeal()) },
            onFailure = { throwable -> Result.failure(throwable.toAppException()) }
        )
    }

    override fun parseMealStream(rawText: String): Flow<ParseMealStreamEvent> {
        return sdkClient.parseMealStream(rawText).map { event ->
            when (event) {
                is ParseMealEvent.StatusUpdate -> ParseMealStreamEvent.Status(event.message)
                is ParseMealEvent.Result -> ParseMealStreamEvent.Completed(event.mealData.toParsedMeal())
                is ParseMealEvent.Error -> ParseMealStreamEvent.Failed(event.exception.toAppException())
                else -> ParseMealStreamEvent.Failed(
                    AppException.UnknownException("Unrecognized SDK stream event: $event")
                )
            }
        }
    }

    private fun MealData.toParsedMeal(): ParsedMeal = ParsedMeal(
        openingText = openingText,
        items = items.map { it.toParsedMealItem() },
        totals = totals.toClientMacros(),
        coachTip = coachTip
    )

    private fun MealItem.toParsedMealItem(): ParsedMealItem = ParsedMealItem(
        name = name,
        emoji = emoji,
        portionDescription = portionDescription,
        grams = grams,
        macros = MacroNutrients(
            calories = calories,
            proteinGrams = protein,
            carbsGrams = carbs,
            fatGrams = fat,
            waterMl = water
        )
    )

    private fun com.bitecoach.sdk.api.models.MacroNutrients.toClientMacros(): MacroNutrients = MacroNutrients(
        calories = calories,
        proteinGrams = protein,
        carbsGrams = carbs,
        fatGrams = fat,
        waterMl = water
    )

    private fun Throwable.toAppException(): AppException = when (this) {
        is AppException -> this
        is BiteCoachException.HallucinationException -> AppException.HallucinationException(
            message = message ?: "AI hallucination detected",
            cause = this
        )
        is BiteCoachException.NetworkException -> AppException.NetworkException(
            message = message ?: "Network error",
            httpCode = httpCode,
            cause = this
        )
        is BiteCoachException.ParsingException -> AppException.ParsingException(
            message = message ?: "Failed to parse meal response",
            cause = this
        )
        is BiteCoachException.MealParsingStreamException -> AppException.NetworkException(
            message = message ?: "Stream error during meal parsing",
            cause = this
        )
        else -> AppException.UnknownException(
            message = message ?: "Unexpected error during meal parsing",
            cause = this
        )
    }
}
