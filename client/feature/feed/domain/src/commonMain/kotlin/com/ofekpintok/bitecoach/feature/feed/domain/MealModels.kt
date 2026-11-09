package com.ofekpintok.bitecoach.feature.feed.domain

import com.ofekpintok.bitecoach.core.model.HydrationConstants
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

public fun MealItem.isWaterItem(): Boolean {
    return (macros.calories == 0 && macros.waterMl > 0) ||
        name.equals("water", ignoreCase = true) ||
        name.contains("water", ignoreCase = true) ||
        emoji == "💧"
}

public fun MealItem.isSameItem(other: MealItem): Boolean {
    val thisIsWater = isWaterItem()
    val otherIsWater = other.isWaterItem()

    if (thisIsWater && otherIsWater) {
        val thisIsBottle = name.contains("bottle", ignoreCase = true) || portionDescription.contains("bottle", ignoreCase = true)
        val otherIsBottle = other.name.contains("bottle", ignoreCase = true) || other.portionDescription.contains("bottle", ignoreCase = true)
        if (thisIsBottle != otherIsBottle) return false

        val norm1 = normalizeItemName(name)
        val norm2 = normalizeItemName(other.name)
        if (isStandardWater(norm1) && isStandardWater(norm2)) return true
        return norm1 == norm2
    }

    val norm1 = normalizeItemName(name)
    val norm2 = normalizeItemName(other.name)
    return norm1.isNotEmpty() && norm1 == norm2
}

private fun isStandardWater(normalizedName: String): Boolean {
    return normalizedName == "water" ||
        normalizedName == "glass of water" ||
        normalizedName == "water glass"
}

private fun normalizeItemName(rawName: String): String {
    return rawName.trim().lowercase()
        .removePrefix("1 glass of ")
        .removePrefix("1 cup of ")
        .removePrefix("a glass of ")
        .removePrefix("+1 glass of ")
        .removeSuffix(" glass")
        .removeSuffix(" glasses")
        .trim()
}

public fun MealItem.stackWith(other: MealItem): MealItem {
    val newGrams = grams + other.grams
    val newMacros = macros + other.macros

    val updatedPortion = if (isWaterItem() && other.isWaterItem() && !name.contains("bottle", ignoreCase = true)) {
        val totalWaterMl = newMacros.waterMl
        val glasses = HydrationConstants.glassesConsumed(totalWaterMl)
        val glassText = if (glasses % 1.0 == 0.0) "${glasses.toInt()}" else "$glasses"
        val glassSuffix = if (glasses == 1.0) "glass" else "glasses"
        "$glassText $glassSuffix ($totalWaterMl ml)"
    } else if (portionDescription.isNotBlank() && portionDescription == other.portionDescription && portionDescription.startsWith("1 ")) {
        portionDescription.replaceFirst("1 ", "2 ")
    } else {
        portionDescription.ifBlank { "${newGrams}g" }
    }

    return copy(
        grams = newGrams,
        macros = newMacros,
        portionDescription = updatedPortion
    )
}

public fun List<MealItem>.mergeOrStackItems(newItems: List<MealItem>): List<MealItem> {
    if (newItems.isEmpty()) return this
    val result = this.toMutableList()
    for (newItem in newItems) {
        val index = result.indexOfFirst { it.isSameItem(newItem) }
        if (index >= 0) {
            result[index] = result[index].stackWith(newItem)
        } else {
            result.add(newItem)
        }
    }
    return result
}

public data class MealChatInteraction(
    val id: String,
    val rawInput: String,
    val openingText: String,
    val timestampEpochMillis: Long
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
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val chatInteractions: List<MealChatInteraction> = emptyList()
) {
    public val uniqueChatInteractions: List<MealChatInteraction>
        get() = chatInteractions.distinctBy { it.id }
}

public data class DailyLog(
    val date: LocalDate,
    val meals: List<Meal>,
    val waterIntakeMl: Int = 0,
    val totals: MacroNutrients
)
