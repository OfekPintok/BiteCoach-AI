package com.ofekpintok.bitecoach.core.ui

import com.ofekpintok.bitecoach.core.model.MacroCalorieRatio
import kotlin.test.Test
import kotlin.test.assertEquals

class NutritionFormatterTest {

    @Test
    fun formatCaloriesInsertsThousandsSeparator() {
        assertEquals("0", NutritionFormatter.formatCalories(0))
        assertEquals("551", NutritionFormatter.formatCalories(551))
        assertEquals("1,299", NutritionFormatter.formatCalories(1299))
        assertEquals("1,850", NutritionFormatter.formatCalories(1850))
    }

    @Test
    fun formatGramsTrimsTrailingZeroOrKeepsOneDecimal() {
        assertEquals("50g", NutritionFormatter.formatGrams(50.0))
        assertEquals("0.4g", NutritionFormatter.formatGrams(0.4))
        assertEquals("1.1g", NutritionFormatter.formatGrams(1.1))
    }

    @Test
    fun formatGramsWithHebrewUnit() {
        assertEquals("200 גרם", NutritionFormatter.formatGrams(200.0, "גרם"))
        assertEquals("0.4 גרם", NutritionFormatter.formatGrams(0.4, "גרם"))
        assertEquals("1.1 גרם", NutritionFormatter.formatGrams(1.1, "גרם"))
    }

    @Test
    fun formatWaterLitersFormatsToLiters() {
        assertEquals("1.5L", NutritionFormatter.formatWaterLiters(1500))
        assertEquals("1.8L", NutritionFormatter.formatWaterLiters(1800))
        assertEquals("2.5L", NutritionFormatter.formatWaterLiters(2500))
        assertEquals("1.65L", NutritionFormatter.formatWaterLiters(1650))
    }

    @Test
    fun formatMacroRatioMatchesStitchDesignString() {
        val ratio = MacroCalorieRatio(carbsPercent = 96, fatPercent = 2, proteinPercent = 2)
        assertEquals("96% C • 2% F • 2% P", NutritionFormatter.formatMacroRatio(ratio))
    }
}
