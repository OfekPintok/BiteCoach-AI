package com.ofekpintok.bitecoach.feature.suggestions.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import com.ofekpintok.bitecoach.feature.feed.api.MealLogger
import com.ofekpintok.bitecoach.feature.suggestions.domain.DailyRemainingSummary
import com.ofekpintok.bitecoach.feature.suggestions.domain.GetDailyRemainingSummaryUseCase
import com.ofekpintok.bitecoach.feature.suggestions.domain.ObserveQuickSuggestionsUseCase
import com.ofekpintok.bitecoach.feature.suggestions.domain.QuickSuggestion
import com.ofekpintok.bitecoach.feature.suggestions.domain.SuggestionActionType
import com.ofekpintok.bitecoach.feature.suggestions.domain.SuggestionsRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

private class RecordingMealLogger : MealLogger {
    override val loggedMealDates: Flow<LocalDate> = emptyFlow()
    val loggedTexts = mutableListOf<String>()
    var addWaterGlassCount = 0
    var logGate: CompletableDeferred<Result<Unit>>? = null

    override suspend fun logFromText(rawText: String): Result<Unit> {
        loggedTexts += rawText
        val gate = logGate
        return if (gate != null) gate.await() else Result.success(Unit)
    }

    override suspend fun addWaterGlass(): Result<Unit> {
        addWaterGlassCount++
        return Result.success(Unit)
    }
}

private class FakePresSuggestionsRepository : SuggestionsRepository {
    val mealsFlow = MutableStateFlow(
        listOf(
            MealHistoryEntry(
                clientId = "m1",
                timestampEpochMillis = LocalDateTime(2026, 5, 14, 13, 0).toInstant(TimeZone.UTC).toEpochMilliseconds(),
                date = LocalDate(2026, 5, 14),
                localTime = LocalTime(13, 0),
                rawInput = "Protein shake (25g)",
                totals = MacroNutrients(160, 25.0, 8.0, 3.0, 250)
            )
        )
    )
    val waterFlow = MutableStateFlow(500)
    val goalsFlow = MutableStateFlow<DailyGoals?>(
        DailyGoals(calories = 2000, proteinGrams = 150.0, carbsGrams = 200.0, fatGrams = 65.0, waterMl = 2500)
    )

    override fun observeRecentMeals(days: Int): Flow<List<MealHistoryEntry>> = mealsFlow
    override fun observeTodayWaterIntakeMl(): Flow<Int> = waterFlow
    override fun observeDailyGoals(): Flow<DailyGoals?> = goalsFlow

    override fun getDefaultSuggestionsForSlot(slot: MealSlot): List<QuickSuggestion> = listOf(
        QuickSuggestion("def_1", "Chicken & rice", "Grilled chicken with rice", SuggestionActionType.LOG_TEXT),
        QuickSuggestion("def_2", "Greek yogurt", "Greek yogurt with honey", SuggestionActionType.LOG_TEXT)
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class QuickSuggestionsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val utc = TimeZone.UTC
    private val clock = ClockProvider {
        LocalDateTime(2026, 5, 15, 13, 10).toInstant(utc).toEpochMilliseconds()
    }
    private val tzProvider = TimeZoneProvider { utc }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        repo: FakePresSuggestionsRepository = FakePresSuggestionsRepository(),
        logger: RecordingMealLogger = RecordingMealLogger()
    ): Triple<QuickSuggestionsViewModel, FakePresSuggestionsRepository, RecordingMealLogger> {
        val vm = QuickSuggestionsViewModel(
            observeQuickSuggestionsUseCase = ObserveQuickSuggestionsUseCase(repo, clock, tzProvider),
            getDailyRemainingSummaryUseCase = GetDailyRemainingSummaryUseCase(repo, clock, tzProvider),
            mealLogger = logger
        )
        return Triple(vm, repo, logger)
    }

    @Test
    fun `tapping food chip calls MealLogger logFromText once and ignores duplicate taps while logging`() = runTest(testDispatcher) {
        val (vm, _, logger) = createViewModel()
        val gate = CompletableDeferred<Result<Unit>>()
        logger.logGate = gate

        vm.uiState.test {
            advanceUntilIdle()
            val ready = expectMostRecentItem()
            assertEquals(ready.inputChips, ready.emptyStateChips)
            val foodChip = ready.inputChips.first { it.actionType == SuggestionActionType.LOG_TEXT }

            vm.onAction(QuickSuggestionsAction.ChipTapped(foodChip))
            // Second tap while first is in-flight must be ignored
            vm.onAction(QuickSuggestionsAction.ChipTapped(foodChip))
            advanceUntilIdle()

            assertTrue(expectMostRecentItem().isLogging)
            assertEquals(1, logger.loggedTexts.size)
            assertEquals(foodChip.rawQuery, logger.loggedTexts.first())

            gate.complete(Result.success(Unit))
            advanceUntilIdle()
            assertFalse(expectMostRecentItem().isLogging)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `tapping water chip calls MealLogger addWaterGlass without invoking LLM logFromText`() = runTest(testDispatcher) {
        val (vm, _, logger) = createViewModel()

        vm.uiState.test {
            advanceUntilIdle()
            val ready = expectMostRecentItem()
            val waterChip = ready.inputChips.first { it.actionType == SuggestionActionType.ADD_WATER_GLASS }

            vm.onAction(QuickSuggestionsAction.ChipTapped(waterChip))
            advanceUntilIdle()

            assertEquals(1, logger.addWaterGlassCount)
            assertTrue(logger.loggedTexts.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `tapping DailyRemainingTapped emits ShowDailyRemaining effect with typed DailyRemainingSummary`() = runTest(testDispatcher) {
        val (vm, _, logger) = createViewModel()

        vm.effects.test {
            vm.onAction(QuickSuggestionsAction.DailyRemainingTapped)
            advanceUntilIdle()

            val effect = awaitItem() as QuickSuggestionsEffect.ShowDailyRemaining
            assertEquals(
                DailyRemainingSummary(
                    caloriesRemaining = 2000,
                    proteinRemainingGrams = 150,
                    carbsRemainingGrams = 200,
                    fatRemainingGrams = 65,
                    waterGlassesRemaining = 8
                ),
                effect.summary
            )
            assertTrue(logger.loggedTexts.isEmpty())
            assertEquals(0, logger.addWaterGlassCount)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
