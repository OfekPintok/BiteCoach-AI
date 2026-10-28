package com.bitecoach.sdk.internal.network.models

import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MealData
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
internal data class ParseMealRequest(
    @SerialName("raw_input_text") val rawInputText: String
)

@Serializable
internal data class ParseMealResponse(
    @SerialName("cal") val calories: Int,
    @SerialName("pro") val protein: Int,
    @SerialName("carb") val carbs: Int,
    @SerialName("fat") val fat: Int,
    @SerialName("water") val water: Int
) {
    fun toPublicModel(): MealData {
        if (calories < 0 || protein < 0 || carbs < 0 || fat < 0 || water < 0) {
            throw BiteCoachException.HallucinationException("AI generated negative macro values")
        }

        if ((calories + protein + carbs + fat + water) == 0) {
            throw BiteCoachException.HallucinationException("No nutritional value detected in the input")
        }

        require((calories + protein + carbs + fat + water) > 0) {
            "Validation failed: No nutritional value detected in the input"
        }

        val calculatedCals = (protein * 4) + (carbs * 4) + (fat * 9)
        val allowedDeviation = maxOf(15, (calculatedCals * 0.20).toInt())
        val actualDeviation = abs(calculatedCals - calories)

        if (actualDeviation > allowedDeviation) {
            throw BiteCoachException.HallucinationException(
                "Physics violation: Calories ($calories) deviate too much from calculated macros ($calculatedCals)"
            )
        }

        return MealData(calories, protein, carbs, fat, water)
    }
}