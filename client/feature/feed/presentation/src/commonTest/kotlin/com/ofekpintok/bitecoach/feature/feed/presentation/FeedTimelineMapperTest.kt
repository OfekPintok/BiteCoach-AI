package com.ofekpintok.bitecoach.feature.feed.presentation

import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.domain.Meal
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.MealSource
import com.ofekpintok.bitecoach.feature.feed.domain.SlottedMeals
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FeedTimelineMapperTest {

    private val timeZone = TimeZone.UTC

    private fun createMeal(
        clientId: String,
        timestampEpochMillis: Long,
        rawInput: String,
        items: List<MealItem>,
        coachTip: String = "Test tip",
        note: String? = null
    ): Meal {
        val totals = items.fold(MacroNutrients.ZERO) { acc, item -> acc + item.macros }
        return Meal(
            clientId = clientId,
            serverId = null,
            timestampEpochMillis = timestampEpochMillis,
            rawInput = rawInput,
            openingText = "Logged: $rawInput",
            items = items,
            totals = totals,
            coachTip = coachTip,
            note = note,
            source = MealSource.AI,
            syncStatus = SyncStatus.SYNCED
        )
    }

    private fun foodItem(id: String, name: String, calories: Int, waterMl: Int = 0): MealItem =
        MealItem(
            id = id,
            name = name,
            emoji = if (waterMl > 0 && calories == 0) "💧" else "🍕",
            portionDescription = "1 portion",
            grams = 100,
            macros = MacroNutrients(
                calories = calories,
                proteinGrams = 10.0,
                carbsGrams = 20.0,
                fatGrams = 5.0,
                waterMl = waterMl
            )
        )

    private fun waterItem(id: String, name: String = "Glass of Water", volumeMl: Int = 250): MealItem =
        MealItem(
            id = id,
            name = name,
            emoji = "💧",
            portionDescription = "1 glass ($volumeMl ml)",
            grams = volumeMl,
            macros = MacroNutrients(
                calories = 0,
                proteinGrams = 0.0,
                carbsGrams = 0.0,
                fatGrams = 0.0,
                waterMl = volumeMl
            )
        )

    @Test
    fun `single meal in slot maps to user message, opening, and single anchored unified meal card`() {
        val pizza = foodItem("item_1", "Pizza", 600)
        val meal = createMeal(
            clientId = "m1",
            timestampEpochMillis = 1715000000000L,
            rawInput = "i ate pizza",
            items = listOf(pizza)
        )
        val slotted = listOf(SlottedMeals(slot = MealSlot.LUNCH, meals = listOf(meal)))

        val timeline = FeedTimelineMapper.map(
            slottedMeals = slotted,
            calorieGoal = 2000,
            totalDailyCalories = 600,
            isToday = true,
            isReadOnly = false,
            timeZone = timeZone
        )

        assertEquals(5, timeline.size)
        assertIs<FeedItemUi.SlotHeader>(timeline[0])
        assertIs<FeedItemUi.UserMessage>(timeline[1])
        assertIs<FeedItemUi.AiOpening>(timeline[2])
        assertIs<FeedItemUi.UnifiedMealCard>(timeline[3])
        val card = timeline[3] as FeedItemUi.UnifiedMealCard
        assertEquals(1, card.items.size)
        assertEquals("Pizza", card.items[0].name)
        assertEquals(600, card.totals.calories)
        assertIs<FeedItemUi.CoachTip>(timeline[4])
    }

    @Test
    fun `multiple meals in same slot stack chat bubbles chronologically and emit single anchored unified meal card`() {
        val pizza = foodItem("item_pizza", "Pizza", 600)
        val salad = foodItem("item_salad", "Salad", 150)

        val meal1 = createMeal("m1", 1715000000000L, "i ate pizza", listOf(pizza), coachTip = "Tip 1")
        val meal2 = createMeal("m2", 1715003600000L, "i ate salad", listOf(salad), coachTip = "Tip 2")

        val slotted = listOf(SlottedMeals(slot = MealSlot.LUNCH, meals = listOf(meal1, meal2)))

        val timeline = FeedTimelineMapper.map(
            slottedMeals = slotted,
            calorieGoal = 2000,
            totalDailyCalories = 750,
            isToday = true,
            isReadOnly = false,
            timeZone = timeZone
        )

        // Expected order:
        // [SlotHeader, UserMessage(m1), AiOpening(m1), UserMessage(m2), AiOpening(m2),
        //  UnifiedMealCard(items = [pizza, salad], totals = 750 kcal), CoachTip(Tip 2)]
        assertEquals(7, timeline.size)
        assertIs<FeedItemUi.SlotHeader>(timeline[0])
        assertIs<FeedItemUi.UserMessage>(timeline[1])
        assertEquals("i ate pizza", (timeline[1] as FeedItemUi.UserMessage).text)
        assertIs<FeedItemUi.AiOpening>(timeline[2])

        assertIs<FeedItemUi.UserMessage>(timeline[3])
        assertEquals("i ate salad", (timeline[3] as FeedItemUi.UserMessage).text)
        assertIs<FeedItemUi.AiOpening>(timeline[4])

        // Only ONE UnifiedMealCard for the entire Lunch slot!
        assertIs<FeedItemUi.UnifiedMealCard>(timeline[5])
        val unifiedCard = timeline[5] as FeedItemUi.UnifiedMealCard
        assertEquals(750, unifiedCard.totals.calories)
        assertEquals(MealSlot.LUNCH, unifiedCard.slot)
        assertEquals(2, unifiedCard.items.size)
        assertEquals("Pizza", unifiedCard.items[0].name)
        assertEquals("Salad", unifiedCard.items[1].name)

        assertIs<FeedItemUi.CoachTip>(timeline[6])
        assertEquals("Tip 2", (timeline[6] as FeedItemUi.CoachTip).tip)

        // Verify there is no duplicate unified card or standalone food cards
        assertEquals(1, timeline.filterIsInstance<FeedItemUi.UnifiedMealCard>().size)
        assertEquals(1, timeline.filterIsInstance<FeedItemUi.CoachTip>().size)
    }

    @Test
    fun `meals in different slots keep separate slot headers and separate unified meal cards`() {
        val lunchMeal = createMeal("m_lunch", 1715000000000L, "lunch burger", listOf(foodItem("f1", "Burger", 500)))
        val dinnerMeal = createMeal("m_dinner", 1715030000000L, "dinner soup", listOf(foodItem("f2", "Soup", 300)))

        val slotted = listOf(
            SlottedMeals(slot = MealSlot.LUNCH, meals = listOf(lunchMeal)),
            SlottedMeals(slot = MealSlot.DINNER, meals = listOf(dinnerMeal))
        )

        val timeline = FeedTimelineMapper.map(
            slottedMeals = slotted,
            calorieGoal = 2000,
            totalDailyCalories = 800,
            isToday = true,
            isReadOnly = false,
            timeZone = timeZone
        )

        val cards = timeline.filterIsInstance<FeedItemUi.UnifiedMealCard>()
        assertEquals(2, cards.size)
        assertEquals(MealSlot.LUNCH, cards[0].slot)
        assertEquals(500, cards[0].totals.calories)
        assertEquals(MealSlot.DINNER, cards[1].slot)
        assertEquals(300, cards[1].totals.calories)
    }

    @Test
    fun `water in meal accumulates hydration into unified card totals`() {
        val pizza = foodItem("item_pizza", "Pizza", 600, waterMl = 0)
        val water = foodItem("item_water", "Glass of Water", calories = 0, waterMl = 250)

        val meal1 = createMeal("m1", 1715000000000L, "i ate pizza", listOf(pizza, water))

        val slotted = listOf(SlottedMeals(slot = MealSlot.LUNCH, meals = listOf(meal1)))

        val timeline = FeedTimelineMapper.map(
            slottedMeals = slotted,
            calorieGoal = 2000,
            totalDailyCalories = 600,
            isToday = true,
            isReadOnly = false,
            timeZone = timeZone,
            totalDayWaterMl = 250,
            waterGoalMl = 2000
        )

        val card = timeline.filterIsInstance<FeedItemUi.UnifiedMealCard>().single()
        assertEquals(600, card.totals.calories)
        assertEquals(250, card.totals.waterMl)
    }

    @Test
    fun `when in-flight parsing is active for active slot, previous unified card and tip are immediately hidden`() {
        val pizza = foodItem("item_pizza", "Pizza", 600)
        val meal1 = createMeal("m1", 1715000000000L, "i ate pizza", listOf(pizza), coachTip = "Pizza tip")
        val slotted = listOf(SlottedMeals(slot = MealSlot.LUNCH, meals = listOf(meal1)))

        val timeline = FeedTimelineMapper.map(
            slottedMeals = slotted,
            calorieGoal = 2000,
            totalDailyCalories = 600,
            isToday = true,
            isReadOnly = false,
            timeZone = timeZone,
            inFlightParse = InFlightParseState.Parsing("salad", "Analyzing meal..."),
            activeSlot = MealSlot.LUNCH
        )

        // Previous unified card and tip must be IMMEDIATELY HIDDEN!
        assertTrue(timeline.none { it is FeedItemUi.UnifiedMealCard })
        assertTrue(timeline.none { it is FeedItemUi.CoachTip })

        // The parsing shimmer item must be present
        val parsingItem = timeline.filterIsInstance<FeedItemUi.Parsing>().single()
        assertEquals("salad", parsingItem.rawInput)
        assertEquals("Analyzing meal...", parsingItem.statusMessage)
    }

    @Test
    fun `when in-flight parsing fails with error, previous unified card and tip are restored alongside ParseError`() {
        val pizza = foodItem("item_pizza", "Pizza", 600)
        val meal1 = createMeal("m1", 1715000000000L, "i ate pizza", listOf(pizza), coachTip = "Pizza tip")
        val slotted = listOf(SlottedMeals(slot = MealSlot.LUNCH, meals = listOf(meal1)))

        val timeline = FeedTimelineMapper.map(
            slottedMeals = slotted,
            calorieGoal = 2000,
            totalDailyCalories = 600,
            isToday = true,
            isReadOnly = false,
            timeZone = timeZone,
            inFlightParse = InFlightParseState.Error("mystery dish", "Parsing failed"),
            activeSlot = MealSlot.LUNCH
        )

        // Previous unified card and tip are RESTORED on failure!
        val card = timeline.filterIsInstance<FeedItemUi.UnifiedMealCard>().single()
        assertEquals(600, card.totals.calories)
        val tip = timeline.filterIsInstance<FeedItemUi.CoachTip>().single()
        assertEquals("Pizza tip", tip.tip)

        // ParseError is displayed
        val errorItem = timeline.filterIsInstance<FeedItemUi.ParseError>().single()
        assertEquals("mystery dish", errorItem.rawInput)
    }
}
