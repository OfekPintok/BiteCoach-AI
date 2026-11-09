package com.ofekpintok.bitecoach.feature.stats.data

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatsRepositoryTest {

    private val sampleJson = """
        {
            "range": "7D",
            "series": [
                {
                    "date": "2026-11-08",
                    "calories": 2150.0,
                    "protein": 155.0,
                    "carbs": 220.0,
                    "fat": 65.0,
                    "waterMl": 2500.0
                }
            ],
            "goals": {
                "calories": 2200.0,
                "protein": 150.0,
                "carbs": 225.0,
                "fat": 70.0,
                "waterMl": 2500.0
            },
            "streaks": {
                "bronze": { "currentStreakDays": 5, "bestStreakDays": 10, "isTodayCompleted": true },
                "silver": { "currentStreakDays": 3, "bestStreakDays": 7, "isTodayCompleted": false },
                "gold": { "currentStreakDays": 2, "bestStreakDays": 5, "isTodayCompleted": false }
            },
            "activityStrip": [
                { "date": "2026-11-08", "highestTier": "GOLD", "isToday": true }
            ],
            "badges": [
                {
                    "id": "streak_7d",
                    "tier": "BRONZE",
                    "title": "7-Day Streak",
                    "description": "Log meals 7 days in a row",
                    "unlocked": true,
                    "currentProgress": 7,
                    "target": 7
                }
            ]
        }
    """.trimIndent()

    private fun createHttpClient(
        statusCode: HttpStatusCode = HttpStatusCode.OK,
        responseContent: String = sampleJson,
    ): HttpClient {
        return HttpClient(MockEngine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            engine {
                addHandler { _ ->
                    respond(
                        content = responseContent,
                        status = statusCode,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )
                }
            }
        }
    }

    @Test
    fun observeTrends_emitsNullWhenCacheEmpty() = runTest {
        val client = createHttpClient()
        val store = InMemoryPreferencesStore()
        val repo = StatsRepositoryImpl(client, store)

        repo.observeTrends(StatsRange.SEVEN_DAYS).test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun refresh_savesToCacheAndEmitsUpdatedTrends() = runTest {
        val client = createHttpClient()
        val store = InMemoryPreferencesStore()
        val repo = StatsRepositoryImpl(client, store)

        repo.observeTrends(StatsRange.SEVEN_DAYS).test {
            assertNull(awaitItem())

            val refreshResult = repo.refresh(StatsRange.SEVEN_DAYS)
            assertTrue(refreshResult.isSuccess)

            val trends = awaitItem()
            assertNotNull(trends)
            assertEquals(StatsRange.SEVEN_DAYS, trends.range)
            assertEquals(2200.0, trends.goals[StatsMetric.CALORIES])
            val calPoints = trends.metricPoints[StatsMetric.CALORIES]
            assertNotNull(calPoints)
            assertEquals(1, calPoints.size)
            assertEquals(2150.0, calPoints[0].value)

            // Streaks & ActivityStrip assertions
            assertNotNull(trends.streaks)
            assertEquals(5, trends.streaks?.bronze?.currentStreakDays)
            assertEquals(1, trends.activityStrip.size)
            assertEquals(com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.GOLD, trends.activityStrip[0].highestTier)

            // Badges assertions
            assertEquals(1, trends.badges.size)
            val badge = trends.badges[0]
            assertEquals("streak_7d", badge.id)
            assertEquals(com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.BRONZE, badge.tier)
            assertTrue(badge.isUnlocked)
            assertEquals(7, badge.currentProgress)
            assertEquals(7, badge.target)
        }
    }

    @Test
    fun refreshFailure_preservesCacheAndReturnsFailure() = runTest {
        val okClient = createHttpClient()
        val store = InMemoryPreferencesStore()
        val repoSuccess = StatsRepositoryImpl(okClient, store)

        // Populate cache first
        val firstResult = repoSuccess.refresh(StatsRange.SEVEN_DAYS)
        assertTrue(firstResult.isSuccess)

        // Now create a failing client
        val failingClient = createHttpClient(statusCode = HttpStatusCode.InternalServerError, responseContent = "{}")
        val repoFailing = StatsRepositoryImpl(failingClient, store)

        repoFailing.observeTrends(StatsRange.SEVEN_DAYS).test {
            val cached = awaitItem()
            assertNotNull(cached) // Cached data exists

            val result = repoFailing.refresh(StatsRange.SEVEN_DAYS)
            assertTrue(result.isFailure)

            // Cache is not erased
            expectNoEvents()
        }
    }

    @Test
    fun clearStatsCache_clearsCachedData() = runTest {
        val client = createHttpClient()
        val store = InMemoryPreferencesStore()
        val repo = StatsRepositoryImpl(client, store)

        // Populate cache
        val refreshResult = repo.refresh(StatsRange.SEVEN_DAYS)
        assertTrue(refreshResult.isSuccess)

        repo.observeTrends(StatsRange.SEVEN_DAYS).test {
            assertNotNull(awaitItem())

            // Clear cache
            repo.clearStatsCache()

            assertNull(awaitItem())
        }
    }

    @Test
    fun refresh_sendsTimezoneParameter() = runTest {
        var capturedTz: String? = null
        val client = HttpClient(MockEngine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            engine {
                addHandler { request ->
                    capturedTz = request.url.parameters["tz"]
                    respond(
                        content = sampleJson,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )
                }
            }
        }
        val store = InMemoryPreferencesStore()
        val tzProvider = com.ofekpintok.bitecoach.core.common.TimeZoneProvider {
            kotlinx.datetime.TimeZone.of("Asia/Jerusalem")
        }
        val repo = StatsRepositoryImpl(client, store, tzProvider)

        val result = repo.refresh(StatsRange.SEVEN_DAYS)
        assertTrue(result.isSuccess)
        assertEquals("Asia/Jerusalem", capturedTz)
    }
}
