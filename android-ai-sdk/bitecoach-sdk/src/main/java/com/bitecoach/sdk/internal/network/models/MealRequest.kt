package com.bitecoach.sdk.internal.network.models

import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.api.models.MealItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
internal data class ParseMealRequest(
    @SerialName("raw_input_text") val rawInputText: String
)

@Serializable
internal data class ParseMealItemDto(
    @SerialName("name") val name: String,
    @SerialName("qty") val quantity: String,
    @SerialName("grams") val grams: Int,
    @SerialName("cal") val calories: Int,
    @SerialName("pro") val protein: Int,
    @SerialName("carb") val carbs: Int,
    @SerialName("fat") val fat: Int,
    @SerialName("water") val water: Int
) {
    fun toPublicModel(): MealItem {
        if (name.isBlank() || quantity.isBlank()) {
            throw BiteCoachException.HallucinationException("AI generated an item without a name or quantity")
        }

        if (grams <= 0) {
            throw BiteCoachException.HallucinationException("AI generated a non-positive weight for '$name'")
        }

        if (calories < 0 || protein < 0 || carbs < 0 || fat < 0 || water < 0) {
            throw BiteCoachException.HallucinationException("AI generated negative macro values")
        }

        if ((calories + protein + carbs + fat + water) == 0) {
            throw BiteCoachException.HallucinationException("No nutritional value detected in the input")
        }

        val calculatedCals = (protein * 4) + (carbs * 4) + (fat * 9)
        val allowedDeviation = maxOf(15, (calculatedCals * 0.20).toInt())
        val actualDeviation = abs(calculatedCals - calories)

        if (actualDeviation > allowedDeviation) {
            throw BiteCoachException.HallucinationException(
                "Physics violation: Calories ($calories) deviate too much from calculated macros ($calculatedCals)"
            )
        }

        return MealItem(name, quantity, grams, calories, protein, carbs, fat, water)
    }
}

@Serializable
internal data class ParseMealResponse(
    @SerialName("items") val items: List<ParseMealItemDto>
) {
    fun toPublicModel(): MealData {
        if (items.isEmpty()) {
            throw BiteCoachException.HallucinationException("No nutritional value detected in the input")
        }

        return items.map { it.toPublicModel() }.toMealData()
    }
}

/** Builds a [MealData] whose totals are the sum of the given items. */
internal fun List<MealItem>.toMealData(): MealData = MealData(
    items = this,
    calories = sumOf { it.calories },
    protein = sumOf { it.protein },
    carbs = sumOf { it.carbs },
    fat = sumOf { it.fat },
    water = sumOf { it.water }
)