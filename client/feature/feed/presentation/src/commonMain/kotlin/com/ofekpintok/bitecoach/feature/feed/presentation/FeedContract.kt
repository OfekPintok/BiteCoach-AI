package com.ofekpintok.bitecoach.feature.feed.presentation

import com.ofekpintok.bitecoach.core.model.MacroCalorieRatio
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.domain.AddMealNoteUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.NutritionHudSnapshot
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import kotlinx.datetime.LocalDate
import kotlin.math.floor

public sealed interface FeedMode {
    public val date: LocalDate
    public val isReadOnly: Boolean

    public data class Live(override val date: LocalDate) : FeedMode {
        override val isReadOnly: Boolean = false
    }

    public data class ReadOnly(override val date: LocalDate) : FeedMode {
        override val isReadOnly: Boolean = true
    }
}

public data class MetricProgressUi(
    val consumed: Double,
    val goal: Double,
    val progressFraction: Float,
    val isOverGoal: Boolean
)

public data class HydrationHudUi(
    val consumedMl: Int,
    val goalMl: Int,
    val glassesConsumed: Double,
    val glassGoal: Int,
    val filledSegments: Int,
    val progressFraction: Float,
    val isOverGoal: Boolean
)

public data class NutritionHudUi(
    val date: LocalDate,
    val caloriesConsumed: Int,
    val calorieGoal: Int,
    val caloriesRemaining: Int,
    val calorieProgressFraction: Float,
    val isCaloriesOverGoal: Boolean,
    val protein: MetricProgressUi,
    val carbs: MetricProgressUi,
    val fat: MetricProgressUi,
    val hydration: HydrationHudUi
) {
    public companion object {
        public fun empty(date: LocalDate): NutritionHudUi = NutritionHudUi(
            date = date,
            caloriesConsumed = 0,
            calorieGoal = 0,
            caloriesRemaining = 0,
            calorieProgressFraction = 0f,
            isCaloriesOverGoal = false,
            protein = MetricProgressUi(0.0, 0.0, 0f, false),
            carbs = MetricProgressUi(0.0, 0.0, 0f, false),
            fat = MetricProgressUi(0.0, 0.0, 0f, false),
            hydration = HydrationHudUi(
                consumedMl = 0,
                goalMl = 0,
                glassesConsumed = 0.0,
                glassGoal = 8,
                filledSegments = 0,
                progressFraction = 0f,
                isOverGoal = false
            )
        )

        public fun fromDomain(snapshot: NutritionHudSnapshot?, date: LocalDate): NutritionHudUi {
            if (snapshot == null) return empty(date)
            val calProgress = if (snapshot.calorieGoal > 0) {
                (snapshot.caloriesConsumed.toFloat() / snapshot.calorieGoal.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            fun mapMetric(m: com.ofekpintok.bitecoach.feature.feed.domain.MetricProgress): MetricProgressUi {
                val frac = if (m.goal > 0.0) {
                    (m.consumed / m.goal).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                return MetricProgressUi(
                    consumed = m.consumed,
                    goal = m.goal,
                    progressFraction = frac,
                    isOverGoal = m.isOverGoal
                )
            }
            val hyd = snapshot.hydration
            val hydFrac = if (hyd.goalMl > 0) {
                (hyd.consumedMl.toFloat() / hyd.goalMl.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val filledSegments = floor(hyd.glassesConsumed).toInt().coerceIn(0, hyd.glassGoal)
            return NutritionHudUi(
                date = snapshot.date,
                caloriesConsumed = snapshot.caloriesConsumed,
                calorieGoal = snapshot.calorieGoal,
                caloriesRemaining = snapshot.caloriesRemaining,
                calorieProgressFraction = calProgress,
                isCaloriesOverGoal = snapshot.isCaloriesOverGoal,
                protein = mapMetric(snapshot.protein),
                carbs = mapMetric(snapshot.carbs),
                fat = mapMetric(snapshot.fat),
                hydration = HydrationHudUi(
                    consumedMl = hyd.consumedMl,
                    goalMl = hyd.goalMl,
                    glassesConsumed = hyd.glassesConsumed,
                    glassGoal = hyd.glassGoal,
                    filledSegments = filledSegments,
                    progressFraction = hydFrac,
                    isOverGoal = hyd.isOverGoal
                )
            )
        }
    }
}

public sealed interface FeedItemUi {
    public val key: String
    public val contentType: String

    public data class SlotHeader(
        override val key: String,
        val slot: MealSlot,
        val isToday: Boolean
    ) : FeedItemUi {
        override val contentType: String get() = "slot_header"
    }

    public data class UserMessage(
        override val key: String,
        val mealClientId: String,
        val text: String,
        val timeFormatted: String
    ) : FeedItemUi {
        override val contentType: String get() = "user_message"
    }

    public data class AiOpening(
        override val key: String,
        val mealClientId: String,
        val text: String
    ) : FeedItemUi {
        override val contentType: String get() = "ai_opening"
    }

    public data class FoodItem(
        override val key: String,
        val mealClientId: String,
        val item: MealItem
    ) : FeedItemUi {
        override val contentType: String get() = "food_item"
    }

    public data class WaterItem(
        override val key: String,
        val mealClientId: String,
        val item: MealItem,
        val volumeMl: Int,
        val glassesAdded: Double,
        val totalDayGlassesConsumed: Double,
        val glassGoal: Int
    ) : FeedItemUi {
        override val contentType: String get() = "water_item"
    }

    public data class UnifiedMealCard(
        override val key: String,
        val mealClientId: String,
        val slot: MealSlot,
        val items: List<MealItem>,
        val totals: MacroNutrients,
        val macroRatio: MacroCalorieRatio,
        val remainingDailyCalories: Int,
        val note: String?,
        val syncStatus: SyncStatus,
        val isEditable: Boolean
    ) : FeedItemUi {
        override val contentType: String get() = "unified_meal_card"
    }

    public data class MealSummary(
        override val key: String,
        val mealClientId: String,
        val slot: MealSlot,
        val totals: MacroNutrients,
        val macroRatio: MacroCalorieRatio,
        val remainingDailyCalories: Int,
        val note: String?,
        val isEditable: Boolean
    ) : FeedItemUi {
        override val contentType: String get() = "meal_summary"
    }

    public data class CoachTip(
        override val key: String,
        val mealClientId: String,
        val tip: String
    ) : FeedItemUi {
        override val contentType: String get() = "coach_tip"
    }

    public data class LoggedRow(
        override val key: String,
        val mealClientId: String,
        val slot: MealSlot,
        val calories: Int,
        val syncStatus: SyncStatus
    ) : FeedItemUi {
        override val contentType: String get() = "logged_row"
    }

    public data class Parsing(
        override val key: String = "in_flight_parsing",
        val rawInput: String,
        val statusMessage: String
    ) : FeedItemUi {
        override val contentType: String get() = "parsing"
    }

    public data class ParseError(
        override val key: String = "in_flight_parse_error",
        val rawInput: String,
        val errorMessage: String
    ) : FeedItemUi {
        override val contentType: String get() = "parse_error"
    }
}

public data class EditPortionItemUi(
    val id: String,
    val name: String,
    val emoji: String,
    val grams: Int,
    val gramsInput: String,
    val previewMacros: MacroNutrients
)

public data class EditPortionsSheetUiState(
    val mealClientId: String,
    val items: List<EditPortionItemUi>,
    val previewTotals: MacroNutrients,
    val isValid: Boolean,
    val isSaving: Boolean = false
)

public data class AddNoteSheetUiState(
    val mealClientId: String,
    val noteText: String,
    val maxLength: Int = AddMealNoteUseCase.MAX_NOTE_LENGTH,
    val errorMessage: String? = null,
    val isSaving: Boolean = false
)

public data class FeedUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val mode: FeedMode,
    val hud: NutritionHudUi,
    val timeline: List<FeedItemUi> = emptyList(),
    val showEmptyState: Boolean = false,
    val inputText: String = "",
    val isSending: Boolean = false,
    val canSend: Boolean = false,
    val editSheet: EditPortionsSheetUiState? = null,
    val noteSheet: AddNoteSheetUiState? = null
) {
    public companion object {
        public fun initial(mode: FeedMode): FeedUiState = FeedUiState(
            isLoading = true,
            mode = mode,
            hud = NutritionHudUi.empty(mode.date)
        )
    }
}

public sealed interface FeedAction {
    public data class InputChanged(val text: String) : FeedAction
    public data object SendMessage : FeedAction
    public data class RetryParse(val rawInput: String) : FeedAction
    public data object DismissParseError : FeedAction
    public data object AddWaterGlass : FeedAction
    public data object Refresh : FeedAction
    public data class RetrySync(val mealClientId: String) : FeedAction
    public data class OpenEditPortions(val mealClientId: String) : FeedAction
    public data class UpdatePortionGrams(val itemId: String, val gramsText: String) : FeedAction
    public data class StepPortionGrams(val itemId: String, val deltaGrams: Int) : FeedAction
    public data class DeletePortionItem(val itemId: String) : FeedAction
    public data object SaveEditedPortions : FeedAction
    public data object DismissEditPortions : FeedAction
    public data class OpenAddNote(val mealClientId: String) : FeedAction
    public data class NoteTextChanged(val text: String) : FeedAction
    public data object SaveMealNote : FeedAction
    public data object DismissAddNote : FeedAction
}

public sealed interface FeedEffect {
    public data class ShowSnackbar(val message: String) : FeedEffect
    public data object ScrollToBottom : FeedEffect
}

