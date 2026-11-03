package com.ofekpintok.bitecoach.core.model

import kotlin.math.ceil
import kotlin.math.round

public object HydrationConstants {
    public const val WATER_GLASS_ML: Int = 250

    public fun glassGoal(waterGoalMl: Int): Int {
        if (waterGoalMl <= 0) return 0
        return ceil(waterGoalMl.toDouble() / WATER_GLASS_ML).toInt()
    }

    public fun glassesConsumed(waterMl: Int): Double {
        if (waterMl <= 0) return 0.0
        return round((waterMl.toDouble() / WATER_GLASS_ML) * 10.0) / 10.0
    }
}
