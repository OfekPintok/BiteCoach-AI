package com.bitecoach.sdk.internal.network.models

import com.bitecoach.sdk.api.models.BiteCoachException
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
        quantity: String = "150g",
        grams: Int = 150,
        calories: Int = 435,
        protein: Int = 35,
        carbs: Int = 40,
        fat: Int = 15,
        water: Int = 300
    ) = ParseMealItemDto(name, quantity, grams, calories, protein, carbs, fat, water)

    @Test
    fun testParseMealResponseDeserialization() {
        val jsonInput = """{"items":[{"name":"rice","qty":"1 cup","grams":158,"cal":205,"pro":4,"carb":45,"fat":0,"water":0}]}"""
        val response = json.decodeFromString<ParseMealResponse>(jsonInput)

        assertEquals(1, response.items.size)
        assertEquals(ParseMealItemDto("rice", "1 cup", 158, 205, 4, 45, 0, 0), response.items[0])
    }

    @Test
    fun testToPublicModelSuccess() {
        // protein*4 (140) + carbs*4 (160) + fat*9 (135) = 435 cals. Deviation = 0.
        val mealData = ParseMealResponse(listOf(dto())).toPublicModel()

        assertEquals(listOf(MealItem("chicken", "150g", 150, 435, 35, 40, 15, 300)), mealData.items)
        assertEquals(435, mealData.calories)
        assertEquals(35, mealData.protein)
        assertEquals(40, mealData.carbs)
        assertEquals(15, mealData.fat)
        assertEquals(300, mealData.water)
    }

    @Test
    fun testToPublicModelTotalsAreSumOfItems() {
        val response = ParseMealResponse(
            listOf(
                dto(name = "rice", calories = 205, protein = 4, carbs = 45, fat = 1, water = 10),
                dto(name = "chicken", calories = 248, protein = 46, carbs = 0, fat = 7, water = 20)
            )
        )

        val mealData = response.toPublicModel()

        assertEquals(2, mealData.items.size)
        assertEquals(453, mealData.calories)
        assertEquals(50, mealData.protein)
        assertEquals(45, mealData.carbs)
        assertEquals(8, mealData.fat)
        assertEquals(30, mealData.water)
    }

    @Test
    fun testToPublicModelWithinAllowedDeviation() {
        // Calculated cals = 435. Allowed deviation = 87. Actual deviation = 15.
        val mealData = ParseMealResponse(listOf(dto(calories = 450, water = 0))).toPublicModel()
        assertEquals(450, mealData.calories)
    }

    @Test
    fun testToPublicModelThrowsWhenItemsEmpty() {
        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(emptyList()).toPublicModel()
        }
        assertEquals("No nutritional value detected in the input", exception.message)
    }

    @Test
    fun testToPublicModelThrowsNegativeValueException() {
        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(listOf(dto(calories = -50, protein = 20, carbs = 20, fat = 5, water = 0))).toPublicModel()
        }
        assertEquals("AI generated negative macro values", exception.message)
    }

    @Test
    fun testToPublicModelThrowsZeroNutritionalValueException() {
        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(listOf(dto(calories = 0, protein = 0, carbs = 0, fat = 0, water = 0))).toPublicModel()
        }
        assertEquals("No nutritional value detected in the input", exception.message)
    }

    @Test
    fun testToPublicModelThrowsPhysicsViolationDeviationTooHigh() {
        // Calculated cals = 98. Allowed deviation = 19. Deviation = 402.
        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(listOf(dto(calories = 500, protein = 10, carbs = 10, fat = 2, water = 0))).toPublicModel()
        }
        assertEquals(
            "Physics violation: Calories (500) deviate too much from calculated macros (98)",
            exception.message
        )
    }

    @Test
    fun testToPublicModelThrowsWhenNameBlank() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(listOf(dto(name = "  "))).toPublicModel()
        }
    }

    @Test
    fun testToPublicModelThrowsWhenQuantityBlank() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(listOf(dto(quantity = ""))).toPublicModel()
        }
    }

    @Test
    fun testToPublicModelThrowsWhenGramsNotPositive() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(listOf(dto(grams = 0))).toPublicModel()
        }
    }

    @Test
    fun testToPublicModelFailsWhenAnySingleItemInvalid() {
        assertThrows(BiteCoachException.HallucinationException::class.java) {
            ParseMealResponse(listOf(dto(), dto(calories = -1))).toPublicModel()
        }
    }
}
