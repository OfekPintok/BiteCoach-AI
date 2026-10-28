package com.bitecoach.sdk.internal.network.models

import com.bitecoach.sdk.api.models.BiteCoachException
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

    @Test
    fun testParseMealResponseDeserialization() {
        val jsonInput = """{"cal":450,"pro":35,"carb":40,"fat":15,"water":250}"""
        val response = json.decodeFromString<ParseMealResponse>(jsonInput)

        assertEquals(450, response.calories)
        assertEquals(35, response.protein)
        assertEquals(40, response.carbs)
        assertEquals(15, response.fat)
        assertEquals(250, response.water)
    }

    @Test
    fun testToPublicModelSuccess() {
        // protein*4 (140) + carbs*4 (160) + fat*9 (135) = 435 cals.
        // Calorie input = 435. Deviation = 0.
        val response = ParseMealResponse(
            calories = 435,
            protein = 35,
            carbs = 40,
            fat = 15,
            water = 300
        )

        val mealData = response.toPublicModel()

        assertEquals(435, mealData.calories)
        assertEquals(35, mealData.protein)
        assertEquals(40, mealData.carbs)
        assertEquals(15, mealData.fat)
        assertEquals(300, mealData.water)
    }

    @Test
    fun testToPublicModelWithinAllowedDeviation() {
        // Calculated cals = 35*4 + 40*4 + 15*9 = 435.
        // Allowed deviation = 20% of 435 = 87.
        // Actual calories = 450 (deviation = 15 <= 87).
        val response = ParseMealResponse(
            calories = 450,
            protein = 35,
            carbs = 40,
            fat = 15,
            water = 0
        )

        val mealData = response.toPublicModel()
        assertEquals(450, mealData.calories)
    }

    @Test
    fun testToPublicModelThrowsNegativeValueException() {
        val response = ParseMealResponse(
            calories = -50,
            protein = 20,
            carbs = 20,
            fat = 5,
            water = 0
        )

        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            response.toPublicModel()
        }
        assertEquals("AI generated negative macro values", exception.message)
    }

    @Test
    fun testToPublicModelThrowsZeroNutritionalValueException() {
        val response = ParseMealResponse(
            calories = 0,
            protein = 0,
            carbs = 0,
            fat = 0,
            water = 0
        )

        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            response.toPublicModel()
        }
        assertEquals("No nutritional value detected in the input", exception.message)
    }

    @Test
    fun testToPublicModelThrowsPhysicsViolationDeviationTooHigh() {
        // Calculated cals = 10*4 + 10*4 + 2*9 = 98.
        // Allowed deviation = maxOf(15, 19) = 19.
        // Input calories = 500 (deviation = 402 > 19).
        val response = ParseMealResponse(
            calories = 500,
            protein = 10,
            carbs = 10,
            fat = 2,
            water = 0
        )

        val exception = assertThrows(BiteCoachException.HallucinationException::class.java) {
            response.toPublicModel()
        }
        assertEquals(
            "Physics violation: Calories (500) deviate too much from calculated macros (98)",
            exception.message
        )
    }
}
