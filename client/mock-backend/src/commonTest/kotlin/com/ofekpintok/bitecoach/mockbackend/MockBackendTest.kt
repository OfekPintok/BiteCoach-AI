package com.ofekpintok.bitecoach.mockbackend

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.core.network.SessionTokenProvider
import com.ofekpintok.bitecoach.core.network.safeApiCall
import com.ofekpintok.bitecoach.mockbackend.MockBackendRouter.Companion.respondJson
import io.ktor.client.request.get
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MockBackendTest {

    @Serializable
    private data class HealthDto(val status: String)

    @Test
    fun `unknown route returns 404 NetworkException`() = runTest {
        val router = MockBackendRouter()
        val client = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "dev-token" }
        )

        val result = safeApiCall<HealthDto> { client.get("non-existent-route") }

        val err = assertIs<AppException.NetworkException>(result.exceptionOrNull())
        assertEquals(404, err.httpCode)
    }

    @Test
    fun `registered route returns 200 payload and chaos failure rate is respected`() = runTest {
        val router = MockBackendRouter()
        router.register(HttpMethod.Get, "/health") {
            respondJson("""{"status":"ok"}""", HttpStatusCode.OK)
        }
        val client = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "dev-token" }
        )

        val okResult = safeApiCall<HealthDto> { client.get("health") }
        assertEquals(HealthDto("ok"), okResult.getOrThrow())

        router.updateChaos(ChaosConfig(failureRate = 1.0, randomSeed = 99L))
        val failResult = safeApiCall<HealthDto> { client.get("health") }
        val serverErr = assertIs<AppException.ServerException>(failResult.exceptionOrNull())
        assertEquals(500, serverErr.httpCode)
    }

    @Test
    fun `FakeMealParser returns deterministic fixtures and maps hallucination trigger`() = runTest {
        val parser = FakeMealParser()

        val appleResult = parser.parseMeal("2 medium apples")
        assertTrue(appleResult.isSuccess)
        val apple = appleResult.getOrThrow()
        assertEquals(190, apple.totals.calories)
        assertEquals("🍎", apple.items.first().emoji)

        val hallucinationResult = parser.parseMeal("please hallucinate macros")
        assertIs<AppException.HallucinationException>(hallucinationResult.exceptionOrNull())
    }
}
