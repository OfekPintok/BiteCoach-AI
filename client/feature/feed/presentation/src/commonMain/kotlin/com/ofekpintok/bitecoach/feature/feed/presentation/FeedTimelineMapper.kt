package com.ofekpintok.bitecoach.feature.feed.presentation

import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.feature.feed.domain.MealChatInteraction
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.SlottedMeals
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import com.ofekpintok.bitecoach.feature.feed.domain.isWaterItem
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

public sealed interface InFlightParseState {
    public data object Idle : InFlightParseState
    public data class Parsing(val rawInput: String, val statusMessage: String) : InFlightParseState
    public data class Error(val rawInput: String, val errorMessage: String) : InFlightParseState
}

@OptIn(ExperimentalTime::class)
public object FeedTimelineMapper {

    public fun map(
        slottedMeals: List<SlottedMeals>,
        calorieGoal: Int,
        totalDailyCalories: Int,
        isToday: Boolean,
        isReadOnly: Boolean,
        timeZone: TimeZone,
        totalDayWaterMl: Int = 0,
        waterGoalMl: Int = 0,
        inFlightParse: InFlightParseState = InFlightParseState.Idle,
        activeSlot: com.ofekpintok.bitecoach.core.model.MealSlot? = null
    ): List<FeedItemUi> {
        val timeline = mutableListOf<FeedItemUi>()
        val remainingDailyCalories = (calorieGoal - totalDailyCalories)
        val targetSlot = activeSlot ?: (if (isToday) slottedMeals.lastOrNull()?.slot else null)
        var inFlightRendered = false

        for (slotted in slottedMeals) {
            val slot = slotted.slot
            val mealsInSlot = slotted.meals
            if (mealsInSlot.isEmpty()) continue

            timeline += FeedItemUi.SlotHeader(
                key = "slot_${slot.name}",
                slot = slot,
                isToday = isToday
            )

            // 1. Emit conversational messages chronologically for all interactions in this slot
            val allInteractions = slotted.uniqueChatInteractions

            for (interaction in allInteractions) {
                timeline += FeedItemUi.UserMessage(
                    key = "user_${interaction.id}",
                    mealClientId = mealsInSlot.last().clientId,
                    text = interaction.rawInput,
                    timeFormatted = formatLocalTime(interaction.timestampEpochMillis, timeZone)
                )

                if (interaction.openingText.isNotBlank()) {
                    timeline += FeedItemUi.AiOpening(
                        key = "opening_${interaction.id}",
                        mealClientId = mealsInSlot.last().clientId,
                        text = interaction.openingText
                    )
                }
            }

            val isTargetSlotParsing = (slot == targetSlot && inFlightParse is InFlightParseState.Parsing)

            // If this slot is actively parsing a newly submitted item, immediately hide the previous unified card
            // and attach the in-flight shimmer directly below the current slot messages.
            if (isTargetSlotParsing) {
                timeline += FeedItemUi.UserMessage(
                    key = "user_in_flight",
                    mealClientId = mealsInSlot.last().clientId,
                    text = inFlightParse.rawInput,
                    timeFormatted = formatLocalTime(mealsInSlot.last().timestampEpochMillis, timeZone)
                )
                timeline += FeedItemUi.Parsing(
                    rawInput = inFlightParse.rawInput,
                    statusMessage = inFlightParse.statusMessage
                )
                inFlightRendered = true
            } else {
                val slotTotals = mealsInSlot.fold(MacroNutrients.ZERO) { acc, meal -> acc + meal.totals }
                val slotMacroRatio = slotTotals.calorieRatio()
                val latestMeal = mealsInSlot.last()
                val combinedItems = mealsInSlot.flatMap { it.items }
                val combinedNotes = mealsInSlot.mapNotNull { it.note?.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("\n")
                    .ifBlank { null }
                val latestTip = mealsInSlot.map { it.coachTip.trim() }
                    .lastOrNull { it.isNotEmpty() } ?: ""
                val overallSyncStatus = when {
                    mealsInSlot.any { it.syncStatus == SyncStatus.FAILED } -> SyncStatus.FAILED
                    mealsInSlot.any { it.syncStatus == SyncStatus.PENDING } -> SyncStatus.PENDING
                    else -> SyncStatus.SYNCED
                }

                timeline += FeedItemUi.UnifiedMealCard(
                    key = "unified_${slot.name}",
                    mealClientId = latestMeal.clientId,
                    slot = slot,
                    items = combinedItems,
                    totals = slotTotals,
                    macroRatio = slotMacroRatio,
                    remainingDailyCalories = remainingDailyCalories,
                    note = combinedNotes,
                    syncStatus = overallSyncStatus,
                    isEditable = !isReadOnly
                )

                if (latestTip.isNotBlank()) {
                    timeline += FeedItemUi.CoachTip(
                        key = "tip_${slot.name}",
                        mealClientId = latestMeal.clientId,
                        tip = latestTip
                    )
                }

                if (slot == targetSlot && inFlightParse is InFlightParseState.Error) {
                    timeline += FeedItemUi.ParseError(
                        rawInput = inFlightParse.rawInput,
                        errorMessage = inFlightParse.errorMessage
                    )
                    inFlightRendered = true
                }
            }
        }

        if (!inFlightRendered) {
            when (inFlightParse) {
                InFlightParseState.Idle -> Unit
                is InFlightParseState.Parsing -> {
                    timeline += FeedItemUi.UserMessage(
                        key = "user_in_flight",
                        mealClientId = "",
                        text = inFlightParse.rawInput,
                        timeFormatted = ""
                    )
                    timeline += FeedItemUi.Parsing(
                        rawInput = inFlightParse.rawInput,
                        statusMessage = inFlightParse.statusMessage
                    )
                }
                is InFlightParseState.Error -> {
                    timeline += FeedItemUi.ParseError(
                        rawInput = inFlightParse.rawInput,
                        errorMessage = inFlightParse.errorMessage
                    )
                }
            }
        }

        return timeline
    }

    private fun isWaterItem(item: MealItem): Boolean = item.isWaterItem()

    public fun formatLocalTime(epochMillis: Long, timeZone: TimeZone): String {
        val ldt = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)
        val hour24 = ldt.hour
        val minute = ldt.minute
        val period = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val minuteStr = minute.toString().padStart(2, '0')
        return "$hour12:$minuteStr $period"
    }
}
