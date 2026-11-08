package com.ofekpintok.bitecoach.feature.feed.domain

import com.ofekpintok.bitecoach.core.model.MacroNutrients
import kotlinx.datetime.LocalDate

public enum class MealSource {
    AI,
    MANUAL,
    MANUAL_EDITED
}

public enum class SyncStatus {
    PENDING,
    SYNCED,
    FAILED
}

public data class MealItem(
    val id: String,
    val name: String,
    val emoji: String,
    val portionDescription: String,
    val grams: Int,
    val macros: MacroNutrients
)

public data class Meal(
    val clientId: String,
    val serverId: String? = null,
    val timestampEpochMillis: Long,
    val rawInput: String,
    val openingText: String,
    val items: List<MealItem>,
    val totals: MacroNutrients,
    val coachTip: String,
    val note: String? = null,
    val source: MealSource = MealSource.AI,
    val syncStatus: SyncStatus = SyncStatus.PENDING
)

public data class DailyLog(
    val date: LocalDate,
    val meals: List<Meal>,
    val waterIntakeMl: Int = 0,
    val totals: MacroNutrients
)
