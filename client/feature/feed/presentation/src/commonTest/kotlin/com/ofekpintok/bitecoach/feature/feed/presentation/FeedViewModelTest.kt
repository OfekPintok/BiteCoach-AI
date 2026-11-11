package com.ofekpintok.bitecoach.feature.feed.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.aiparser.MealParser
import com.ofekpintok.bitecoach.core.aiparser.ParseMealStreamEvent
import com.ofekpintok.bitecoach.core.aiparser.ParsedMeal
import com.ofekpintok.bitecoach.core.aiparser.ParsedMealItem
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.CurrentDateProvider
import com.ofekpintok.bitecoach.core.common.IdGenerator
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.testing.FakeCurrentDateProvider
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.domain.AddMealNoteUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.AddWaterGlassUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.DailyLog
import com.ofekpintok.bitecoach.feature.feed.domain.DeleteMealUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.GroupMealsBySlotUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.HydrationRepository
import com.ofekpintok.bitecoach.feature.feed.domain.LocalDateUtils
import com.ofekpintok.bitecoach.feature.feed.domain.Meal
import com.ofekpintok.bitecoach.feature.feed.domain.MealChatInteraction
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.MealRepository
import com.ofekpintok.bitecoach.feature.feed.domain.MealSource
import com.ofekpintok.bitecoach.feature.feed.domain.ObserveDailyLogUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.ObserveHudUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.ParseAndLogMealUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RefreshDailyLogUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RescaleMealItemUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.RetrySyncUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import com.ofekpintok.bitecoach.feature.feed.domain.UpdateMealPortionsUseCase
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class FeedViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testTimeZone = TimeZone.of("UTC+2")
    private val todayEpochMillis = LocalDateTime(2026, 5, 6, 13, 24, 0)
        .toInstant(testTimeZone).toEpochMilliseconds()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `live mode does not roll over at midnight while idle and only navigates to today on meal log`() = runTest {
        val env = TestEnv()
        val initialDate = LocalDate(2026, 5, 6)
        val nextDate = LocalDate(2026, 5, 7)

        val initialMeal = Meal(
            clientId = "meal-yesterday",
            serverId = "srv-1",
            timestampEpochMillis = todayEpochMillis,
            rawInput = "Late snack",
            openingText = "Logged",
            items = listOf(MealItem("item-1", "Snack", "🍎", "1 apple", 100, MacroNutrients(150, 1.0, 30.0, 0.0, 0))),
            totals = MacroNutrients(150, 1.0, 30.0, 0.0, 0),
            coachTip = "Eat well",
            note = null,
            source = MealSource.AI,
            syncStatus = SyncStatus.SYNCED
        )
        env.repo.saveOptimisticMeal(initialMeal)

        val vm = env.createViewModel()

        vm.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.isLoading)

            val loaded = awaitItem()
            assertEquals(initialDate, loaded.mode.date)
            assertEquals(150, loaded.hud.caloriesConsumed)
            assertFalse(loaded.showEmptyState)

            vm.onAction(FeedAction.InputChanged("Breakfast eggs"))
            val draftState = awaitItem()
            assertEquals("Breakfast eggs", draftState.inputText)

            // Midnight strikes: date provider moves to next day.
            // IDLE: feed must NOT roll over, HUD must NOT zero out, empty state must NOT show.
            env.dateProvider.emitDate(nextDate)
            env.nowEpochMillis = LocalDateTime(2026, 5, 7, 0, 5, 0).toInstant(testTimeZone).toEpochMilliseconds()

            assertEquals(initialDate, vm.uiState.value.mode.date)
            assertEquals(150, vm.uiState.value.hud.caloriesConsumed)
            assertEquals("Breakfast eggs", vm.uiState.value.inputText)
            assertFalse(vm.uiState.value.showEmptyState)

            // User logs a new meal: now it navigates to today's screen and displays shimmer skeleton
            env.parser.streamEvents = listOf(
                ParseMealStreamEvent.Status("Analyzing meal..."),
                ParseMealStreamEvent.Completed(
                    ParsedMeal(
                        openingText = "Logged your breakfast!",
                        items = listOf(
                            ParsedMealItem("Eggs", "🍳", "2 eggs", 120, MacroNutrients(200, 14.0, 2.0, 15.0, 0))
                        ),
                        totals = MacroNutrients(200, 14.0, 2.0, 15.0, 0),
                        coachTip = "High protein start!"
                    )
                )
            )

            vm.onAction(FeedAction.SendMessage)
            advanceUntilIdle()

            val completedState = expectMostRecentItem()
            assertEquals(nextDate, completedState.mode.date)
            assertEquals("", completedState.inputText)
            assertEquals(200, completedState.hud.caloriesConsumed)
            assertFalse(completedState.showEmptyState)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `historical ReadOnly mode does not roll over when midnight strikes`() = runTest {
        val env = TestEnv()
        val historicalDate = LocalDate(2026, 5, 4)
        val vm = env.createViewModel(dateIso = "2026-05-04")

        vm.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.isLoading)

            val loaded = awaitItem()
            assertEquals(historicalDate, loaded.mode.date)
            assertTrue(loaded.mode.isReadOnly)

            env.dateProvider.emitDate(LocalDate(2026, 5, 7))

            expectNoEvents()
            assertEquals(historicalDate, vm.uiState.value.mode.date)
            assertTrue(vm.uiState.value.mode.isReadOnly)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `empty day transitions from Loading to Content with showEmptyState true`() = runTest {
        val env = TestEnv()
        val vm = env.createViewModel()

        vm.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.isLoading)

            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertTrue(loaded.showEmptyState)
            assertTrue(loaded.timeline.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `SendMessage emits Parsing then maps meal to exact timeline sequence and scrolls to bottom`() = runTest {
        val env = TestEnv()
        env.parser.streamEvents = listOf(
            ParseMealStreamEvent.Status("Parsing nourishment..."),
            ParseMealStreamEvent.Completed(
                ParsedMeal(
                    openingText = "Got it! Crisp and delicious.",
                    items = listOf(
                        ParsedMealItem(
                            name = "Honeycrisp Apple (x2)",
                            emoji = "🍎",
                            portionDescription = "2 medium (~360g)",
                            grams = 360,
                            macros = MacroNutrients(190, 0.8, 50.0, 0.4, 0)
                        ),
                        ParsedMealItem(
                            name = "Fresh Drip Coffee",
                            emoji = "☕",
                            portionDescription = "1 cup (240ml)",
                            grams = 240,
                            macros = MacroNutrients(5, 0.3, 0.0, 0.0, 240)
                        )
                    ),
                    totals = MacroNutrients(195, 1.1, 50.0, 0.4, 240),
                    coachTip = "Pairing fruit with coffee is a light afternoon boost!"
                )
            )
        )

        val vm = env.createViewModel()

        vm.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded empty

            vm.onAction(FeedAction.InputChanged("I ate 2 apples and 1 cup of coffee"))
            val withInput = awaitItem()
            assertTrue(withInput.canSend)

            vm.onAction(FeedAction.SendMessage)
            advanceUntilIdle()

            val finalState = expectMostRecentItem()
            assertEquals("", finalState.inputText)
            assertFalse(finalState.showEmptyState)

            // Verify exact timeline ordering:
            // [SlotHeader, UserMessage, AiOpening, UnifiedMealCard, CoachTip]
            val timeline = finalState.timeline
            assertEquals(5, timeline.size)
            assertIs<FeedItemUi.SlotHeader>(timeline[0])
            assertIs<FeedItemUi.UserMessage>(timeline[1])
            assertIs<FeedItemUi.AiOpening>(timeline[2])
            assertIs<FeedItemUi.UnifiedMealCard>(timeline[3])
            val card = timeline[3] as FeedItemUi.UnifiedMealCard
            assertEquals(2, card.items.size)
            assertEquals("Honeycrisp Apple (x2)", card.items[0].name)
            assertEquals("Fresh Drip Coffee", card.items[1].name)
            assertEquals(195, card.totals.calories)
            assertIs<FeedItemUi.CoachTip>(timeline[4])

            cancelAndIgnoreRemainingEvents()
        }

        vm.effects.test {
            assertEquals(FeedEffect.ScrollToBottom, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `SendMessage failure emits ParseError item in timeline and RetryParse recovers`() = runTest {
        val env = TestEnv()
        env.parser.streamEvents = listOf(
            ParseMealStreamEvent.Failed(AppException.HallucinationException("Macro validation failed"))
        )
        val vm = env.createViewModel()

        vm.uiState.test {
            awaitItem()
            awaitItem()

            vm.onAction(FeedAction.InputChanged("mystery dish"))
            awaitItem()

            vm.onAction(FeedAction.SendMessage)
            advanceUntilIdle()

            val errorState = expectMostRecentItem()
            val errorItem = errorState.timeline.filterIsInstance<FeedItemUi.ParseError>().singleOrNull()
            assertNotNull(errorItem)
            assertEquals("mystery dish", errorItem.rawInput)

            // Now configure parser to succeed on RetryParse
            env.parser.streamEvents = listOf(
                ParseMealStreamEvent.Completed(
                    ParsedMeal(
                        openingText = "Parsed on retry!",
                        items = listOf(
                            ParsedMealItem(
                                name = "Avocado Toast",
                                emoji = "🥑",
                                portionDescription = "1 slice (120g)",
                                grams = 120,
                                macros = MacroNutrients(280, 7.0, 28.0, 16.0, 0)
                            )
                        ),
                        totals = MacroNutrients(280, 7.0, 28.0, 16.0, 0),
                        coachTip = "Healthy monounsaturated fats!"
                    )
                )
            )
            vm.onAction(FeedAction.RetryParse("mystery dish"))
            advanceUntilIdle()

            val recoveredState = expectMostRecentItem()
            assertTrue(recoveredState.timeline.none { it is FeedItemUi.ParseError })
            assertTrue(recoveredState.timeline.any { it is FeedItemUi.UnifiedMealCard })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `EditPortions sheet previews live rescaled totals and saves updated portions`() = runTest {
        val env = TestEnv()
        val seededMeal = Meal(
            clientId = "meal_apple",
            serverId = "srv_apple",
            timestampEpochMillis = todayEpochMillis,
            rawInput = "2 apples",
            openingText = "Great!",
            items = listOf(
                MealItem(
                    id = "item_1",
                    name = "Honeycrisp Apple",
                    emoji = "🍎",
                    portionDescription = "2 medium (360g)",
                    grams = 360,
                    macros = MacroNutrients(190, 0.8, 50.0, 0.4, 0)
                )
            ),
            totals = MacroNutrients(190, 0.8, 50.0, 0.4, 0),
            coachTip = "Fiber boost!",
            syncStatus = SyncStatus.SYNCED
        )
        env.repo.saveOptimisticMeal(seededMeal)

        val vm = env.createViewModel()

        vm.uiState.test {
            awaitItem()
            val loaded = awaitItem()
            assertNull(loaded.editSheet)

            vm.onAction(FeedAction.OpenEditPortions("meal_apple"))
            val sheetOpen = awaitItem()
            assertNotNull(sheetOpen.editSheet)
            assertEquals(190, sheetOpen.editSheet.previewTotals.calories)

            // Halve the portion to 180g -> live preview totals become 95 kcal
            vm.onAction(FeedAction.UpdatePortionGrams("item_1", "180"))
            val previewUpdated = awaitItem()
            assertEquals(95, previewUpdated.editSheet?.previewTotals?.calories)
            assertEquals(25.0, previewUpdated.editSheet?.previewTotals?.carbsGrams)
            assertTrue(previewUpdated.editSheet?.isValid == true)

            vm.onAction(FeedAction.SaveEditedPortions)
            advanceUntilIdle()

            val afterSave = expectMostRecentItem()
            assertNull(afterSave.editSheet)
            assertEquals(95, afterSave.hud.caloriesConsumed)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `DeletePortionItem removes item from edit sheet`() = runTest {
        val env = TestEnv()
        val seededMeal = Meal(
            clientId = "meal_multi",
            serverId = "srv_multi",
            timestampEpochMillis = todayEpochMillis,
            rawInput = "apple and orange",
            openingText = "Logged!",
            items = listOf(
                MealItem(
                    id = "item_1",
                    name = "Apple",
                    emoji = "🍎",
                    portionDescription = "1 medium",
                    grams = 100,
                    macros = MacroNutrients(50, 0.5, 12.0, 0.2, 0)
                ),
                MealItem(
                    id = "item_2",
                    name = "Orange",
                    emoji = "🍊",
                    portionDescription = "1 medium",
                    grams = 100,
                    macros = MacroNutrients(40, 1.0, 9.0, 0.1, 0)
                )
            ),
            totals = MacroNutrients(90, 1.5, 21.0, 0.3, 0),
            coachTip = "Fruit energy",
            syncStatus = SyncStatus.SYNCED
        )
        env.repo.saveOptimisticMeal(seededMeal)
        val vm = env.createViewModel()

        vm.uiState.test {
            awaitItem()
            awaitItem()
            vm.onAction(FeedAction.OpenEditPortions("meal_multi"))
            val sheetOpen = awaitItem()
            assertEquals(2, sheetOpen.editSheet?.items?.size)

            vm.onAction(FeedAction.DeletePortionItem("item_2"))
            val afterDelete = awaitItem()
            assertEquals(1, afterDelete.editSheet?.items?.size)
            assertEquals("item_1", afterDelete.editSheet?.items?.first()?.id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `DeletePortionItem on last item deletes meal and closes dialog`() = runTest {
        val env = TestEnv()
        val seededMeal = Meal(
            clientId = "meal_single",
            serverId = "srv_single",
            timestampEpochMillis = todayEpochMillis,
            rawInput = "1 apple",
            openingText = "Logged!",
            items = listOf(
                MealItem(
                    id = "item_1",
                    name = "Apple",
                    emoji = "🍎",
                    portionDescription = "1 medium",
                    grams = 100,
                    macros = MacroNutrients(50, 0.5, 12.0, 0.2, 0)
                )
            ),
            totals = MacroNutrients(50, 0.5, 12.0, 0.2, 0),
            coachTip = "Fruit energy",
            syncStatus = SyncStatus.SYNCED
        )
        env.repo.saveOptimisticMeal(seededMeal)
        val vm = env.createViewModel()

        vm.uiState.test {
            awaitItem()
            awaitItem()
            vm.onAction(FeedAction.OpenEditPortions("meal_single"))
            val sheetOpen = awaitItem()
            assertEquals(1, sheetOpen.editSheet?.items?.size)

            vm.onAction(FeedAction.DeletePortionItem("item_1"))
            advanceUntilIdle()

            val afterDelete = expectMostRecentItem()
            assertNull(afterDelete.editSheet)
            assertNull(env.repo.getMealByClientId("meal_single"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `SaveEditedPortions after deleting item persists only remaining item and rescaled totals`() = runTest {
        val env = TestEnv()
        val seededMeal = Meal(
            clientId = "meal_pair",
            serverId = "srv_pair",
            timestampEpochMillis = todayEpochMillis,
            rawInput = "apple and orange",
            openingText = "Logged!",
            items = listOf(
                MealItem(
                    id = "item_1",
                    name = "Apple",
                    emoji = "🍎",
                    portionDescription = "1 medium",
                    grams = 100,
                    macros = MacroNutrients(50, 0.5, 12.0, 0.2, 0)
                ),
                MealItem(
                    id = "item_2",
                    name = "Orange",
                    emoji = "🍊",
                    portionDescription = "1 medium",
                    grams = 100,
                    macros = MacroNutrients(40, 1.0, 9.0, 0.1, 0)
                )
            ),
            totals = MacroNutrients(90, 1.5, 21.0, 0.3, 0),
            coachTip = "Fruit energy",
            syncStatus = SyncStatus.SYNCED
        )
        env.repo.saveOptimisticMeal(seededMeal)
        val vm = env.createViewModel()

        vm.uiState.test {
            awaitItem()
            awaitItem()
            vm.onAction(FeedAction.OpenEditPortions("meal_pair"))
            val sheetOpen = awaitItem()
            assertEquals(2, sheetOpen.editSheet?.items?.size)

            vm.onAction(FeedAction.DeletePortionItem("item_2"))
            val afterDelete = awaitItem()
            assertEquals(1, afterDelete.editSheet?.items?.size)
            assertEquals(50, afterDelete.editSheet?.previewTotals?.calories)

            vm.onAction(FeedAction.SaveEditedPortions)
            advanceUntilIdle()

            val afterSave = expectMostRecentItem()
            assertNull(afterSave.editSheet)
            val updated = env.repo.getMealByClientId("meal_pair")
            assertNotNull(updated)
            assertEquals(1, updated.items.size)
            assertEquals("item_1", updated.items.first().id)
            assertEquals(50, updated.totals.calories)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `AddWaterGlass increments hydration segment and adds WaterItem to meal slot without calling parser`() = runTest {
        val env = TestEnv()
        val vm = env.createViewModel()

        vm.uiState.test {
            awaitItem()
            val initialLoaded = awaitItem()
            assertEquals(0, initialLoaded.hud.hydration.filledSegments)

            vm.onAction(FeedAction.AddWaterGlass)
            advanceUntilIdle()

            val afterGlass = expectMostRecentItem()
            assertEquals(1, afterGlass.hud.hydration.filledSegments)
            assertEquals(250, afterGlass.hud.hydration.consumedMl)
            assertFalse(afterGlass.showEmptyState)
            val card = afterGlass.timeline.filterIsInstance<FeedItemUi.UnifiedMealCard>().single()
            assertEquals(250, card.totals.waterMl)
            assertEquals(0, env.parser.callCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `MealLogger logFromText drives FeedViewModel timeline and emits ScrollToBottom`() = runTest {
        val env = TestEnv()
        env.parser.streamEvents = listOf(
            ParseMealStreamEvent.Completed(
                ParsedMeal(
                    openingText = "Logged from suggestion chip!",
                    items = listOf(
                        ParsedMealItem(
                            name = "Greek Yogurt Bowl",
                            emoji = "🥣",
                            portionDescription = "1 bowl (200g)",
                            grams = 200,
                            macros = MacroNutrients(220, 18.0, 24.0, 5.0, 0)
                        )
                    ),
                    totals = MacroNutrients(220, 18.0, 24.0, 5.0, 0),
                    coachTip = "High protein snack!"
                )
            )
        )

        val vm = env.createViewModel()
        val mealLogger = com.ofekpintok.bitecoach.feature.feed.domain.MealLoggerImpl(
            parseAndLogMealUseCase = env.parseAndLogMealUseCase,
            addWaterGlassUseCase = env.addWaterGlassUseCase
        )

        vm.uiState.test {
            awaitItem()
            awaitItem()

            val logResult = mealLogger.logFromText("Greek yogurt bowl")
            assertTrue(logResult.isSuccess)
            advanceUntilIdle()

            val finalState = expectMostRecentItem()
            assertFalse(finalState.showEmptyState)
            assertTrue(finalState.timeline.any { it is FeedItemUi.UnifiedMealCard })
            cancelAndIgnoreRemainingEvents()
        }

        vm.effects.test {
            assertEquals(FeedEffect.ScrollToBottom, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ReadOnly mode disables editing and ignores mutation actions`() = runTest {
        val env = TestEnv()
        val yesterdayEpoch = LocalDateTime(2026, 5, 5, 9, 0, 0)
            .toInstant(testTimeZone).toEpochMilliseconds()
        env.repo.saveOptimisticMeal(
            Meal(
                clientId = "meal_yesterday",
                serverId = "srv_y",
                timestampEpochMillis = yesterdayEpoch,
                rawInput = "Avocado toast",
                openingText = "Morning!",
                items = emptyList(),
                totals = MacroNutrients(280, 7.0, 28.0, 16.0, 0),
                coachTip = "Tip",
                syncStatus = SyncStatus.SYNCED
            )
        )

        val vm = env.createViewModel(dateIso = "2026-05-05")

        vm.uiState.test {
            awaitItem()
            val loaded = awaitItem()
            assertIs<FeedMode.ReadOnly>(loaded.mode)
            assertTrue(loaded.mode.isReadOnly)
            assertFalse(loaded.canSend)

            val card = loaded.timeline.filterIsInstance<FeedItemUi.UnifiedMealCard>().single()
            assertFalse(card.isEditable)

            // Mutation actions should be ignored in ReadOnly mode
            vm.onAction(FeedAction.InputChanged("should not change"))
            vm.onAction(FeedAction.OpenEditPortions("meal_yesterday"))
            vm.onAction(FeedAction.OpenAddNote("meal_yesterday"))
            vm.onAction(FeedAction.AddWaterGlass)
            advanceUntilIdle()

            assertNull(loaded.editSheet)
            assertNull(loaded.noteSheet)
            assertEquals(0, env.parser.callCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private inner class TestEnv {
        val repo = FakePresentationMealRepository(testTimeZone)
        val parser = FakeStreamMealParser()
        private var idSeq = 0
        private val idGen = IdGenerator { "id_${++idSeq}" }
        var nowEpochMillis: Long = todayEpochMillis
        private val clock = ClockProvider { nowEpochMillis }
        private val tzProvider = TimeZoneProvider { testTimeZone }
        val dateProvider = FakeCurrentDateProvider(LocalDate(2026, 5, 6))
        private val goalsProvider = object : DailyGoalsProvider {
            override fun observeDailyGoals(): Flow<DailyGoals?> = flowOf(
                DailyGoals(
                    calories = 1850,
                    proteinGrams = 130.0,
                    carbsGrams = 210.0,
                    fatGrams = 65.0,
                    waterMl = 2000
                )
            )
            override fun observeGoalsConfigured(): Flow<Boolean> = flowOf(true)
            override suspend fun clearProfileCache() {}
        }
        val hydrationRepo = object : HydrationRepository {
            override fun observeWaterIntakeMl(date: LocalDate): Flow<Int> =
                repo.observeWater(date)

            override suspend fun addGlass(date: LocalDate?): Result<Int> {
                val targetDate = date ?: LocalDate(2026, 5, 6)
                val updated = repo.addWater(targetDate, HydrationConstants.WATER_GLASS_ML)
                return Result.success(updated)
            }

            override suspend fun clearLocalHydration() {
                repo.clearLocalMeals()
            }
        }
        val parseAndLogMealUseCase = ParseAndLogMealUseCase(parser, repo, idGen, clock)
        val addWaterGlassUseCase = AddWaterGlassUseCase(repo, idGen, clock)

        fun createViewModel(dateIso: String? = null): FeedViewModel {
            val rescale = RescaleMealItemUseCase()
            return FeedViewModel(
                observeDailyLogUseCase = ObserveDailyLogUseCase(repo),
                refreshDailyLogUseCase = RefreshDailyLogUseCase(repo),
                observeHudUseCase = ObserveHudUseCase(repo, goalsProvider),
                parseAndLogMealUseCase = parseAndLogMealUseCase,
                rescaleMealItemUseCase = rescale,
                updateMealPortionsUseCase = UpdateMealPortionsUseCase(repo, rescale),
                addMealNoteUseCase = AddMealNoteUseCase(repo),
                addWaterGlassUseCase = addWaterGlassUseCase,
                retrySyncUseCase = RetrySyncUseCase(repo),
                groupMealsBySlotUseCase = GroupMealsBySlotUseCase(tzProvider),
                clockProvider = clock,
                timeZoneProvider = tzProvider,
                currentDateProvider = dateProvider,
                deleteMealUseCase = DeleteMealUseCase(repo),
                dateIso = dateIso
            )
        }
    }

    private class FakeStreamMealParser : MealParser {
        var callCount = 0
        var streamEvents: List<ParseMealStreamEvent> = emptyList()

        override suspend fun parseMeal(rawText: String): Result<ParsedMeal> {
            callCount++
            val completed = streamEvents.filterIsInstance<ParseMealStreamEvent.Completed>().firstOrNull()
            if (completed != null) return Result.success(completed.meal)
            val failed = streamEvents.filterIsInstance<ParseMealStreamEvent.Failed>().firstOrNull()
            return Result.failure(failed?.exception ?: AppException.UnknownException("Failed"))
        }

        override fun parseMealStream(rawText: String): Flow<ParseMealStreamEvent> = flow {
            callCount++
            for (event in streamEvents) {
                emit(event)
            }
        }
    }

    private class FakePresentationMealRepository(
        private val timeZone: TimeZone
    ) : MealRepository {
        private val state = MutableStateFlow<Map<String, Meal>>(emptyMap())
        private val waterByDate = MutableStateFlow<Map<LocalDate, Int>>(emptyMap())

        fun observeWater(date: LocalDate): Flow<Int> =
            waterByDate.map { it[date] ?: 0 }

        fun addWater(date: LocalDate, deltaMl: Int): Int {
            val updated = (waterByDate.value[date] ?: 0) + deltaMl
            waterByDate.update { it + (date to updated) }
            return updated
        }

        override fun observeDailyLog(date: LocalDate): Flow<DailyLog> =
            kotlinx.coroutines.flow.combine(state, waterByDate) { map, waterMap ->
                val meals = map.values.filter {
                    LocalDateUtils.epochMillisToLocalDate(it.timestampEpochMillis, timeZone) == date
                }.sortedBy { it.timestampEpochMillis }
                val mealTotals = meals.fold(MacroNutrients.ZERO) { acc, m -> acc + m.totals }
                val waterMl = waterMap[date] ?: 0
                DailyLog(
                    date = date,
                    meals = meals,
                    totals = mealTotals.copy(waterMl = mealTotals.waterMl + waterMl),
                    waterIntakeMl = waterMl
                )
            }

        override suspend fun refresh(date: LocalDate): Result<Unit> = Result.success(Unit)

        override suspend fun saveOptimisticMeal(meal: Meal): Result<Meal> {
            val synced = meal.copy(syncStatus = SyncStatus.SYNCED, serverId = "srv_${meal.clientId}")
            state.update { it + (synced.clientId to synced) }
            return Result.success(synced)
        }

        override suspend fun updateMealPortions(
            clientId: String,
            updatedItems: List<MealItem>,
            updatedTotals: MacroNutrients
        ): Result<Meal> {
            val existing = state.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val updated = existing.copy(
                items = updatedItems,
                totals = updatedTotals,
                source = MealSource.MANUAL_EDITED
            )
            state.update { it + (clientId to updated) }
            return Result.success(updated)
        }

        override suspend fun deleteMeal(clientId: String): Result<Unit> {
            state.update { it - clientId }
            return Result.success(Unit)
        }

        override suspend fun updateMealNote(clientId: String, note: String?): Result<Meal> {
            val existing = state.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val updated = existing.copy(note = note, source = MealSource.MANUAL_EDITED)
            state.update { it + (clientId to updated) }
            return Result.success(updated)
        }

        override suspend fun syncPendingMeal(clientId: String): Result<Meal> {
            val existing = state.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val synced = existing.copy(syncStatus = SyncStatus.SYNCED)
            state.update { it + (clientId to synced) }
            return Result.success(synced)
        }

        override suspend fun getMealByClientId(clientId: String): Meal? = state.value[clientId]

        override suspend fun getActiveMealForSlot(date: LocalDate, slot: MealSlot): Meal? {
            return state.value.values
                .filter {
                    val mDate = LocalDateUtils.epochMillisToLocalDate(it.timestampEpochMillis, timeZone)
                    val mSlot = MealSlot.fromLocalTime(LocalDateUtils.epochMillisToLocalHour(it.timestampEpochMillis, timeZone))
                    mDate == date && mSlot == slot
                }
                .maxByOrNull { it.timestampEpochMillis }
        }

        override suspend fun appendMealItems(
            clientId: String,
            newItems: List<MealItem>,
            newTotals: MacroNutrients,
            interaction: MealChatInteraction,
            latestCoachTip: String
        ): Result<Meal> {
            val existing = state.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val updated = existing.copy(
                items = existing.items + newItems,
                totals = existing.totals + newTotals,
                rawInput = existing.rawInput + "\n" + interaction.rawInput,
                openingText = interaction.openingText,
                coachTip = if (latestCoachTip.isNotBlank()) latestCoachTip else existing.coachTip,
                chatInteractions = existing.chatInteractions + interaction,
                syncStatus = SyncStatus.SYNCED
            )
            state.update { it + (clientId to updated) }
            return Result.success(updated)
        }

        override suspend fun appendMealWater(
            clientId: String,
            deltaWaterMl: Int,
            interaction: MealChatInteraction
        ): Result<Meal> {
            val existing = state.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val updated = existing.copy(
                totals = existing.totals.copy(waterMl = existing.totals.waterMl + deltaWaterMl),
                rawInput = existing.rawInput + "\n" + interaction.rawInput,
                openingText = interaction.openingText,
                chatInteractions = existing.chatInteractions + interaction,
                syncStatus = SyncStatus.SYNCED
            )
            state.update { it + (clientId to updated) }
            return Result.success(updated)
        }

        override suspend fun clearLocalMeals() {
            state.value = emptyMap()
            waterByDate.value = emptyMap()
        }
    }
}

