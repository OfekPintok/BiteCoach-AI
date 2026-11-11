package com.ofekpintok.bitecoach.feature.feed.domain

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.aiparser.MealParser
import com.ofekpintok.bitecoach.core.aiparser.ParseMealStreamEvent
import com.ofekpintok.bitecoach.core.aiparser.ParsedMeal
import com.ofekpintok.bitecoach.core.aiparser.ParsedMealItem
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.IdGenerator
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class FeedDomainTest {

    private val testTimeZone = TimeZone.of("UTC+2")

    @Test
    fun `mergeOrStackItems stacks same water glasses and same food items but separates water bottle`() {
        val waterGlass = MealItem(
            id = "w1",
            name = "Water",
            emoji = "💧",
            portionDescription = "1 glass (250 ml)",
            grams = 250,
            macros = MacroNutrients(0, 0.0, 0.0, 0.0, 250)
        )
        val waterGlassSuggestion = MealItem(
            id = "w2",
            name = "1 glass of water",
            emoji = "💧",
            portionDescription = "1 glass (250 ml)",
            grams = 250,
            macros = MacroNutrients(0, 0.0, 0.0, 0.0, 250)
        )
        val waterBottle = MealItem(
            id = "w_bottle",
            name = "Water Bottle",
            emoji = "🍾",
            portionDescription = "1 bottle (500 ml)",
            grams = 500,
            macros = MacroNutrients(0, 0.0, 0.0, 0.0, 500)
        )
        val chicken1 = MealItem(
            id = "c1",
            name = "Grilled chicken breast with rice",
            emoji = "🍗",
            portionDescription = "1 serving (200g)",
            grams = 200,
            macros = MacroNutrients(320, 18.0, 35.0, 12.0, 0)
        )
        val chicken2 = MealItem(
            id = "c2",
            name = "Grilled chicken breast with rice",
            emoji = "🍗",
            portionDescription = "1 serving (200g)",
            grams = 200,
            macros = MacroNutrients(320, 18.0, 35.0, 12.0, 0)
        )

        val stackedWater = listOf(waterGlass).mergeOrStackItems(listOf(waterGlassSuggestion))
        assertEquals(1, stackedWater.size)
        assertEquals(500, stackedWater[0].macros.waterMl)
        assertEquals("2 glasses (500 ml)", stackedWater[0].portionDescription)

        val withBottle = stackedWater.mergeOrStackItems(listOf(waterBottle))
        assertEquals(2, withBottle.size)
        assertEquals("Water", withBottle[0].name)
        assertEquals("Water Bottle", withBottle[1].name)

        val stackedChicken = listOf(chicken1).mergeOrStackItems(listOf(chicken2))
        assertEquals(1, stackedChicken.size)
        assertEquals(400, stackedChicken[0].grams)
        assertEquals(640, stackedChicken[0].macros.calories)
    }

    @Test
    fun `RescaleMealItemUseCase scales 360g 190kcal to 180g 95kcal linearly preserves portionDescription and rejects 0g`() {
        val rescale = RescaleMealItemUseCase()
        val appleItem = MealItem(
            id = "item_apple",
            name = "Medium Apples",
            emoji = "🍎",
            portionDescription = "2 medium (360g)",
            grams = 360,
            macros = MacroNutrients(
                calories = 190,
                proteinGrams = 1.0,
                carbsGrams = 50.0,
                fatGrams = 0.6,
                waterMl = 0
            )
        )

        val halfResult = rescale(appleItem, 180)
        assertTrue(halfResult.isSuccess)
        val halfItem = halfResult.getOrThrow()
        assertEquals(180, halfItem.grams)
        assertEquals("2 medium (360g)", halfItem.portionDescription)
        assertEquals(95, halfItem.macros.calories)
        assertEquals(0.5, halfItem.macros.proteinGrams)
        assertEquals(25.0, halfItem.macros.carbsGrams)
        assertEquals(0.3, halfItem.macros.fatGrams)

        val restored = rescale(
            item = halfItem,
            newGrams = 360,
            baselineGrams = appleItem.grams,
            baselineMacros = appleItem.macros
        ).getOrThrow()
        assertEquals(190, restored.macros.calories)
        assertEquals(50.0, restored.macros.carbsGrams)

        val zeroResult = rescale(appleItem, 0)
        assertIs<AppException.ValidationException>(zeroResult.exceptionOrNull())

        val negativeResult = rescale(appleItem, -50)
        assertIs<AppException.ValidationException>(negativeResult.exceptionOrNull())
    }

    @Test
    fun `ObserveHudUseCase returns null when DailyGoals is null and computes overGoal and glasses when configured`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        val goalsFlow = MutableStateFlow<DailyGoals?>(null)
        val goalsProvider = object : DailyGoalsProvider {
            override fun observeDailyGoals(): Flow<DailyGoals?> = goalsFlow
            override fun observeGoalsConfigured(): Flow<Boolean> = goalsFlow.map { it != null }
            override suspend fun clearProfileCache() {
                goalsFlow.value = null
            }
        }
        val observeHud = ObserveHudUseCase(fakeRepo, goalsProvider)

        val date = LocalDate(2026, 5, 6)
        val mealTs = LocalDateTime(2026, 5, 6, 12, 0, 0).toInstant(testTimeZone).toEpochMilliseconds()

        fakeRepo.saveOptimisticMeal(
            Meal(
                clientId = "m1",
                timestampEpochMillis = mealTs,
                rawInput = "Big meal + water",
                openingText = "Logged!",
                items = emptyList(),
                totals = MacroNutrients(
                    calories = 2000, // Over 1850 goal
                    proteinGrams = 70.0, // 50% of 140g
                    carbsGrams = 250.0, // Over 200g goal
                    fatGrams = 25.0, // 50% of 50g
                    waterMl = 1250 // 5 glasses out of 8
                ),
                coachTip = "Tip"
            )
        )

        observeHud(date).test {
            assertNull(awaitItem())

            goalsFlow.value = DailyGoals(
                calories = 1850,
                proteinGrams = 140.0,
                carbsGrams = 200.0,
                fatGrams = 50.0,
                waterMl = 2000 // 8 glasses
            )

            val hud = awaitItem()!!
            assertEquals(2000, hud.caloriesConsumed)
            assertEquals(1850, hud.calorieGoal)
            assertEquals(-150, hud.caloriesRemaining)
            assertTrue(hud.isCaloriesOverGoal)

            assertEquals(70.0, hud.protein.consumed)
            assertFalse(hud.protein.isOverGoal)

            assertEquals(250.0, hud.carbs.consumed)
            assertTrue(hud.carbs.isOverGoal)

            assertEquals(5.0, hud.hydration.glassesConsumed)
            assertEquals(8, hud.hydration.glassGoal)
            assertFalse(hud.hydration.isOverGoal)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ParseAndLogMealUseCase rejects blank input propagates parser errors with nothing saved and saves once on success`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        val fakeParser = FakeTestMealParser()
        var idSeq = 0
        val useCase = ParseAndLogMealUseCase(
            mealParser = fakeParser,
            mealRepository = fakeRepo,
            idGenerator = IdGenerator { "gen_${++idSeq}" },
            clockProvider = ClockProvider { 1778052720000L }
        )

        // 1. Blank input -> no parser call, nothing saved
        val blankResult = useCase("   ")
        assertIs<AppException.ValidationException>(blankResult.exceptionOrNull())
        assertEquals(0, fakeParser.callCount)
        assertEquals(0, fakeRepo.saveCallCount)

        // 2. Hallucination error -> typed failure, nothing saved, activeParseSession is Error
        fakeParser.nextResult = Result.failure(AppException.HallucinationException("Macro mismatch"))
        val hallucinationResult = useCase("mystery food")
        assertIs<AppException.HallucinationException>(hallucinationResult.exceptionOrNull())
        assertIs<ActiveParseSession.Error>(useCase.activeParseSession.value)
        assertEquals(1, fakeParser.callCount)
        assertEquals(0, fakeRepo.saveCallCount)

        // 3. Network error -> typed failure, nothing saved
        fakeParser.nextResult = Result.failure(AppException.NetworkException("Offline", 503))
        val networkResult = useCase("2 apples")
        assertIs<AppException.NetworkException>(networkResult.exceptionOrNull())
        assertEquals(2, fakeParser.callCount)
        assertEquals(0, fakeRepo.saveCallCount)

        // 4. Success -> exactly one save and activeParseSession resets to Idle
        fakeParser.nextResult = Result.success(
            ParsedMeal(
                openingText = "Great snack!",
                items = listOf(
                    ParsedMealItem(
                        name = "Medium Apples",
                        emoji = "🍎",
                        portionDescription = "2 units (360g)",
                        grams = 360,
                        macros = MacroNutrients(190, 1.0, 50.0, 0.6, 0)
                    )
                ),
                totals = MacroNutrients(190, 1.0, 50.0, 0.6, 0),
                coachTip = "Apples are rich in soluble fiber."
            )
        )
        val successResult = useCase("  2 apples  ")
        assertTrue(successResult.isSuccess)
        assertEquals(ActiveParseSession.Idle, useCase.activeParseSession.value)
        assertEquals(3, fakeParser.callCount)
        assertEquals(1, fakeRepo.saveCallCount)

        val savedMeal = successResult.getOrThrow()
        assertEquals("2 apples", savedMeal.rawInput)
        assertEquals(360, savedMeal.items.single().grams)
        assertEquals(190, savedMeal.items.single().macros.calories)
    }

    @Test
    fun `GroupMealsBySlotUseCase groups meals chronologically into MealSlot buckets`() {
        val groupUseCase = GroupMealsBySlotUseCase(TimeZoneProvider { testTimeZone })

        val breakfastTs = LocalDateTime(2026, 5, 6, 8, 32, 0).toInstant(testTimeZone).toEpochMilliseconds()
        val lunchTs = LocalDateTime(2026, 5, 6, 12, 45, 0).toInstant(testTimeZone).toEpochMilliseconds()
        val dinnerTs = LocalDateTime(2026, 5, 6, 19, 15, 0).toInstant(testTimeZone).toEpochMilliseconds()

        val meals = listOf(
            emptyMeal("m_dinner", dinnerTs),
            emptyMeal("m_breakfast", breakfastTs),
            emptyMeal("m_lunch", lunchTs)
        )

        val slotted = groupUseCase(meals)
        assertEquals(3, slotted.size)
        assertEquals(MealSlot.BREAKFAST, slotted[0].slot)
        assertEquals("m_breakfast", slotted[0].meals.single().clientId)
        assertEquals(MealSlot.LUNCH, slotted[1].slot)
        assertEquals("m_lunch", slotted[1].meals.single().clientId)
        assertEquals(MealSlot.DINNER, slotted[2].slot)
        assertEquals("m_dinner", slotted[2].meals.single().clientId)
    }

    @Test
    fun `AddMealNoteUseCase trims whitespace enforces max length and clears on blank`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        val meal = emptyMeal("m_note", 1778052720000L)
        fakeRepo.saveOptimisticMeal(meal)

        val addNote = AddMealNoteUseCase(fakeRepo)

        val saved = addNote("m_note", "  Felt great after this meal!  ").getOrThrow()
        assertEquals("Felt great after this meal!", saved.note)

        val cleared = addNote("m_note", "   ").getOrThrow()
        assertNull(cleared.note)

        val tooLong = "a".repeat(AddMealNoteUseCase.MAX_NOTE_LENGTH + 1)
        val tooLongResult = addNote("m_note", tooLong)
        assertIs<AppException.ValidationException>(tooLongResult.exceptionOrNull())
    }

    @Test
    fun `UpdateMealPortionsUseCase with deletedItemIds filters out deleted items and recalculates totals`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        val initialMeal = Meal(
            clientId = "meal_combo",
            serverId = "srv_combo",
            timestampEpochMillis = 1000L,
            rawInput = "banana and yogurt",
            openingText = "Logged",
            items = listOf(
                MealItem("item_1", "Banana", "🍌", "1 medium", 120, MacroNutrients(105, 1.3, 27.0, 0.4, 0)),
                MealItem("item_2", "Greek Yogurt", "🥣", "1 cup", 200, MacroNutrients(130, 22.0, 6.0, 0.0, 0))
            ),
            totals = MacroNutrients(235, 23.3, 33.0, 0.4, 0),
            coachTip = "Great snack",
            syncStatus = SyncStatus.SYNCED
        )
        fakeRepo.saveOptimisticMeal(initialMeal)

        val useCase = UpdateMealPortionsUseCase(fakeRepo)
        val result = useCase(
            clientId = "meal_combo",
            gramsByItemId = mapOf("item_1" to 120),
            deletedItemIds = setOf("item_2")
        ).getOrThrow()

        assertEquals(1, result.items.size)
        assertEquals("item_1", result.items.first().id)
        assertEquals(105, result.totals.calories)
        assertEquals(1.3, result.totals.proteinGrams)
    }

    @Test
    fun `UpdateMealPortionsUseCase deletes meal when all items are deleted`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        val initialMeal = Meal(
            clientId = "meal_solo",
            serverId = "srv_solo",
            timestampEpochMillis = 1000L,
            rawInput = "banana",
            openingText = "Logged",
            items = listOf(
                MealItem("item_1", "Banana", "🍌", "1 medium", 120, MacroNutrients(105, 1.3, 27.0, 0.4, 0))
            ),
            totals = MacroNutrients(105, 1.3, 27.0, 0.4, 0),
            coachTip = "Great snack",
            syncStatus = SyncStatus.SYNCED
        )
        fakeRepo.saveOptimisticMeal(initialMeal)

        val useCase = UpdateMealPortionsUseCase(fakeRepo)
        useCase(
            clientId = "meal_solo",
            gramsByItemId = emptyMap(),
            deletedItemIds = setOf("item_1")
        ).getOrThrow()

        assertNull(fakeRepo.getMealByClientId("meal_solo"))
    }

    @Test
    fun `read-only date refuses mutations across ParseAndLog UpdatePortions AddNote and AddWaterGlass`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        val fakeParser = FakeTestMealParser()
        val parseUseCase = ParseAndLogMealUseCase(
            mealParser = fakeParser,
            mealRepository = fakeRepo,
            idGenerator = IdGenerator { "id" },
            clockProvider = ClockProvider { 1000L }
        )
        val updatePortionsUseCase = UpdateMealPortionsUseCase(fakeRepo)
        val addNoteUseCase = AddMealNoteUseCase(fakeRepo)
        val addWaterUseCase = AddWaterGlassUseCase(
            mealRepository = fakeRepo,
            idGenerator = IdGenerator { "id" },
            clockProvider = ClockProvider { 1000L }
        )

        assertIs<AppException.ValidationException>(
            parseUseCase("2 eggs", isReadOnly = true).exceptionOrNull()
        )
        assertEquals(0, fakeParser.callCount)
        assertEquals(0, fakeRepo.saveCallCount)

        assertIs<AppException.ValidationException>(
            updatePortionsUseCase("m1", mapOf("i1" to 200), isReadOnly = true).exceptionOrNull()
        )
        val deleteMealUseCase = DeleteMealUseCase(fakeRepo)
        assertIs<AppException.ValidationException>(
            deleteMealUseCase("m1", isReadOnly = true).exceptionOrNull()
        )
        assertIs<AppException.ValidationException>(
            addNoteUseCase("m1", "new note", isReadOnly = true).exceptionOrNull()
        )
        assertIs<AppException.ValidationException>(
            addWaterUseCase(isReadOnly = true).exceptionOrNull()
        )
    }

    @Test
    fun `concurrent ParseAndLogMealUseCase calls are serialized and do not clobber activeParseSession`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        val gate1 = kotlinx.coroutines.CompletableDeferred<ParsedMeal>()
        var callNum = 0
        val gatedParser = object : MealParser {
            override suspend fun parseMeal(rawText: String): Result<ParsedMeal> =
                Result.failure(AppException.UnknownException("Unused"))

            override fun parseMealStream(rawText: String): Flow<ParseMealStreamEvent> = kotlinx.coroutines.flow.flow {
                callNum++
                emit(ParseMealStreamEvent.Status("Analyzing $rawText..."))
                if (callNum == 1) {
                    val meal = gate1.await()
                    emit(ParseMealStreamEvent.Completed(meal))
                } else {
                    emit(
                        ParseMealStreamEvent.Completed(
                            ParsedMeal(
                                openingText = "Second",
                                items = emptyList(),
                                totals = MacroNutrients(200, 10.0, 20.0, 5.0, 0),
                                coachTip = "Tip 2"
                            )
                        )
                    )
                }
            }
        }

        var idSeq = 0
        val useCase = ParseAndLogMealUseCase(
            mealParser = gatedParser,
            mealRepository = fakeRepo,
            idGenerator = IdGenerator { "id_${++idSeq}" },
            clockProvider = ClockProvider { 1000L }
        )

        val job1 = kotlinx.coroutines.CoroutineScope(coroutineContext).let {
            async { useCase("First meal") }
        }
        kotlinx.coroutines.delay(10L)
        val job2 = async { useCase("Second meal") }
        kotlinx.coroutines.delay(10L)

        // While job1 is awaiting gate1, job2 must wait on the mutex and not overwrite activeParseSession
        val activeWhileFirstInFlight = useCase.activeParseSession.value
        assertIs<ActiveParseSession.Parsing>(activeWhileFirstInFlight)
        assertEquals("First meal", activeWhileFirstInFlight.rawInput)

        gate1.complete(
            ParsedMeal(
                openingText = "First",
                items = emptyList(),
                totals = MacroNutrients(100, 5.0, 10.0, 2.0, 0),
                coachTip = "Tip 1"
            )
        )

        assertTrue(job1.await().isSuccess)
        assertTrue(job2.await().isSuccess)
        assertEquals(ActiveParseSession.Idle, useCase.activeParseSession.value)
        assertEquals(1, fakeRepo.saveCallCount)
        assertEquals(1, fakeRepo.appendCallCount)
    }

    @Test
    fun `ParseAndLogMealUseCase groups consecutive inputs in the same timeframe and appends items and interactions`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        var currentTime = LocalDateTime(2026, 5, 6, 23, 15, 0).toInstant(testTimeZone).toEpochMilliseconds()
        val clock = ClockProvider { currentTime }
        var idCounter = 1
        val idGen = IdGenerator { "id_${idCounter++}" }
        val fakeParser = FakeTestMealParser()
        val useCase = ParseAndLogMealUseCase(
            mealParser = fakeParser,
            mealRepository = fakeRepo,
            idGenerator = idGen,
            clockProvider = clock,
            timeZoneProvider = TimeZoneProvider { testTimeZone }
        )

        fakeParser.nextResult = Result.success(
            ParsedMeal(
                openingText = "Logged your 1 Pro Yogurt!",
                items = listOf(
                    ParsedMealItem("Pro Yogurt", "🥛", "1 container (200g)", 200, MacroNutrients(320, 18.0, 35.0, 12.0, 0))
                ),
                totals = MacroNutrients(320, 18.0, 35.0, 12.0, 0),
                coachTip = "Great protein source!"
            )
        )
        val firstResult = useCase("1 Pro Yogurt")
        assertTrue(firstResult.isSuccess)
        val firstMeal = firstResult.getOrThrow()
        assertEquals(1, fakeRepo.saveCallCount)
        assertEquals(0, fakeRepo.appendCallCount)
        assertEquals(1, firstMeal.items.size)
        assertEquals("1 Pro Yogurt", firstMeal.rawInput)
        assertEquals(1, firstMeal.chatInteractions.size)

        currentTime += 5 * 60 * 1000L
        fakeParser.nextResult = Result.success(
            ParsedMeal(
                openingText = "Logged your 1 Banana!",
                items = listOf(
                    ParsedMealItem("Banana", "🍌", "1 medium (118g)", 118, MacroNutrients(105, 1.3, 27.0, 0.3, 0))
                ),
                totals = MacroNutrients(105, 1.3, 27.0, 0.3, 0),
                coachTip = "Good potassium boost!"
            )
        )
        val secondResult = useCase("1 Banana")
        assertTrue(secondResult.isSuccess)
        val mergedMeal = secondResult.getOrThrow()
        assertEquals(1, fakeRepo.saveCallCount)
        assertEquals(1, fakeRepo.appendCallCount)
        assertEquals(2, mergedMeal.items.size)
        assertEquals("Pro Yogurt", mergedMeal.items[0].name)
        assertEquals("Banana", mergedMeal.items[1].name)
        assertEquals(425, mergedMeal.totals.calories)
        assertEquals(19.3, mergedMeal.totals.proteinGrams)
        assertEquals("Good potassium boost!", mergedMeal.coachTip)
        assertEquals(2, mergedMeal.chatInteractions.size)
        assertEquals("1 Pro Yogurt", mergedMeal.chatInteractions[0].rawInput)
        assertEquals("1 Banana", mergedMeal.chatInteractions[1].rawInput)
    }

    @Test
    fun `AddWaterGlassUseCase appends water to active meal without creating a separate food item`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        var currentTime = LocalDateTime(2026, 5, 6, 23, 15, 0).toInstant(testTimeZone).toEpochMilliseconds()
        val clock = ClockProvider { currentTime }
        var idCounter = 1
        val idGen = IdGenerator { "id_${idCounter++}" }
        val tzProvider = TimeZoneProvider { testTimeZone }

        val addWater = AddWaterGlassUseCase(
            mealRepository = fakeRepo,
            idGenerator = idGen,
            clockProvider = clock,
            timeZoneProvider = tzProvider
        )

        val activeMeal = Meal(
            clientId = "meal_initial",
            serverId = "srv_initial",
            timestampEpochMillis = currentTime,
            rawInput = "1 Pro Yogurt",
            openingText = "Logged yogurt",
            items = listOf(
                MealItem("item_1", "Pro Yogurt", "🥛", "1 serving", 200, MacroNutrients(320, 18.0, 35.0, 12.0, 0))
            ),
            totals = MacroNutrients(320, 18.0, 35.0, 12.0, 0),
            coachTip = "Initial tip",
            chatInteractions = listOf(MealChatInteraction("chat_1", "1 Pro Yogurt", "Logged yogurt", currentTime))
        )
        fakeRepo.saveOptimisticMeal(activeMeal)

        currentTime += 2 * 60 * 1000L
        val result = addWater()
        assertTrue(result.isSuccess)
        val updated = result.getOrThrow()
        assertEquals(1, fakeRepo.appendWaterCallCount)
        assertEquals(250, updated.totals.waterMl)
        assertEquals(320, updated.totals.calories)
        assertEquals(1, updated.items.size)
        assertEquals("Pro Yogurt", updated.items[0].name)
        assertEquals(2, updated.chatInteractions.size)
        assertEquals("+1 glass of water", updated.chatInteractions[1].rawInput)
    }

    @Test
    fun `Meal uniqueChatInteractions deduplicates chat interactions with duplicate IDs`() {
        val interaction1 = MealChatInteraction("chat_1", "1 Apple", "Logged apple", 1000L)
        val interaction2 = MealChatInteraction("chat_2", "1 Banana", "Logged banana", 2000L)
        val meal = Meal(
            clientId = "meal_1",
            timestampEpochMillis = 1000L,
            rawInput = "1 Apple",
            openingText = "Logged apple",
            items = emptyList(),
            totals = MacroNutrients.ZERO,
            coachTip = "Tip",
            chatInteractions = listOf(interaction1, interaction1, interaction2)
        )

        assertEquals(2, meal.uniqueChatInteractions.size)
        assertEquals(listOf("chat_1", "chat_2"), meal.uniqueChatInteractions.map { it.id })
    }

    @Test
    fun `SlottedMeals uniqueChatInteractions deduplicates interactions across multiple meals in the same slot`() {
        val interactionShared = MealChatInteraction("chat_shared", "Shared input", "Opening", 1000L)
        val interactionUnique = MealChatInteraction("chat_unique", "Unique input", "Opening", 2000L)

        val meal1 = Meal(
            clientId = "meal_1",
            timestampEpochMillis = 1000L,
            rawInput = "Meal 1",
            openingText = "Opening 1",
            items = emptyList(),
            totals = MacroNutrients.ZERO,
            coachTip = "Tip 1",
            chatInteractions = listOf(interactionShared)
        )

        val meal2 = Meal(
            clientId = "meal_2",
            timestampEpochMillis = 2000L,
            rawInput = "Meal 2",
            openingText = "Opening 2",
            items = emptyList(),
            totals = MacroNutrients.ZERO,
            coachTip = "Tip 2",
            chatInteractions = listOf(interactionShared, interactionUnique)
        )

        val slotted = SlottedMeals(
            slot = MealSlot.LUNCH,
            meals = listOf(meal1, meal2)
        )

        val interactions = slotted.uniqueChatInteractions
        assertEquals(2, interactions.size)
        assertEquals(listOf("chat_shared", "chat_unique"), interactions.map { it.id })
    }

    @Test
    fun `MealLoggerImpl loggedMealDates emits LocalDate when ParseAndLogMealUseCase or AddWaterGlassUseCase succeeds`() = runTest {
        val fakeRepo = FakeMealRepository(testTimeZone)
        val fakeParser = FakeTestMealParser()
        val nowMillis = LocalDateTime(2026, 11, 9, 14, 0, 0).toInstant(testTimeZone).toEpochMilliseconds()
        var idSeq = 0

        val parseAndLogMealUseCase = ParseAndLogMealUseCase(
            mealParser = fakeParser,
            mealRepository = fakeRepo,
            idGenerator = IdGenerator { "gen_${++idSeq}" },
            clockProvider = ClockProvider { nowMillis },
            timeZoneProvider = TimeZoneProvider { testTimeZone }
        )
        val addWaterGlassUseCase = AddWaterGlassUseCase(
            mealRepository = fakeRepo,
            idGenerator = IdGenerator { "gen_${++idSeq}" },
            clockProvider = ClockProvider { nowMillis },
            timeZoneProvider = TimeZoneProvider { testTimeZone }
        )
        val mealLogger = MealLoggerImpl(
            parseAndLogMealUseCase = parseAndLogMealUseCase,
            addWaterGlassUseCase = addWaterGlassUseCase,
            timeZoneProvider = TimeZoneProvider { testTimeZone }
        )

        mealLogger.loggedMealDates.test {
            val waterResult = mealLogger.addWaterGlass()
            assertTrue(waterResult.isSuccess)
            assertEquals(LocalDate(2026, 11, 9), awaitItem())

            fakeParser.nextResult = Result.success(
                ParsedMeal(
                    openingText = "Logged!",
                    items = listOf(
                        ParsedMealItem("Apple", "🍎", "1 unit", 150, MacroNutrients(80, 0.0, 20.0, 0.0, 0))
                    ),
                    totals = MacroNutrients(80, 0.0, 20.0, 0.0, 0),
                    coachTip = "Good fruit"
                )
            )
            val mealResult = mealLogger.logFromText("1 apple")
            assertTrue(mealResult.isSuccess)
            assertEquals(LocalDate(2026, 11, 9), awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun emptyMeal(clientId: String, timestampEpochMillis: Long): Meal = Meal(
        clientId = clientId,
        timestampEpochMillis = timestampEpochMillis,
        rawInput = "Meal $clientId",
        openingText = "Opening",
        items = emptyList(),
        totals = MacroNutrients(300, 20.0, 30.0, 10.0, HydrationConstants.WATER_GLASS_ML),
        coachTip = "Tip"
    )

    private class FakeTestMealParser : MealParser {
        var callCount: Int = 0
        var nextResult: Result<ParsedMeal> = Result.failure(
            AppException.UnknownException("Unconfigured")
        )

        override suspend fun parseMeal(rawText: String): Result<ParsedMeal> {
            callCount++
            return nextResult
        }

        override fun parseMealStream(rawText: String): Flow<ParseMealStreamEvent> {
            callCount++
            return nextResult.fold(
                onSuccess = { flowOf(ParseMealStreamEvent.Completed(it)) },
                onFailure = {
                    val appEx = it as? AppException ?: AppException.UnknownException(it.message ?: "Error", it)
                    flowOf(ParseMealStreamEvent.Failed(appEx))
                }
            )
        }
    }

    private class FakeMealRepository(
        private val timeZone: TimeZone
    ) : MealRepository {
        private val mealsState = MutableStateFlow<Map<String, Meal>>(emptyMap())
        var saveCallCount: Int = 0
        var appendCallCount: Int = 0
        var appendWaterCallCount: Int = 0

        override suspend fun getActiveMealForSlot(date: LocalDate, slot: MealSlot): Meal? {
            return mealsState.value.values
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
            appendCallCount++
            val existing = mealsState.value[clientId]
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
            mealsState.update { it + (clientId to updated) }
            return Result.success(updated)
        }

        override suspend fun appendMealWater(
            clientId: String,
            deltaWaterMl: Int,
            interaction: MealChatInteraction
        ): Result<Meal> {
            appendWaterCallCount++
            val existing = mealsState.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val updated = existing.copy(
                totals = existing.totals.copy(waterMl = existing.totals.waterMl + deltaWaterMl),
                rawInput = existing.rawInput + "\n" + interaction.rawInput,
                openingText = interaction.openingText,
                chatInteractions = existing.chatInteractions + interaction,
                syncStatus = SyncStatus.SYNCED
            )
            mealsState.update { it + (clientId to updated) }
            return Result.success(updated)
        }

        override fun observeDailyLog(date: LocalDate): Flow<DailyLog> =
            mealsState.map { map ->
                val dayMeals = map.values.filter {
                    LocalDateUtils.epochMillisToLocalDate(it.timestampEpochMillis, timeZone) == date
                }
                val totals = dayMeals.fold(MacroNutrients.ZERO) { acc, m -> acc + m.totals }
                DailyLog(date = date, meals = dayMeals, totals = totals)
            }

        override suspend fun refresh(date: LocalDate): Result<Unit> = Result.success(Unit)

        override suspend fun saveOptimisticMeal(meal: Meal): Result<Meal> {
            saveCallCount++
            val saved = meal.copy(syncStatus = SyncStatus.SYNCED, serverId = "srv_${meal.clientId}")
            mealsState.update { it + (saved.clientId to saved) }
            return Result.success(saved)
        }

        override suspend fun updateMealPortions(
            clientId: String,
            updatedItems: List<MealItem>,
            updatedTotals: MacroNutrients
        ): Result<Meal> {
            val existing = mealsState.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val updated = existing.copy(
                items = updatedItems,
                totals = updatedTotals,
                source = MealSource.MANUAL_EDITED
            )
            mealsState.update { it + (clientId to updated) }
            return Result.success(updated)
        }

        override suspend fun deleteMeal(clientId: String): Result<Unit> {
            mealsState.update { it - clientId }
            return Result.success(Unit)
        }

        override suspend fun updateMealNote(clientId: String, note: String?): Result<Meal> {
            val existing = mealsState.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val updated = existing.copy(note = note, source = MealSource.MANUAL_EDITED)
            mealsState.update { it + (clientId to updated) }
            return Result.success(updated)
        }

        override suspend fun syncPendingMeal(clientId: String): Result<Meal> {
            val existing = mealsState.value[clientId]
                ?: return Result.failure(AppException.ValidationException("Not found"))
            val synced = existing.copy(syncStatus = SyncStatus.SYNCED)
            mealsState.update { it + (clientId to synced) }
            return Result.success(synced)
        }

        override suspend fun getMealByClientId(clientId: String): Meal? = mealsState.value[clientId]

        override suspend fun clearLocalMeals() {
            mealsState.value = emptyMap()
        }
    }
}
