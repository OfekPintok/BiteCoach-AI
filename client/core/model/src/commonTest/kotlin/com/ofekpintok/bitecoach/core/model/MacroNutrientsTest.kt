package com.ofekpintok.bitecoach.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class MacroNutrientsTest {

    @Test
    fun plusSumsAllMacrosAndRoundsToOneDecimal() {
        val first = MacroNutrients(
            calories = 155,
            proteinGrams = 12.6,
            carbsGrams = 1.1,
            fatGrams = 10.6,
            waterMl = 0
        )
        val second = MacroNutrients(
            calories = 150,
            proteinGrams = 5.3,
            carbsGrams = 27.2,
            fatGrams = 2.6,
            waterMl = 250
        )

        val sum = first + second

        assertEquals(305, sum.calories)
        assertEquals(17.9, sum.proteinGrams)
        assertEquals(28.3, sum.carbsGrams)
        assertEquals(13.2, sum.fatGrams)
        assertEquals(250, sum.waterMl)
    }

    @Test
    fun scaleMultipliesMacrosAndCaloriesProportionally() {
        val original = MacroNutrients(
            calories = 190,
            proteinGrams = 1.1,
            carbsGrams = 50.0,
            fatGrams = 0.4,
            waterMl = 300
        )

        val halved = original.scale(0.5)

        assertEquals(95, halved.calories)
        assertEquals(0.6, halved.proteinGrams)
        assertEquals(25.0, halved.carbsGrams)
        assertEquals(0.2, halved.fatGrams)
        assertEquals(150, halved.waterMl)
    }

    @Test
    fun calorieRatioComputesEnergyPercentagesMatchingDesign() {
        val appleMacros = MacroNutrients(
            calories = 190,
            proteinGrams = 1.1,
            carbsGrams = 50.0,
            fatGrams = 0.4,
            waterMl = 0
        )

        val ratio = appleMacros.calorieRatio()

        assertEquals(96, ratio.carbsPercent)
        assertEquals(2, ratio.fatPercent)
        assertEquals(2, ratio.proteinPercent)
        assertEquals(100, ratio.carbsPercent + ratio.fatPercent + ratio.proteinPercent)
    }

    @Test
    fun calorieRatioReturnsZerosWhenAllMacrosAreZero() {
        val waterOnly = MacroNutrients(
            calories = 0,
            proteinGrams = 0.0,
            carbsGrams = 0.0,
            fatGrams = 0.0,
            waterMl = 250
        )

        assertEquals(MacroCalorieRatio(0, 0, 0), waterOnly.calorieRatio())
    }
}
