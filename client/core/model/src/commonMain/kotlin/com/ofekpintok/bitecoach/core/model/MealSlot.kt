package com.ofekpintok.bitecoach.core.model

public enum class MealSlot {
    BREAKFAST,       // 05:00 - 10:59
    LUNCH,           // 11:00 - 13:59
    AFTERNOON_SNACK, // 14:00 - 17:59
    DINNER,          // 18:00 - 21:59
    LATE_SNACK;      // 22:00 - 04:59

    public companion object {
        public fun fromLocalTime(hour: Int): MealSlot {
            val normalizedHour = ((hour % 24) + 24) % 24
            return when (normalizedHour) {
                in 5..10 -> BREAKFAST
                in 11..13 -> LUNCH
                in 14..17 -> AFTERNOON_SNACK
                in 18..21 -> DINNER
                else -> LATE_SNACK
            }
        }
    }
}
