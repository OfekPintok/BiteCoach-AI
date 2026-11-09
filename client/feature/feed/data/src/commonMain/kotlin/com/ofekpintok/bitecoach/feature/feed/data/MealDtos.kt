package com.ofekpintok.bitecoach.feature.feed.data

import kotlinx.serialization.Serializable

@Serializable
public data class MealMacrosDto(
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val waterMl: Int = 0
)

@Serializable
public data class MealItemDto(
    val id: String,
    val name: String,
    val emoji: String,
    val portionDescription: String,
    val grams: Int,
    val macros: MealMacrosDto
)

@Serializable
public data class MealChatInteractionDto(
    val id: String,
    val rawInput: String,
    val openingText: String,
    val timestampEpochMillis: Long
)

@Serializable
public data class MealDto(
    val serverId: String,
    val clientId: String,
    val timestampEpochMillis: Long,
    val rawInput: String,
    val openingText: String,
    val items: List<MealItemDto>,
    val totals: MealMacrosDto,
    val coachTip: String,
    val note: String? = null,
    val source: String = "AI",
    val chatInteractions: List<MealChatInteractionDto> = emptyList()
)

@Serializable
public data class CreateMealRequestDto(
    val clientId: String,
    val timestampEpochMillis: Long,
    val rawInput: String,
    val openingText: String,
    val items: List<MealItemDto>,
    val totals: MealMacrosDto,
    val coachTip: String,
    val note: String? = null,
    val source: String = "AI",
    val chatInteractions: List<MealChatInteractionDto> = emptyList()
)

@Serializable
public data class PatchMealRequestDto(
    val items: List<MealItemDto>,
    val totals: MealMacrosDto,
    val note: String? = null,
    val source: String = "MANUAL_EDITED",
    val rawInput: String? = null,
    val openingText: String? = null,
    val coachTip: String? = null,
    val chatInteractions: List<MealChatInteractionDto>? = null
)

@Serializable
public data class HydrationDto(
    val date: String,
    val waterMl: Int
)

@Serializable
public data class AddHydrationRequestDto(
    val date: String,
    val deltaMl: Int
)

@Serializable
public data class DailySummaryDto(
    val date: String,
    val mealCount: Int,
    val totalCalories: Int,
    val lastMealPreview: String? = null
)
