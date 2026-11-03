package com.ofekpintok.bitecoach.core.model

import kotlinx.serialization.Serializable
import kotlin.math.round
import kotlin.math.roundToInt

@Serializable
public data class MacroCalorieRatio(
    val carbsPercent: Int,
    val fatPercent: Int,
    val proteinPercent: Int
)

@Serializable
public data class MacroNutrients(
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val waterMl: Int
) {
    public operator fun plus(other: MacroNutrients): MacroNutrients = MacroNutrients(
        calories = calories + other.calories,
        proteinGrams = roundToOneDecimal(proteinGrams + other.proteinGrams),
        carbsGrams = roundToOneDecimal(carbsGrams + other.carbsGrams),
        fatGrams = roundToOneDecimal(fatGrams + other.fatGrams),
        waterMl = waterMl + other.waterMl
    )

    public fun scale(factor: Double): MacroNutrients {
        val safeFactor = factor.coerceAtLeast(0.0)
        return MacroNutrients(
            calories = (calories * safeFactor).roundToInt(),
            proteinGrams = roundToOneDecimal(proteinGrams * safeFactor),
            carbsGrams = roundToOneDecimal(carbsGrams * safeFactor),
            fatGrams = roundToOneDecimal(fatGrams * safeFactor),
            waterMl = (waterMl * safeFactor).roundToInt()
        )
    }

    public fun calorieRatio(): MacroCalorieRatio {
        val carbKcal = (carbsGrams.coerceAtLeast(0.0)) * 4.0
        val fatKcal = (fatGrams.coerceAtLeast(0.0)) * 9.0
        val proteinKcal = (proteinGrams.coerceAtLeast(0.0)) * 4.0
        val totalKcal = carbKcal + fatKcal + proteinKcal

        if (totalKcal <= 0.0) {
            return MacroCalorieRatio(carbsPercent = 0, fatPercent = 0, proteinPercent = 0)
        }

        var cPct = ((carbKcal / totalKcal) * 100.0).roundToInt()
        var fPct = ((fatKcal / totalKcal) * 100.0).roundToInt()
        var pPct = ((proteinKcal / totalKcal) * 100.0).roundToInt()

        val diff = 100 - (cPct + fPct + pPct)
        if (diff != 0) {
            when {
                carbKcal >= fatKcal && carbKcal >= proteinKcal -> cPct += diff
                fatKcal >= carbKcal && fatKcal >= proteinKcal -> fPct += diff
                else -> pPct += diff
            }
        }

        return MacroCalorieRatio(
            carbsPercent = cPct,
            fatPercent = fPct,
            proteinPercent = pPct
        )
    }

    public companion object {
        public val ZERO: MacroNutrients = MacroNutrients(
            calories = 0,
            proteinGrams = 0.0,
            carbsGrams = 0.0,
            fatGrams = 0.0,
            waterMl = 0
        )

        private fun roundToOneDecimal(value: Double): Double = round(value * 10.0) / 10.0
    }
}
