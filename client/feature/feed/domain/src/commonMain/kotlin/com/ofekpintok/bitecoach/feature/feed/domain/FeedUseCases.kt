package com.ofekpintok.bitecoach.feature.feed.domain

import com.ofekpintok.bitecoach.core.aiparser.MealParser
import com.ofekpintok.bitecoach.core.aiparser.ParseMealStreamEvent
import com.ofekpintok.bitecoach.core.aiparser.ParsedMeal
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.IdGenerator
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.api.MealLogger
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate

public class ObserveDailyLogUseCase(
    private val mealRepository: MealRepository
) {
    public operator fun invoke(date: LocalDate): Flow<DailyLog> =
        mealRepository.observeDailyLog(date)
}

public class RefreshDailyLogUseCase(
    private val mealRepository: MealRepository
) {
    public suspend operator fun invoke(date: LocalDate): Result<Unit> =
        mealRepository.refresh(date)
}

public class ObserveHudUseCase(
    private val mealRepository: MealRepository,
    private val dailyGoalsProvider: DailyGoalsProvider
) {
    public operator fun invoke(date: LocalDate): Flow<NutritionHudSnapshot?> =
        combine(
            mealRepository.observeDailyLog(date),
            dailyGoalsProvider.observeDailyGoals()
        ) { dailyLog, maybeGoals ->
            val goals = maybeGoals ?: return@combine null
            val totals = dailyLog.totals
            val caloriesOver = totals.calories > goals.calories

            val glassGoal = HydrationConstants.glassGoal(goals.waterMl)
            val glassesConsumed = HydrationConstants.glassesConsumed(totals.waterMl)

            NutritionHudSnapshot(
                date = date,
                caloriesConsumed = totals.calories,
                calorieGoal = goals.calories,
                caloriesRemaining = goals.calories - totals.calories,
                isCaloriesOverGoal = caloriesOver,
                protein = computeMetricProgress(totals.proteinGrams, goals.proteinGrams),
                carbs = computeMetricProgress(totals.carbsGrams, goals.carbsGrams),
                fat = computeMetricProgress(totals.fatGrams, goals.fatGrams),
                hydration = HydrationHudProgress(
                    consumedMl = totals.waterMl,
                    goalMl = goals.waterMl,
                    glassesConsumed = glassesConsumed,
                    glassGoal = glassGoal,
                    isOverGoal = totals.waterMl > goals.waterMl
                )
            )
        }

    private fun computeMetricProgress(consumed: Double, goal: Double): MetricProgress =
        MetricProgress(
            consumed = consumed,
            goal = goal,
            isOverGoal = consumed > goal
        )
}

public sealed interface ParseAndLogEvent {
    public data class Status(val message: String) : ParseAndLogEvent
    public data class Logged(val meal: Meal) : ParseAndLogEvent
    public data class Failed(val exception: AppException) : ParseAndLogEvent
}

public sealed interface ActiveParseSession {
    public data object Idle : ActiveParseSession
    public data class Parsing(val rawInput: String, val statusMessage: String) : ActiveParseSession
    public data class Error(val rawInput: String, val errorMessage: String) : ActiveParseSession
}

public class ParseAndLogMealUseCase(
    private val mealParser: MealParser,
    private val mealRepository: MealRepository,
    private val idGenerator: IdGenerator,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider = TimeZoneProvider { kotlinx.datetime.TimeZone.currentSystemDefault() }
) {
    private val parseMutex = Mutex()
    private val _activeParseSession = MutableStateFlow<ActiveParseSession>(ActiveParseSession.Idle)
    public val activeParseSession: StateFlow<ActiveParseSession> = _activeParseSession.asStateFlow()

    private val _loggedMeals = Channel<Meal>(Channel.BUFFERED)
    public val loggedMeals: Flow<Meal> = _loggedMeals.receiveAsFlow()

    public fun dismissError() {
        if (_activeParseSession.value is ActiveParseSession.Error) {
            _activeParseSession.value = ActiveParseSession.Idle
        }
    }

    public suspend operator fun invoke(
        rawText: String,
        isReadOnly: Boolean = false
    ): Result<Meal> {
        if (isReadOnly) {
            return Result.failure(
                AppException.ValidationException("Cannot log meals on a read-only date.")
            )
        }
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(
                AppException.ValidationException("Meal description cannot be empty.")
            )
        }

        var loggedMeal: Meal? = null
        var failure: AppException? = null
        stream(trimmed, isReadOnly = false).collect { event ->
            when (event) {
                is ParseAndLogEvent.Status -> Unit
                is ParseAndLogEvent.Logged -> loggedMeal = event.meal
                is ParseAndLogEvent.Failed -> failure = event.exception
            }
        }
        val finalMeal = loggedMeal
        val finalFailure = failure
        return when {
            finalMeal != null -> Result.success(finalMeal)
            finalFailure != null -> Result.failure(finalFailure)
            else -> Result.failure(AppException.UnknownException("Meal parse did not complete"))
        }
    }

    public fun stream(
        rawText: String,
        isReadOnly: Boolean = false
    ): Flow<ParseAndLogEvent> = flow {
        if (isReadOnly) {
            emit(
                ParseAndLogEvent.Failed(
                    AppException.ValidationException("Cannot log meals on a read-only date.")
                )
            )
            return@flow
        }
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            emit(
                ParseAndLogEvent.Failed(
                    AppException.ValidationException("Meal description cannot be empty.")
                )
            )
            return@flow
        }

        parseMutex.withLock {
            _activeParseSession.value = ActiveParseSession.Parsing(
                rawInput = trimmed,
                statusMessage = "Analyzing meal..."
            )

            mealParser.parseMealStream(trimmed).collect { event ->
                when (event) {
                    is ParseMealStreamEvent.Status -> {
                        _activeParseSession.value = ActiveParseSession.Parsing(
                            rawInput = trimmed,
                            statusMessage = event.message
                        )
                        emit(ParseAndLogEvent.Status(event.message))
                    }
                    is ParseMealStreamEvent.Failed -> {
                        _activeParseSession.value = ActiveParseSession.Error(
                            rawInput = trimmed,
                            errorMessage = event.exception.message ?: "Unable to analyze meal."
                        )
                        emit(ParseAndLogEvent.Failed(event.exception))
                    }
                    is ParseMealStreamEvent.Completed -> {
                        val now = clockProvider.nowEpochMillis()
                        val tz = timeZoneProvider.currentTimeZone()
                        val today = LocalDateUtils.epochMillisToLocalDate(now, tz)
                        val currentHour = LocalDateUtils.epochMillisToLocalHour(now, tz)
                        val currentSlot = MealSlot.fromLocalTime(currentHour)

                        val activeMeal = mealRepository.getActiveMealForSlot(today, currentSlot)
                        val interaction = MealChatInteraction(
                            id = idGenerator.newId(),
                            rawInput = trimmed,
                            openingText = event.meal.openingText,
                            timestampEpochMillis = now
                        )
                        val newItems = event.meal.items.map { parsedItem ->
                            val safeGrams = parsedItem.grams.coerceAtLeast(1)
                            MealItem(
                                id = idGenerator.newId(),
                                name = parsedItem.name,
                                emoji = parsedItem.emoji,
                                portionDescription = parsedItem.portionDescription,
                                grams = safeGrams,
                                macros = parsedItem.macros
                            )
                        }

                        val saveResult = if (activeMeal != null) {
                            mealRepository.appendMealItems(
                                clientId = activeMeal.clientId,
                                newItems = newItems,
                                newTotals = event.meal.totals,
                                interaction = interaction,
                                latestCoachTip = event.meal.coachTip
                            )
                        } else {
                            val newMeal = Meal(
                                clientId = idGenerator.newId(),
                                serverId = null,
                                timestampEpochMillis = now,
                                rawInput = trimmed,
                                openingText = event.meal.openingText,
                                items = newItems,
                                totals = event.meal.totals,
                                coachTip = event.meal.coachTip,
                                note = null,
                                source = MealSource.AI,
                                syncStatus = SyncStatus.PENDING,
                                chatInteractions = listOf(interaction)
                            )
                            mealRepository.saveOptimisticMeal(newMeal)
                        }

                        saveResult.fold(
                            onSuccess = { saved ->
                                _activeParseSession.value = ActiveParseSession.Idle
                                _loggedMeals.trySend(saved)
                                emit(ParseAndLogEvent.Logged(saved))
                            },
                            onFailure = { err ->
                                val appEx = err as? AppException
                                    ?: AppException.UnknownException(err.message ?: "Failed to save meal", err)
                                _activeParseSession.value = ActiveParseSession.Error(
                                    rawInput = trimmed,
                                    errorMessage = appEx.message ?: "Failed to save meal"
                                )
                                emit(ParseAndLogEvent.Failed(appEx))
                            }
                        )
                    }
                }
            }
        }
    }

    private fun buildOptimisticMeal(
        rawInput: String,
        parsedMeal: ParsedMeal
    ): Meal {
        val clientId = idGenerator.newId()
        val items = parsedMeal.items.map { parsedItem ->
            val safeGrams = parsedItem.grams.coerceAtLeast(1)
            MealItem(
                id = idGenerator.newId(),
                name = parsedItem.name,
                emoji = parsedItem.emoji,
                portionDescription = parsedItem.portionDescription,
                grams = safeGrams,
                macros = parsedItem.macros
            )
        }
        return Meal(
            clientId = clientId,
            serverId = null,
            timestampEpochMillis = clockProvider.nowEpochMillis(),
            rawInput = rawInput,
            openingText = parsedMeal.openingText,
            items = items,
            totals = parsedMeal.totals,
            coachTip = parsedMeal.coachTip,
            note = null,
            source = MealSource.AI,
            syncStatus = SyncStatus.PENDING
        )
    }
}

public class RescaleMealItemUseCase {
    public operator fun invoke(
        item: MealItem,
        newGrams: Int,
        baselineGrams: Int = item.grams,
        baselineMacros: MacroNutrients = item.macros
    ): Result<MealItem> {
        if (newGrams <= 0) {
            return Result.failure(
                AppException.ValidationException("Portion grams must be greater than 0.")
            )
        }
        val safeBaseGrams = baselineGrams.coerceAtLeast(1)
        val factor = newGrams.toDouble() / safeBaseGrams.toDouble()
        val scaledMacros = baselineMacros.scale(factor)
        return Result.success(
            item.copy(
                grams = newGrams,
                macros = scaledMacros
            )
        )
    }
}

public class UpdateMealPortionsUseCase(
    private val mealRepository: MealRepository,
    private val rescaleMealItemUseCase: RescaleMealItemUseCase = RescaleMealItemUseCase()
) {
    public suspend operator fun invoke(
        clientId: String,
        gramsByItemId: Map<String, Int>,
        baselineItemsById: Map<String, MealItem> = emptyMap(),
        deletedItemIds: Set<String> = emptySet(),
        isReadOnly: Boolean = false
    ): Result<Meal> {
        if (isReadOnly) {
            return Result.failure(
                AppException.ValidationException("Cannot edit meal portions on a read-only date.")
            )
        }
        val existing = mealRepository.getMealByClientId(clientId)
            ?: return Result.failure(
                AppException.ValidationException("Meal not found: $clientId")
            )

        val remainingItems = existing.items.filter { it.id !in deletedItemIds }
        if (remainingItems.isEmpty()) {
            return mealRepository.deleteMeal(clientId).map {
                existing.copy(items = emptyList(), totals = MacroNutrients.ZERO)
            }
        }

        val updatedItems = mutableListOf<MealItem>()
        for (item in remainingItems) {
            val targetGrams = gramsByItemId[item.id] ?: item.grams
            val baseline = baselineItemsById[item.id] ?: item
            val rescaled = rescaleMealItemUseCase(
                item = item,
                newGrams = targetGrams,
                baselineGrams = baseline.grams,
                baselineMacros = baseline.macros
            ).getOrElse { err ->
                return Result.failure(err)
            }
            updatedItems += rescaled
        }

        val itemsWaterSum = updatedItems.sumOf { it.macros.waterMl }
        val nonItemWater = (existing.totals.waterMl - existing.items.sumOf { it.macros.waterMl }).coerceAtLeast(0)
        val aggregated = updatedItems.fold(MacroNutrients.ZERO) { acc, item -> acc + item.macros }
            .let { totals ->
                totals.copy(waterMl = itemsWaterSum + nonItemWater)
            }

        return mealRepository.updateMealPortions(
            clientId = clientId,
            updatedItems = updatedItems,
            updatedTotals = aggregated
        )
    }
}

public class DeleteMealUseCase(
    private val mealRepository: MealRepository
) {
    public suspend operator fun invoke(
        clientId: String,
        isReadOnly: Boolean = false
    ): Result<Unit> {
        if (isReadOnly) {
            return Result.failure(
                AppException.ValidationException("Cannot delete meals on a read-only date.")
            )
        }
        return mealRepository.deleteMeal(clientId)
    }
}

public class AddMealNoteUseCase(
    private val mealRepository: MealRepository
) {
    public suspend operator fun invoke(
        clientId: String,
        note: String?,
        isReadOnly: Boolean = false
    ): Result<Meal> {
        if (isReadOnly) {
            return Result.failure(
                AppException.ValidationException("Cannot edit meal notes on a read-only date.")
            )
        }
        val trimmed = note?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmed != null && trimmed.length > MAX_NOTE_LENGTH) {
            return Result.failure(
                AppException.ValidationException("Note cannot exceed $MAX_NOTE_LENGTH characters.")
            )
        }
        return mealRepository.updateMealNote(clientId = clientId, note = trimmed)
    }

    public companion object {
        public const val MAX_NOTE_LENGTH: Int = 280
    }
}

public class AddWaterGlassUseCase(
    private val mealRepository: MealRepository,
    private val idGenerator: IdGenerator,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider = TimeZoneProvider { kotlinx.datetime.TimeZone.currentSystemDefault() }
) {
    private val _loggedWater = Channel<Meal>(Channel.BUFFERED)
    public val loggedWater: Flow<Meal> = _loggedWater.receiveAsFlow()

    public suspend operator fun invoke(
        date: LocalDate? = null,
        isReadOnly: Boolean = false
    ): Result<Meal> {
        if (isReadOnly) {
            return Result.failure(
                AppException.ValidationException("Cannot log water on a read-only date.")
            )
        }
        val now = clockProvider.nowEpochMillis()
        val tz = timeZoneProvider.currentTimeZone()
        val targetDate = date ?: LocalDateUtils.epochMillisToLocalDate(now, tz)
        val currentHour = LocalDateUtils.epochMillisToLocalHour(now, tz)
        val currentSlot = MealSlot.fromLocalTime(currentHour)

        val activeMeal = mealRepository.getActiveMealForSlot(targetDate, currentSlot)
        val interaction = MealChatInteraction(
            id = idGenerator.newId(),
            rawInput = "+1 glass of water",
            openingText = "Logged 1 glass of water. Stay hydrated! 💧",
            timestampEpochMillis = now
        )

        val result = if (activeMeal != null) {
            mealRepository.appendMealWater(
                clientId = activeMeal.clientId,
                deltaWaterMl = HydrationConstants.WATER_GLASS_ML,
                interaction = interaction
            )
        } else {
            val waterItem = MealItem(
                id = interaction.id,
                name = "Water",
                emoji = "💧",
                portionDescription = "1 glass (${HydrationConstants.WATER_GLASS_ML} ml)",
                grams = HydrationConstants.WATER_GLASS_ML,
                macros = MacroNutrients(
                    calories = 0,
                    proteinGrams = 0.0,
                    carbsGrams = 0.0,
                    fatGrams = 0.0,
                    waterMl = HydrationConstants.WATER_GLASS_ML
                )
            )
            val waterMeal = Meal(
                clientId = idGenerator.newId(),
                serverId = null,
                timestampEpochMillis = now,
                rawInput = "+1 glass of water",
                openingText = "Logged 1 glass of water. Stay hydrated! 💧",
                items = listOf(waterItem),
                totals = MacroNutrients(
                    calories = 0,
                    proteinGrams = 0.0,
                    carbsGrams = 0.0,
                    fatGrams = 0.0,
                    waterMl = HydrationConstants.WATER_GLASS_ML
                ),
                coachTip = "Staying hydrated supports energy levels and digestion.",
                note = null,
                source = MealSource.MANUAL,
                syncStatus = SyncStatus.PENDING,
                chatInteractions = listOf(interaction)
            )
            mealRepository.saveOptimisticMeal(waterMeal)
        }
        result.onSuccess { saved ->
            _loggedWater.trySend(saved)
        }
        return result
    }
}

public class RetrySyncUseCase(
    private val mealRepository: MealRepository
) {
    public suspend operator fun invoke(clientId: String): Result<Meal> =
        mealRepository.syncPendingMeal(clientId)
}

public class GroupMealsBySlotUseCase(
    private val timeZoneProvider: TimeZoneProvider
) {
    public operator fun invoke(meals: List<Meal>): List<SlottedMeals> {
        if (meals.isEmpty()) return emptyList()
        val timeZone = timeZoneProvider.currentTimeZone()
        val sortedMeals = meals.sortedBy { it.timestampEpochMillis }
        val grouped = linkedMapOf<MealSlot, MutableList<Meal>>()

        for (meal in sortedMeals) {
            val localHour = LocalDateUtils.epochMillisToLocalHour(meal.timestampEpochMillis, timeZone)
            val slot = MealSlot.fromLocalTime(localHour)
            grouped.getOrPut(slot) { mutableListOf() }.add(meal)
        }

        return grouped.entries.map { (slot, slotMeals) ->
            SlottedMeals(slot = slot, meals = slotMeals)
        }
    }
}

public class MealLoggerImpl(
    private val parseAndLogMealUseCase: ParseAndLogMealUseCase,
    private val addWaterGlassUseCase: AddWaterGlassUseCase,
    private val timeZoneProvider: TimeZoneProvider = TimeZoneProvider { kotlinx.datetime.TimeZone.currentSystemDefault() }
) : MealLogger {
    override val loggedMealDates: Flow<LocalDate> = merge(
        parseAndLogMealUseCase.loggedMeals.map {
            LocalDateUtils.epochMillisToLocalDate(it.timestampEpochMillis, timeZoneProvider.currentTimeZone())
        },
        addWaterGlassUseCase.loggedWater.map {
            LocalDateUtils.epochMillisToLocalDate(it.timestampEpochMillis, timeZoneProvider.currentTimeZone())
        }
    )

    override val isParsing: Flow<Boolean> =
        parseAndLogMealUseCase.activeParseSession
            .map { it is ActiveParseSession.Parsing }
            .distinctUntilChanged()

    override suspend fun logFromText(rawText: String): Result<Unit> =
        parseAndLogMealUseCase(rawText, isReadOnly = false).map { }

    override suspend fun addWaterGlass(): Result<Unit> =
        addWaterGlassUseCase(isReadOnly = false).map { }
}
