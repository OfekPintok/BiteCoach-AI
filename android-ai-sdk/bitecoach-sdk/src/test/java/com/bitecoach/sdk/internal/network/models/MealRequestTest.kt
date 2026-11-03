package com.bitecoach.sdk.internal.network.models

import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MacroNutrients
import com.bitecoach.sdk.api.models.MealItem
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MealRequestTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun testParseMealRequestSerialization() {
        val request = ParseMealRequest(rawInputText = "2 scrambled eggs and 1 slice of toast")
        val jsonString = json.encodeToString(request)

        assertEquals("""{"raw_input_text":"2 scrambled eggs and 1 slice of toast"}""", jsonString)
    }

    @Test
    fun testParseMealRequestDeserialization() {
        val jsonInput = """{"raw_input_text":"grilled chicken salad"}"""
        val request = json.decodeFromString<ParseMealRequest>(jsonInput)

        assertEquals("grilled chicken salad", request.rawInputText)
    }

    private fun dto(
        name: String = "chicken",
        emoji: String = "🍗",
        portionDescription: String = "150g",
        grams: Int = 150,
        calories: Int = 435,
        protein: Double = 35.0,
        carbs: Double = 40.0,
        fat: Double = 15.0,
        water: Int = 300
    ) = ParseMealItemDto(
        name = name,
        emoji = emoji,
        portionDescription = portionDescription,
        grams = grams,
        calories = calories,
        protein = protein,
        carbs = carbs,
        fat = fat,
        water = water
    )

    @Test
    fun testParseMealResponseDeserializationWithFullV2Schema() {
        val jsonInput = """
            {
              "opening_text": "Got it! Crisp and delicious.",
              "items": [
                {
                  "name": "Honeycrisp Apple",
                  "emoji": "🍎",
                  "qty": "2 medium (~360g)",
                  "grams": 360,
                  "cal": 190,
                  "pro": 0.8,
                  "carb": 50.0,
                  "fat": 0.4,
                  "water": 0
                }
              ],
              "coach_tip": "Great fiber boost for the afternoon!"
            }
        """.trimIndent()
        val response = json.decodeFromString<ParseMealResponse>(jsonInput)

        assertEquals("Got it! Crisp and delicious.", response.openingText)
        assertEquals("Great fiber boost for the afternoon!", response.coachTip)
        assertEquals(1, response.items.size)
        assertEquals(
            ParseMealItemDto(
                name = "Honeycrisp Apple",
                emoji = "🍎",
                portionDescription = "2 medium (~360g)",
                grams = 360,
                calories = 190,
                protein = 0.8,
                carbs = 50.0,
                fat = 0.4,
                water = 0
            ),
            response.items[0]
        )
    }

    @Test
    fun testToPublicModelSuccessMapsAllFieldsAndTotals() {
        // protein*4 (140) + carbs*4 (160) + fat*9 (135) = 435 cals. Deviation = 0.
        val mealData = ParseMealResponse(
            openingText = "Logged your lunch!",
            items = listOf(dto()),
            coachTip = "Solid protein intake."
        ).toPublicModel()

        assertEquals("Logged your lunch!", mealData.openingText)
        assertEquals("Solid protein intake.", mealData.coachTip)
        assertEquals(
            listOf(MealItem("chicken", "🍗", "150g", 150, 435, 35.0, 40.0, 15.0, 300)),
            mealData.items
        )
        assertEquals(
            MacroNutrients(
                calories = 435,
                protein = 35.0,
                carbs = 40.0,
                fat = 15.0,
                water = 300
            ),
            mealData.totals
        )
    }

    @Test
    fun testToPublicModelTotalsAreSumOfItemsRoundedToOneDecimal() {
        val response = ParseMealResponse(
            openingText = "Afternoon snack",
            items = listOf(
                dto(
                    name = "Honeycrisp Apple",
                    emoji = "🍎",
                    portionDescription = "2 medium (~360g)",
                    grams = 360,
                    calories = 190,
                    protein = 0.8,
                    carbs = 50.0,
                    fat = 0.4,
                    water = 0
                ),
                dto(
                    name = "Fresh Drip Coffee",
                    emoji = "☕",
                    portionDescription = "1 cup (240ml)",
                    grams = 240,
                    calories = 5,
                    protein = 0.3,
                    carbs = 0.0,
                    fat = 0.0,
                    water = 240
                )
            ),
            coachTip = "Hydrating!"
        )

        val mealData = response.toPublicModel()

        assertEquals(2, mealData.items.size)
        assertEquals(195, mealData.totals.calories)
        assertEquals(1.1, mealData.totals.protein, 0.0)
        assertEquals(50.0, mealData.totals.carbs, 0.0)
        assertEquals(0.4, mealData.totals.fat, 0.0)
        assertEquals(240, mealData.totals.water)
    }

    @Test
    fun testToPublicModelDefaultsBlankEmojiToPlateEmoji() {
        val mealData = ParseMealResponse(
            items = listOf(dto(emoji = "   "))
        ).toPublicModel()

        assertEquals("🍽️", mealData.items.first().emoji)
    }

    @Test
    fun testToPublicModelTrimsOpeningTextAndCoachTip() {
        val mealData = ParseMealResponse(
            openingText = "  Nice choice!  ",
            items = listOf(dto()),
            coachTip = "  Keep it up! \n"
        ).toPublicModel()

        assertEquals("Nice choice!", mealData.openingText)
        assertEquals("Keep it up!", mealData.coachTip)
    }

    @Test
    fun testToPublicModelWithinAllowedDeviationWithDecimals() {
        // Calculated cals = 435.0. Allowed deviation = 87.0. Actual deviation = 15.0.
        val mealData = ParseMealResponse(items = listOf(dto(calories = 450, water = 0))).toPublicModel()
        assertEquals(450, mealData.totals.calories)
    }

    @Test
    fun testToPublicModelThrowsWhenItemsEmpty() {
        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(items = emptyList()).toPublicModel()
        }
        assertEquals("No nutritional value detected in the input", exception.message)
    }

    @Test
    fun testToPublicModelThrowsNegativeValueException() {
        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(
                items = listOf(dto(calories = 100, protein = -0.5, carbs = 20.0, fat = 5.0, water = 0))
            ).toPublicModel()
        }
        assertEquals("AI generated negative macro values", exception.message)
    }

    @Test
    fun testToPublicModelThrowsWhenMacroIsNaNOrInfinite() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(items = listOf(dto(protein = Double.NaN))).toPublicModel()
        }
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(items = listOf(dto(carbs = Double.POSITIVE_INFINITY))).toPublicModel()
        }
    }

    @Test
    fun testToPublicModelThrowsZeroNutritionalValueException() {
        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(
                items = listOf(dto(calories = 0, protein = 0.0, carbs = 0.0, fat = 0.0, water = 0))
            ).toPublicModel()
        }
        assertEquals("No nutritional value detected in the input", exception.message)
    }

    @Test
    fun testToPublicModelAllowsWaterOnlyItemWithZeroCaloriesAndMacros() {
        val mealData = ParseMealResponse(
            items = listOf(
                dto(
                    name = "Water",
                    emoji = "💧",
                    portionDescription = "1 glass (250ml)",
                    grams = 250,
                    calories = 0,
                    protein = 0.0,
                    carbs = 0.0,
                    fat = 0.0,
                    water = 250
                )
            )
        ).toPublicModel()

        assertEquals(0, mealData.totals.calories)
        assertEquals(250, mealData.totals.water)
    }

    @Test
    fun testToPublicModelThrowsPhysicsViolationDeviationTooHigh() {
        // Calculated cals = 98. Allowed deviation = 19.6. Deviation = 402.
        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(
                items = listOf(dto(calories = 500, protein = 10.0, carbs = 10.0, fat = 2.0, water = 0))
            ).toPublicModel()
        }
        assertEquals(
            "Physics violation: Calories (500) deviate too much from calculated macros (98)",
            exception.message
        )
    }

    @Test
    fun testToPublicModelThrowsWhenNameBlank() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(items = listOf(dto(name = "  "))).toPublicModel()
        }
    }

    @Test
    fun testToPublicModelThrowsWhenQuantityBlank() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(items = listOf(dto(portionDescription = ""))).toPublicModel()
        }
    }

    @Test
    fun testToPublicModelThrowsWhenGramsNotPositive() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(items = listOf(dto(grams = 0))).toPublicModel()
        }
    }

    @Test
    fun testToPublicModelFailsWhenAnySingleItemInvalid() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(items = listOf(dto(), dto(calories = -1))).toPublicModel()
        }
    }
}
