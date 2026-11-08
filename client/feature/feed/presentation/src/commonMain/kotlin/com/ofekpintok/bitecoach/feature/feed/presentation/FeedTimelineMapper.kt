package com.ofekpintok.bitecoach.feature.feed.presentation

import com.ofekpintok.bitecoach.feature.feed.domain.SlottedMeals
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
        inFlightParse: InFlightParseState = InFlightParseState.Idle
    ): List<FeedItemUi> {
        val timeline = mutableListOf<FeedItemUi>()
        val remainingDailyCalories = (calorieGoal - totalDailyCalories)

        for (slotted in slottedMeals) {
            val slot = slotted.slot
            timeline += FeedItemUi.SlotHeader(
                key = "slot_${slot.name}",
                slot = slot,
                isToday = isToday
            )

            for (meal in slotted.meals) {
                val cid = meal.clientId
                timeline += FeedItemUi.UserMessage(
                    key = "user_$cid",
                    mealClientId = cid,
                    text = meal.rawInput,
                    timeFormatted = formatLocalTime(meal.timestampEpochMillis, timeZone)
                )

                if (meal.openingText.isNotBlank()) {
                    timeline += FeedItemUi.AiOpening(
                        key = "opening_$cid",
                        mealClientId = cid,
                        text = meal.openingText
                    )
                }

                for (item in meal.items) {
                    timeline += FeedItemUi.FoodItem(
                        key = "item_${cid}_${item.id}",
                        mealClientId = cid,
                        item = item
                    )
                }

                timeline += FeedItemUi.MealSummary(
                    key = "summary_$cid",
                    mealClientId = cid,
                    slot = slot,
                    totals = meal.totals,
                    macroRatio = meal.totals.calorieRatio(),
                    remainingDailyCalories = remainingDailyCalories,
                    note = meal.note,
                    isEditable = !isReadOnly
                )

                if (meal.coachTip.isNotBlank()) {
                    timeline += FeedItemUi.CoachTip(
                        key = "tip_$cid",
                        mealClientId = cid,
                        tip = meal.coachTip
                    )
                }

                timeline += FeedItemUi.LoggedRow(
                    key = "logged_$cid",
                    mealClientId = cid,
                    slot = slot,
                    calories = meal.totals.calories,
                    syncStatus = meal.syncStatus
                )
            }
        }

        when (inFlightParse) {
            InFlightParseState.Idle -> Unit
            is InFlightParseState.Parsing -> {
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

        return timeline
    }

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
