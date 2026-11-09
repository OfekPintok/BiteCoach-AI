package com.ofekpintok.bitecoach.feature.feed.data

import com.ofekpintok.bitecoach.core.database.MealChatInteractionEntity
import com.ofekpintok.bitecoach.core.database.MealEntity
import com.ofekpintok.bitecoach.core.database.MealItemEntity
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.feature.feed.domain.Meal
import com.ofekpintok.bitecoach.feature.feed.domain.MealChatInteraction
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.MealSource
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus

public object MealMapper {

    public fun MacroNutrients.toDto(): MealMacrosDto = MealMacrosDto(
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        waterMl = waterMl
    )

    public fun MealMacrosDto.toDomain(): MacroNutrients = MacroNutrients(
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        waterMl = waterMl
    )

    public fun MealItem.toDto(): MealItemDto = MealItemDto(
        id = id,
        name = name,
        emoji = emoji,
        portionDescription = portionDescription,
        grams = grams,
        macros = macros.toDto()
    )

    public fun MealItemDto.toDomain(): MealItem = MealItem(
        id = id,
        name = name,
        emoji = emoji,
        portionDescription = portionDescription,
        grams = grams,
        macros = macros.toDomain()
    )

    public fun MealChatInteraction.toDto(): MealChatInteractionDto = MealChatInteractionDto(
        id = id,
        rawInput = rawInput,
        openingText = openingText,
        timestampEpochMillis = timestampEpochMillis
    )

    public fun MealChatInteractionDto.toDomain(): MealChatInteraction = MealChatInteraction(
        id = id,
        rawInput = rawInput,
        openingText = openingText,
        timestampEpochMillis = timestampEpochMillis
    )

    public fun MealChatInteraction.toEntity(): MealChatInteractionEntity = MealChatInteractionEntity(
        id = id,
        rawInput = rawInput,
        openingText = openingText,
        timestampEpochMillis = timestampEpochMillis
    )

    public fun MealChatInteractionEntity.toDomain(): MealChatInteraction = MealChatInteraction(
        id = id,
        rawInput = rawInput,
        openingText = openingText,
        timestampEpochMillis = timestampEpochMillis
    )

    public fun MealDto.toDomain(
        syncStatus: SyncStatus = SyncStatus.SYNCED
    ): Meal = Meal(
        clientId = clientId,
        serverId = serverId,
        timestampEpochMillis = timestampEpochMillis,
        rawInput = rawInput,
        openingText = openingText,
        items = items.map { it.toDomain() },
        totals = totals.toDomain(),
        coachTip = coachTip,
        note = note,
        source = parseMealSource(source),
        syncStatus = syncStatus,
        chatInteractions = chatInteractions.map { it.toDomain() }.ifEmpty {
            listOf(
                MealChatInteraction(
                    id = "chat_$clientId",
                    rawInput = rawInput,
                    openingText = openingText,
                    timestampEpochMillis = timestampEpochMillis
                )
            )
        }
    )

    public fun Meal.toCreateRequestDto(): CreateMealRequestDto = CreateMealRequestDto(
        clientId = clientId,
        timestampEpochMillis = timestampEpochMillis,
        rawInput = rawInput,
        openingText = openingText,
        items = items.map { it.toDto() },
        totals = totals.toDto(),
        coachTip = coachTip,
        note = note,
        source = source.name,
        chatInteractions = chatInteractions.map { it.toDto() }
    )

    public fun Meal.toPatchRequestDto(): PatchMealRequestDto = PatchMealRequestDto(
        items = items.map { it.toDto() },
        totals = totals.toDto(),
        note = note,
        source = source.name,
        rawInput = rawInput,
        openingText = openingText,
        coachTip = coachTip,
        chatInteractions = chatInteractions.map { it.toDto() }
    )

    public fun MealItem.toEntity(): MealItemEntity = MealItemEntity(
        id = id,
        name = name,
        emoji = emoji,
        portionDescription = portionDescription,
        grams = grams,
        calories = macros.calories,
        proteinGrams = macros.proteinGrams,
        carbsGrams = macros.carbsGrams,
        fatGrams = macros.fatGrams,
        waterMl = macros.waterMl
    )

    public fun MealItemEntity.toDomain(): MealItem = MealItem(
        id = id,
        name = name,
        emoji = emoji,
        portionDescription = portionDescription,
        grams = grams,
        macros = MacroNutrients(
            calories = calories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            waterMl = waterMl
        )
    )

    public fun Meal.toEntity(localRevision: Long = 1L): MealEntity = MealEntity(
        clientId = clientId,
        serverId = serverId,
        timestampEpochMillis = timestampEpochMillis,
        rawInput = rawInput,
        openingText = openingText,
        items = items.map { it.toEntity() },
        totalCalories = totals.calories,
        totalProteinGrams = totals.proteinGrams,
        totalCarbsGrams = totals.carbsGrams,
        totalFatGrams = totals.fatGrams,
        totalWaterMl = totals.waterMl,
        coachTip = coachTip,
        note = note,
        source = source.name,
        syncStatus = syncStatus.name,
        localRevision = localRevision,
        chatInteractions = chatInteractions.map { it.toEntity() }
    )

    public fun MealEntity.toDomain(): Meal = Meal(
        clientId = clientId,
        serverId = serverId,
        timestampEpochMillis = timestampEpochMillis,
        rawInput = rawInput,
        openingText = openingText,
        items = items.map { it.toDomain() },
        totals = MacroNutrients(
            calories = totalCalories,
            proteinGrams = totalProteinGrams,
            carbsGrams = totalCarbsGrams,
            fatGrams = totalFatGrams,
            waterMl = totalWaterMl
        ),
        coachTip = coachTip,
        note = note,
        source = parseMealSource(source),
        syncStatus = parseSyncStatus(syncStatus),
        chatInteractions = chatInteractions.map { it.toDomain() }.ifEmpty {
            listOf(
                MealChatInteraction(
                    id = "chat_$clientId",
                    rawInput = rawInput,
                    openingText = openingText,
                    timestampEpochMillis = timestampEpochMillis
                )
            )
        }
    )

    private fun parseMealSource(raw: String): MealSource =
        MealSource.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MealSource.AI

    private fun parseSyncStatus(raw: String): SyncStatus =
        SyncStatus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SyncStatus.PENDING
}

