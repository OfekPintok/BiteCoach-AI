package com.ofekpintok.bitecoach.feature.profile.domain

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.DailyGoals
import kotlin.math.roundToInt

public class CalculateBaselineGoalsUseCase {
    public operator fun invoke(metrics: BodyMetrics): Result<DailyGoals> {
        if (metrics.ageYears <= 0 || metrics.heightCm <= 0 || metrics.weightKg <= 0.0) {
            return Result.failure(AppException.ValidationException("Age, height, and weight must be > 0"))
        }
        val sexOffset = when (metrics.sex) {
            BiologicalSex.MALE -> 5.0
            BiologicalSex.FEMALE -> -161.0
            BiologicalSex.OTHER -> -78.0
        }
        val bmr = 10.0 * metrics.weightKg + 6.25 * metrics.heightCm - 5.0 * metrics.ageYears + sexOffset
        val rawCalories = bmr * metrics.activityLevel.multiplier + metrics.objective.calorieDelta
        val calories = ((rawCalories / MacroTargetCalculator.CALORIE_STEP).roundToInt() * MacroTargetCalculator.CALORIE_STEP)
            .coerceIn(MacroTargetCalculator.MIN_CALORIES, MacroTargetCalculator.MAX_CALORIES)

        // Default 30% Protein / 45% Carbs / 25% Fat baseline split
        val proteinGrams = ((calories * 0.30) / MacroTargetCalculator.PROTEIN_KCAL_PER_GRAM).roundToInt().toDouble()
        val carbsGrams = ((calories * 0.45) / MacroTargetCalculator.CARBS_KCAL_PER_GRAM).roundToInt().toDouble()
        val fatGrams = ((calories * 0.25) / MacroTargetCalculator.FAT_KCAL_PER_GRAM).roundToInt().toDouble()

        val rawWaterMl = metrics.weightKg * 35.0
        val waterMl = ((rawWaterMl / MacroTargetCalculator.WATER_STEP_ML).roundToInt() * MacroTargetCalculator.WATER_STEP_ML)
            .coerceIn(MacroTargetCalculator.MIN_WATER_ML, MacroTargetCalculator.MAX_WATER_ML)

        return Result.success(
            DailyGoals(
                calories = calories,
                proteinGrams = proteinGrams,
                carbsGrams = carbsGrams,
                fatGrams = fatGrams,
                waterMl = waterMl
            )
        )
    }
}
