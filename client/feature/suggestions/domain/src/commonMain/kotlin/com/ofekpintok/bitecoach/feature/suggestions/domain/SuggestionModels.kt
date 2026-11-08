package com.ofekpintok.bitecoach.feature.suggestions.domain

public enum class SuggestionActionType {
    LOG_TEXT,
    ADD_WATER_GLASS,
    DAILY_REMAINING
}

public data class QuickSuggestion(
    val id: String,
    val label: String,
    val rawQuery: String,
    val actionType: SuggestionActionType,
    val frequencyCount: Int = 0,
    val lastUsedEpochMillis: Long = 0L
)

public data class DailyRemainingSummary(
    val caloriesRemaining: Int,
    val proteinRemainingGrams: Int,
    val carbsRemainingGrams: Int,
    val fatRemainingGrams: Int,
    val waterGlassesRemaining: Int
)
