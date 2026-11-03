package com.ofekpintok.bitecoach.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class MealSlotTest {

    @Test
    fun mealSlotResolvesEachHourWindowToExpectedSlot() {
        assertEquals(MealSlot.BREAKFAST, MealSlot.fromLocalTime(8))
        assertEquals(MealSlot.LUNCH, MealSlot.fromLocalTime(13))
        assertEquals(MealSlot.AFTERNOON_SNACK, MealSlot.fromLocalTime(14))
        assertEquals(MealSlot.DINNER, MealSlot.fromLocalTime(19))
        assertEquals(MealSlot.LATE_SNACK, MealSlot.fromLocalTime(23))
        assertEquals(MealSlot.LATE_SNACK, MealSlot.fromLocalTime(2))
    }
}
