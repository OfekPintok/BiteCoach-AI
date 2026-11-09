package com.ofekpintok.bitecoach.core.database

import kotlinx.serialization.Serializable

@Serializable
public data class MealItemEntity(
    val id: String,
    val name: String,
    val emoji: String,
    val portionDescription: String,
    val grams: Int,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val waterMl: Int = 0
)

@Serializable
public data class MealChatInteractionEntity(
    val id: String,
    val rawInput: String,
    val openingText: String,
    val timestampEpochMillis: Long
)

@Serializable
public data class MealEntity(
    val clientId: String,
    val serverId: String? = null,
    val timestampEpochMillis: Long,
    val rawInput: String,
    val openingText: String,
    val items: List<MealItemEntity>,
    val totalCalories: Int,
    val totalProteinGrams: Double,
    val totalCarbsGrams: Double,
    val totalFatGrams: Double,
    val totalWaterMl: Int,
    val coachTip: String,
    val note: String? = null,
    val source: String = "AI",
    val syncStatus: String = "PENDING",
    val localRevision: Long = 1L,
    val chatInteractions: List<MealChatInteractionEntity> = emptyList()
)

@Serializable
public data class DailySummaryEntity(
    val dateIso: String,
    val mealCount: Int,
    val totalCalories: Int,
    val lastMealPreview: String? = null
)
