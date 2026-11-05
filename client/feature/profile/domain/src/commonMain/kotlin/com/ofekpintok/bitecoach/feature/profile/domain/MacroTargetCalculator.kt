package com.ofekpintok.bitecoach.feature.profile.domain

import com.ofekpintok.bitecoach.core.model.DailyGoals
import kotlin.math.roundToInt

public data class MacroSplitPercentages(
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int
) {
    public val totalPct: Int get() = proteinPct + carbsPct + fatPct
}

public object MacroTargetCalculator {
    public const val PROTEIN_KCAL_PER_GRAM: Double = 4.0
    public const val CARBS_KCAL_PER_GRAM: Double = 4.0
    public const val FAT_KCAL_PER_GRAM: Double = 9.0

    public const val MIN_CALORIES: Int = 1200
    public const val MAX_CALORIES: Int = 3500
    public const val CALORIE_STEP: Int = 25

    public const val MIN_WATER_ML: Int = 1000
    public const val MAX_WATER_ML: Int = 5000
    public const val WATER_STEP_ML: Int = 250

    /**
     * Computes percentage split (Protein / Carbs / Fat) from gram values, guaranteed to sum to 100%.
     */
    public fun computeSplitPercentages(goals: DailyGoals): MacroSplitPercentages {
        val pKcal = goals.proteinGrams * PROTEIN_KCAL_PER_GRAM
        val cKcal = goals.carbsGrams * CARBS_KCAL_PER_GRAM
        val fKcal = goals.fatGrams * FAT_KCAL_PER_GRAM
        val totalEnergy = (pKcal + cKcal + fKcal).coerceAtLeast(1.0)

        val pPct = ((pKcal / totalEnergy) * 100.0).roundToInt().coerceIn(0, 100)
        val cPct = ((cKcal / totalEnergy) * 100.0).roundToInt().coerceIn(0, 100 - pPct)
        val fPct = (100 - pPct - cPct).coerceAtLeast(0)
        return MacroSplitPercentages(proteinPct = pPct, carbsPct = cPct, fatPct = fPct)
    }

    /**
     * Adjusting calories scales all three macro gram amounts proportionally according to the current split.
     */
    public fun adjustCalories(current: DailyGoals, newCalories: Int): DailyGoals {
        val targetCalories = newCalories.coerceAtLeast(1)
        val split = computeSplitPercentages(current)

        val pShare = split.proteinPct / 100.0
        val cShare = split.carbsPct / 100.0
        val fShare = split.fatPct / 100.0

        val newProtein = ((targetCalories * pShare) / PROTEIN_KCAL_PER_GRAM).roundToInt().coerceAtLeast(1).toDouble()
        val newCarbs = ((targetCalories * cShare) / CARBS_KCAL_PER_GRAM).roundToInt().coerceAtLeast(1).toDouble()
        val newFat = ((targetCalories * fShare) / FAT_KCAL_PER_GRAM).roundToInt().coerceAtLeast(1).toDouble()

        return current.copy(
            calories = targetCalories,
            proteinGrams = newProtein,
            carbsGrams = newCarbs,
            fatGrams = newFat
        )
    }

    /**
     * Adjusting an individual macro's grams updates total calories accordingly while keeping the other two macros unchanged.
     */
    public fun adjustProteinGrams(current: DailyGoals, newProteinGrams: Double): DailyGoals {
        val clampedProtein = newProteinGrams.roundToInt().coerceAtLeast(1).toDouble()
        val updatedCalories = recalculateCalories(clampedProtein, current.carbsGrams, current.fatGrams)
        return current.copy(calories = updatedCalories, proteinGrams = clampedProtein)
    }

    public fun adjustCarbsGrams(current: DailyGoals, newCarbsGrams: Double): DailyGoals {
        val clampedCarbs = newCarbsGrams.roundToInt().coerceAtLeast(1).toDouble()
        val updatedCalories = recalculateCalories(current.proteinGrams, clampedCarbs, current.fatGrams)
        return current.copy(calories = updatedCalories, carbsGrams = clampedCarbs)
    }

    public fun adjustFatGrams(current: DailyGoals, newFatGrams: Double): DailyGoals {
        val clampedFat = newFatGrams.roundToInt().coerceAtLeast(1).toDouble()
        val updatedCalories = recalculateCalories(current.proteinGrams, current.carbsGrams, clampedFat)
        return current.copy(calories = updatedCalories, fatGrams = clampedFat)
    }

    public fun adjustWaterMl(current: DailyGoals, newWaterMl: Int): DailyGoals {
        val snapped = ((newWaterMl.toDouble() / WATER_STEP_ML).roundToInt() * WATER_STEP_ML)
            .coerceIn(MIN_WATER_ML, MAX_WATER_ML)
        return current.copy(waterMl = snapped)
    }

    private fun recalculateCalories(proteinGrams: Double, carbsGrams: Double, fatGrams: Double): Int =
        (proteinGrams * PROTEIN_KCAL_PER_GRAM +
            carbsGrams * CARBS_KCAL_PER_GRAM +
            fatGrams * FAT_KCAL_PER_GRAM).roundToInt().coerceAtLeast(1)
}
