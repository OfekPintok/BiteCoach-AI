package com.bitecoach.sdk.internal

import com.bitecoach.sdk.api.events.ParseMealEvent
import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MacroNutrients
import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.api.models.MealItem
import com.bitecoach.sdk.internal.cache.MealCacheRepository
import com.bitecoach.sdk.internal.cache.NoOpMealCacheRepository
import com.bitecoach.sdk.internal.config.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.di.DiContainer
import com.bitecoach.sdk.internal.network.api.AiProxyApi
import com.bitecoach.sdk.internal.network.models.ParseMealItemDto
import com.bitecoach.sdk.internal.network.models.ParseMealResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BiteCoachSdkClientImplTest {

    private val config = mockk<BiteCoachSdkConfig>(relaxed = true)
    private val aiProxyApi = mockk<AiProxyApi>()
    private val mealCacheRepository = mockk<MealCacheRepository>(relaxed = true)
    private val diContainer = mockk<DiContainer>()

    private lateinit var client: BiteCoachSdkClientImpl

    private val expectedMealData = MealData(
        openingText = "Got it! Here is your lunch breakdown:",
        items = listOf(MealItem("chicken and rice", "🍗", "1 plate", 300, 435, 35.0, 40.0, 15.0, 250)),
        totals = MacroNutrients(
            calories = 435,
            protein = 35.0,
            carbs = 40.0,
            fat = 15.0,
            water = 250
        ),
        coachTip = "Balanced carbs and protein!"
    )

    private val validResponse = ParseMealResponse(
        openingText = "Got it! Here is your lunch breakdown:",
        items = listOf(ParseMealItemDto("chicken and rice", "🍗", "1 plate", 300, 435, 35.0, 40.0, 15.0, 250)),
        coachTip = "Balanced carbs and protein!"
    )

    @Before
    fun setUp() {
        every { diContainer.aiProxyApi } returns aiProxyApi
        every { diContainer.mealCacheRepository } returns mealCacheRepository
        coEvery { mealCacheRepository.get(any()) } returns null
        client = BiteCoachSdkClientImpl(config = config, diContainer = diContainer)
    }

    @Test
    fun parseMealReturnsSuccessWhenApiCallSucceeds() = runTest {
        every { aiProxyApi.parseMeal("chicken and rice") } returns validResponse

        val result = client.parseMeal("chicken and rice")

        assertTrue(result.isSuccess)
        assertEquals(expectedMealData, result.getOrNull())
        verify(exactly = 1) { aiProxyApi.parseMeal("chicken and rice") }
    }

    @Test
    fun parseMealReturnsFailureWhenApiExceptionOccurs() = runTest {
        val networkException = RuntimeException("Network error: HTTP 500")
        every { aiProxyApi.parseMeal("chicken and rice") } throws networkException

        val result = client.parseMeal("chicken and rice")

        assertTrue(result.isFailure)
        assertEquals(networkException, result.exceptionOrNull())
        verify(exactly = 1) { aiProxyApi.parseMeal("chicken and rice") }
    }

    @Test
    fun parseMealReturnsFailureWhenHallucinationExceptionThrown() = runTest {
        val invalidResponse = ParseMealResponse(
            items = listOf(ParseMealItemDto("mystery", "❓", "1", 100, -50, 10.0, 10.0, 2.0, 0))
        )
        every { aiProxyApi.parseMeal("invalid input") } returns invalidResponse

        val result = client.parseMeal("invalid input")

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is BiteCoachException.HallucinationException)
        assertEquals("AI generated negative macro values", exception?.message)
    }

    @Test
    fun parseMealReturnsCachedDataWithoutCallingNetworkOnCacheHit() = runTest {
        coEvery { mealCacheRepository.get("chicken and rice") } returns expectedMealData

        val result = client.parseMeal("chicken and rice")

        assertTrue(result.isSuccess)
        assertEquals(expectedMealData, result.getOrNull())
        verify(exactly = 0) { aiProxyApi.parseMeal(any()) }
        coVerify(exactly = 0) { mealCacheRepository.put(any(), any()) }
    }

    @Test
    fun parseMealCallsNetworkAndStoresValidatedResultInCacheOnCacheMiss() = runTest {
        coEvery { mealCacheRepository.get("chicken and rice") } returns null
        every { aiProxyApi.parseMeal("chicken and rice") } returns validResponse

        val result = client.parseMeal("chicken and rice")

        assertTrue(result.isSuccess)
        assertEquals(expectedMealData, result.getOrNull())
        verify(exactly = 1) { aiProxyApi.parseMeal("chicken and rice") }
        coVerify(exactly = 1) { mealCacheRepository.put("chicken and rice", expectedMealData) }
    }

    @Test
    fun parseMealDoesNotStoreInCacheWhenNetworkThrowsException() = runTest {
        coEvery { mealCacheRepository.get("chicken and rice") } returns null
        every { aiProxyApi.parseMeal("chicken and rice") } throws RuntimeException("HTTP 503")

        val result = client.parseMeal("chicken and rice")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { mealCacheRepository.put(any(), any()) }
    }

    @Test
    fun parseMealDoesNotStoreInCacheWhenHallucinationValidationFails() = runTest {
        val invalidResponse = ParseMealResponse(
            items = listOf(ParseMealItemDto("mystery", "❓", "1", 100, -50, 10.0, 10.0, 2.0, 0))
        )
        coEvery { mealCacheRepository.get("invalid input") } returns null
        every { aiProxyApi.parseMeal("invalid input") } returns invalidResponse

        val result = client.parseMeal("invalid input")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { mealCacheRepository.put(any(), any()) }
    }

    @Test
    fun parseMealStreamEmitsOnlyResultWithoutCallingNetworkOnCacheHit() = runTest {
        coEvery { mealCacheRepository.get("chicken and rice") } returns expectedMealData

        val events = client.parseMealStream("chicken and rice").toList()

        assertEquals(listOf(ParseMealEvent.Result(expectedMealData)), events)
        verify(exactly = 0) { aiProxyApi.fetchMealStream(any()) }
        coVerify(exactly = 0) { mealCacheRepository.put(any(), any()) }
    }

    @Test
    fun parseMealStreamForwardsNetworkEventsAndCachesResultOnCacheMiss() = runTest {
        coEvery { mealCacheRepository.get("chicken and rice") } returns null
        every { aiProxyApi.fetchMealStream("chicken and rice") } returns flowOf(
            AiProxyApi.RawStreamEvent.Status("Initiating connection..."),
            AiProxyApi.RawStreamEvent.Completed(validResponse)
        )

        val events = client.parseMealStream("chicken and rice").toList()

        assertEquals(
            listOf(
                ParseMealEvent.StatusUpdate("Initiating connection..."),
                ParseMealEvent.Result(expectedMealData)
            ),
            events
        )
        coVerify(exactly = 1) { mealCacheRepository.put("chicken and rice", expectedMealData) }
    }

    @Test
    fun parseMealStreamDoesNotStoreInCacheWhenStreamFailsOrHallucinates() = runTest {
        val invalidResponse = ParseMealResponse(
            items = listOf(ParseMealItemDto("mystery", "❓", "1", 100, -50, 10.0, 10.0, 2.0, 0))
        )
        coEvery { mealCacheRepository.get("invalid input") } returns null
        every { aiProxyApi.fetchMealStream("invalid input") } returns flow {
            emit(AiProxyApi.RawStreamEvent.Status("Connected"))
            emit(AiProxyApi.RawStreamEvent.Completed(invalidResponse))
        }

        val events = client.parseMealStream("invalid input").toList()

        assertEquals(2, events.size)
        assertTrue(events[0] is ParseMealEvent.StatusUpdate)
        assertTrue(events[1] is ParseMealEvent.Error)
        coVerify(exactly = 0) { mealCacheRepository.put(any(), any()) }
    }

    @Test
    fun diContainerProvidesNoOpRepositoryWhenEnableLocalCacheIsFalse() {
        val disabledConfig = BiteCoachSdkConfig(
            apiKey = "test-key",
            applicationContext = mockk(relaxed = true),
            enableLocalCache = false,
            timeoutSeconds = 30
        )
        val realContainer = DiContainer(disabledConfig)

        assertSame(NoOpMealCacheRepository, realContainer.mealCacheRepository)
    }
}
