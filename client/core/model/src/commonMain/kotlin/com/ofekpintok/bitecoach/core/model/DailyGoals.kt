package com.ofekpintok.bitecoach.core.model

import kotlinx.serialization.Serializable

@Serializable
public data class DailyGoals(
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val waterMl: Int
)
