package com.ofekpintok.bitecoach.core.ui

import com.ofekpintok.bitecoach.core.model.MacroCalorieRatio
import kotlin.math.abs
import kotlin.math.roundToInt

public object NutritionFormatter {

    public fun formatCalories(calories: Int): String {
        val sign = if (calories < 0) "-" else ""
        val digits = abs(calories).toString()
        val grouped = buildString {
            for (i in digits.indices) {
                if (i > 0 && (digits.length - i) % 3 == 0) {
                    append(',')
                }
                append(digits[i])
            }
        }
        return "$sign$grouped"
    }

    public fun formatGrams(grams: Double, unit: String = "g"): String {
        val tenths = (grams * 10.0).roundToInt()
        val num = if (tenths % 10 == 0) {
            "${tenths / 10}"
        } else {
            val whole = tenths / 10
            val frac = abs(tenths % 10)
            "$whole.$frac"
        }
        return if (unit == "g") "$num$unit" else "$num $unit"
    }

    public fun formatWaterLiters(waterMl: Int): String {
        val safeMl = waterMl.coerceAtLeast(0)
        val hundredths = ((safeMl / 1000.0) * 100.0).roundToInt()
        val whole = hundredths / 100
        val rem = hundredths % 100
        return when {
            rem == 0 -> "${whole}.0L"
            rem % 10 == 0 -> "$whole.${rem / 10}L"
            else -> "$whole.${rem.toString().padStart(2, '0')}L"
        }
    }

    public fun formatMacroRatio(ratio: MacroCalorieRatio): String =
        "${ratio.carbsPercent}% C • ${ratio.fatPercent}% F • ${ratio.proteinPercent}% P"
}
