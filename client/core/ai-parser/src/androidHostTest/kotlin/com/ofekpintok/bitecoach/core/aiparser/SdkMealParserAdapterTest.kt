package com.ofekpintok.bitecoach.core.aiparser

import com.bitecoach.sdk.BiteCoachSdkClient
import com.bitecoach.sdk.api.events.ParseMealEvent
import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.api.models.MealItem
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SdkMealParserAdapterTest {

    private val sampleSdkMealData = MealData(
        openingText = "Great snack choice! 🍎",
        items = listOf(
            MealItem(
                name = "Apple",
                emoji = "🍎",
                portionDescription = "2 medium",
                grams = 360,
                calories = 190,
                protein = 1.1,
                carbs = 50.0,
                fat = 0.4,
                water = 0
            )
        ),
        totals = com.bitecoach.sdk.api.models.MacroNutrients(
            calories = 190,
            protein = 1.1,
            carbs = 50.0,
            fat = 0.4,
            water = 0
        ),
        coachTip = "Apples are rich in soluble fiber."
    )

    @Test
    fun `parseMeal maps SDK MealData to ParsedMeal on success`() = runTest {
        val fakeClient = object : BiteCoachSdkClient {
            override suspend fun parseMeal(text: String): Result<MealData> = Result.success(sampleSdkMealData)
            override fun parseMealStream(text: String): Flow<ParseMealEvent> = flowOf()
        }
        val adapter = SdkMealParserAdapter(fakeClient)

        val result = adapter.parseMeal("2 medium apples")

        val parsed = result.getOrThrow()
        assertEquals("Great snack choice! 🍎", parsed.openingText)
        assertEquals("Apples are rich in soluble fiber.", parsed.coachTip)
        assertEquals(1, parsed.items.size)
        assertEquals(
            ParsedMealItem(
                name = "Apple",
                emoji = "🍎",
                portionDescription = "2 medium",
                grams = 360,
                macros = MacroNutrients(190, 1.1, 50.0, 0.4, 0)
            ),
            parsed.items.first()
        )
    }

    @Test
    fun `parseMeal maps HallucinationException NetworkException and ParsingException to AppException`() = runTest {
        val hallucinationClient = object : BiteCoachSdkClient {
            override suspend fun parseMeal(text: String): Result<MealData> =
                Result.failure(BiteCoachException.HallucinationException("Physics mismatch"))
            override fun parseMealStream(text: String): Flow<ParseMealEvent> = flowOf()
        }
        val networkClient = object : BiteCoachSdkClient {
            override suspend fun parseMeal(text: String): Result<MealData> =
                Result.failure(BiteCoachException.NetworkException(httpCode = 504, message = "Timeout"))
            override fun parseMealStream(text: String): Flow<ParseMealEvent> = flowOf()
        }
        val parsingClient = object : BiteCoachSdkClient {
            override suspend fun parseMeal(text: String): Result<MealData> =
                Result.failure(BiteCoachException.ParsingException(IllegalArgumentException("Bad JSON")))
            override fun parseMealStream(text: String): Flow<ParseMealEvent> = flowOf()
        }

        assertIs<AppException.HallucinationException>(
            SdkMealParserAdapter(hallucinationClient).parseMeal("x").exceptionOrNull()
        )
        val netErr = assertIs<AppException.NetworkException>(
            SdkMealParserAdapter(networkClient).parseMeal("x").exceptionOrNull()
        )
        assertEquals(504, netErr.httpCode)
        assertIs<AppException.ParsingException>(
            SdkMealParserAdapter(parsingClient).parseMeal("x").exceptionOrNull()
        )
    }

    @Test
    fun `parseMealStream maps StatusUpdate Result and Error events`() = runTest {
        val fakeClient = object : BiteCoachSdkClient {
            override suspend fun parseMeal(text: String): Result<MealData> = Result.success(sampleSdkMealData)
            override fun parseMealStream(text: String): Flow<ParseMealEvent> = flowOf(
                ParseMealEvent.StatusUpdate("Analyzing meal..."),
                ParseMealEvent.Result(sampleSdkMealData),
                ParseMealEvent.Error(BiteCoachException.HallucinationException("Invalid macros"))
            )
        }
        val adapter = SdkMealParserAdapter(fakeClient)

        val events = adapter.parseMealStream("2 apples").toList()

        assertEquals(3, events.size)
        assertEquals(ParseMealStreamEvent.Status("Analyzing meal..."), events[0])
        val completed = assertIs<ParseMealStreamEvent.Completed>(events[1])
        assertEquals("Apple", completed.meal.items.first().name)
        val failed = assertIs<ParseMealStreamEvent.Failed>(events[2])
        assertIs<AppException.HallucinationException>(failed.exception)
    }
}
