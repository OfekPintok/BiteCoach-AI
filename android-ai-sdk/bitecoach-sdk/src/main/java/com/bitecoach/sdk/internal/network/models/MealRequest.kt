package com.bitecoach.sdk.internal.network.models

import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MacroNutrients
import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.api.models.MealItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

@Serializable
internal data class ParseMealRequest(
    @SerialName("raw_input_text") val rawInputText: String
)

@Serializable
internal data class ParseMealItemDto(
    @SerialName("name") val name: String,
    @SerialName("emoji") val emoji: String = DEFAULT_EMOJI,
    @SerialName("qty") val portionDescription: String,
    @SerialName("grams") val grams: Int,
    @SerialName("cal") val calories: Int,
    @SerialName("pro") val protein: Double,
    @SerialName("carb") val carbs: Double,
    @SerialName("fat") val fat: Double,
    @SerialName("water") val water: Int = 0
) {
    fun toPublicModel(): MealItem {
        if (name.isBlank() || portionDescription.isBlank()) {
            throw BiteCoachException.HallucinationException("AI generated an item without a name or quantity")
        }

        if (grams <= 0) {
            throw BiteCoachException.HallucinationException("AI generated a non-positive weight for '$name'")
        }

        if (!protein.isFinite() || !carbs.isFinite() || !fat.isFinite()) {
            throw BiteCoachException.HallucinationException("AI generated non-finite macro values")
        }

        if (calories < 0 || protein < 0.0 || carbs < 0.0 || fat < 0.0 || water < 0) {
            throw BiteCoachException.HallucinationException("AI generated negative macro values")
        }

        if (calories == 0 && protein == 0.0 && carbs == 0.0 && fat == 0.0 && water == 0) {
            throw BiteCoachException.HallucinationException("No nutritional value detected in the input")
        }

        val calculatedCals = (protein * 4.0) + (carbs * 4.0) + (fat * 9.0)
        val allowedDeviation = max(15.0, calculatedCals * 0.20)
        val actualDeviation = abs(calculatedCals - calories)

        if (actualDeviation > allowedDeviation) {
            throw BiteCoachException.HallucinationException(
                "Physics violation: Calories ($calories) deviate too much from calculated macros (${calculatedCals.toInt()})"
            )
        }

        val resolvedEmoji = emoji.trim().ifEmpty { DEFAULT_EMOJI }

        return MealItem(
            name = name.trim(),
            emoji = resolvedEmoji,
            portionDescription = portionDescription.trim(),
            grams = grams,
            calories = calories,
            protein = roundToOneDecimal(protein),
            carbs = roundToOneDecimal(carbs),
            fat = roundToOneDecimal(fat),
            water = water
        )
    }

    internal companion object {
        const val DEFAULT_EMOJI = "🍽️"
    }
}

@Serializable
internal data class ParseMealResponse(
    @SerialName("opening_text") val openingText: String = "",
    @SerialName("items") val items: List<ParseMealItemDto>,
    @SerialName("coach_tip") val coachTip: String = ""
) {
    fun toPublicModel(): MealData {
        if (items.isEmpty()) {
            throw BiteCoachException.HallucinationException("No nutritional value detected in the input")
        }

        val publicItems = items.map { it.toPublicModel() }
        return publicItems.toMealData(
            openingText = openingText.trim(),
            coachTip = coachTip.trim()
        )
    }
}

internal fun roundToOneDecimal(value: Double): Double = round(value * 10.0) / 10.0

/** Builds a [MealData] whose totals are the sum of the given items. */
internal fun List<MealItem>.toMealData(
    openingText: String = "",
    coachTip: String = ""
): MealData = MealData(
    openingText = openingText,
    items = this,
    totals = MacroNutrients(
        calories = sumOf { it.calories },
        protein = roundToOneDecimal(sumOf { it.protein }),
        carbs = roundToOneDecimal(sumOf { it.carbs }),
        fat = roundToOneDecimal(sumOf { it.fat }),
        water = sumOf { it.water }
    ),
    coachTip = coachTip
)