package com.ofekpintok.bitecoach.feature.feed.api

import com.ofekpintok.bitecoach.core.model.MacroNutrients
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

public data class MealHistoryEntry(
    val clientId: String,
    val timestampEpochMillis: Long,
    val date: LocalDate,
    val localTime: LocalTime,
    val rawInput: String,
    val totals: MacroNutrients
)

public data class DailyThreadSummary(
    val date: LocalDate,
    val mealCount: Int,
    val totalCalories: Int,
    val lastMealPreview: String?
)
