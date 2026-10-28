package com.bitecoach.sdk.internal

import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.internal.config.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.di.DiContainer
import com.bitecoach.sdk.internal.network.api.AiProxyApi
import com.bitecoach.sdk.internal.network.models.ParseMealResponse
import com.bitecoach.sdk.api.models.MealData
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BiteCoachSdkClientImplTest {

    private val config = mockk<BiteCoachSdkConfig>(relaxed = true)
    private val aiProxyApi = mockk<AiProxyApi>()
    private val diContainer = mockk<DiContainer>()

    private lateinit var client: BiteCoachSdkClientImpl

    @Before
    fun setUp() {
        every { diContainer.aiProxyApi } returns aiProxyApi
        client = BiteCoachSdkClientImpl(config = config, diContainer = diContainer)
    }

    @Test
    fun parseMealReturnsSuccessWhenApiCallSucceeds() = runTest {
        val mockResponse = ParseMealResponse(
            calories = 435,
            protein = 35,
            carbs = 40,
            fat = 15,
            water = 250
        )
        every { aiProxyApi.parseMeal("chicken and rice") } returns mockResponse

        val result = client.parseMeal("chicken and rice")

        assertTrue(result.isSuccess)
        val mealData = result.getOrNull()
        assertEquals(MealData(calories = 435, protein = 35, carbs = 40, fat = 15, water = 250), mealData)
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
            calories = -50,
            protein = 10,
            carbs = 10,
            fat = 2,
            water = 0
        )
        every { aiProxyApi.parseMeal("invalid input") } returns invalidResponse

        val result = client.parseMeal("invalid input")

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is BiteCoachException.HallucinationException)
        assertEquals("AI generated negative macro values", exception?.message)
    }
}
