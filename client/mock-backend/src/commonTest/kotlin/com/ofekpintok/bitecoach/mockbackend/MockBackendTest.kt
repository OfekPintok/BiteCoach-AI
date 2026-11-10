package com.ofekpintok.bitecoach.mockbackend

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.core.network.SessionTokenProvider
import com.ofekpintok.bitecoach.core.network.safeApiCall
import com.ofekpintok.bitecoach.mockbackend.MockBackendRouter.Companion.respondJson
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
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

    @Test
    fun `stats endpoint correctly aggregates proteinGrams carbsGrams and fatGrams from meals`() = runTest {
        val router = MockBackendRouter(seedDefaultHistory = false)
        val client = io.ktor.client.HttpClient(router.createEngine())
        val nowMillis = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val today = kotlinx.datetime.Instant.fromEpochMilliseconds(nowMillis)
            .toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()).date.toString()

        val mealPayload = """
            {
              "clientId": "test_meal_1",
              "timestampEpochMillis": $nowMillis,
              "rawInput": "Chicken and rice",
              "openingText": "Logged chicken and rice",
              "items": [],
              "totals": {
                "calories": 550,
                "proteinGrams": 42.0,
                "carbsGrams": 60.0,
                "fatGrams": 12.0,
                "waterMl": 300
              },
              "coachTip": "Good protein"
            }
        """.trimIndent()

        client.post("meals") {
            setBody(mealPayload)
            contentType(ContentType.Application.Json)
        }

        val statsResponse = client.get("stats?range=7D")
        val statsBody = statsResponse.bodyAsText()
        val statsJson = Json.parseToJsonElement(statsBody).jsonObject
        val series = statsJson["series"]?.jsonArray
        assertNotNull(series)
        val todayPoint = series.map { it.jsonObject }
            .firstOrNull { it["date"]?.jsonPrimitive?.content == today }
        assertNotNull(todayPoint)
        assertEquals(550.0, todayPoint["calories"]?.jsonPrimitive?.double)
        assertEquals(42.0, todayPoint["protein"]?.jsonPrimitive?.double)
        assertEquals(60.0, todayPoint["carbs"]?.jsonPrimitive?.double)
        assertEquals(12.0, todayPoint["fat"]?.jsonPrimitive?.double)
    }
}
