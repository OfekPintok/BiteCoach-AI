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
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.feature.feed.api.DailyThreadSummary
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryReader
import com.ofekpintok.bitecoach.feature.stats.domain.StreakTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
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

    private class FakeMealHistoryReader(
        initialMeals: List<MealHistoryEntry> = emptyList(),
        initialWater: Map<LocalDate, Int> = emptyMap(),
    ) : MealHistoryReader {
        val mealsFlow = MutableStateFlow(initialMeals)
        val waterFlow = MutableStateFlow(initialWater)

        override fun observeMeals(startDate: LocalDate, endDate: LocalDate): Flow<List<MealHistoryEntry>> =
            mealsFlow.map { list ->
                list.filter { it.date in startDate..endDate }
            }

        override fun observeDailyWater(startDate: LocalDate, endDate: LocalDate): Flow<Map<LocalDate, Int>> =
            waterFlow.map { map ->
                map.filterKeys { it in startDate..endDate }
            }

        override fun observeDailyWaterIntakeMl(date: LocalDate): Flow<Int> =
            waterFlow.map { map -> map[date] ?: 0 }

        override fun observeDailySummaries(): Flow<List<DailyThreadSummary>> = flowOf(emptyList())
        override suspend fun refreshHistory(days: Int): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun observeTrends_reflectsLocalMeals_whenEmittedFromMealHistoryReader() = runTest {
        val today = LocalDate(2026, 11, 10)
        val nowMillis = Instant.parse("2026-11-10T12:00:00Z").toEpochMilliseconds()
        val tz = TimeZone.UTC
        val tzProvider = TimeZoneProvider { tz }
        val clockProvider = ClockProvider { nowMillis }

        val client = createHttpClient()
        val store = InMemoryPreferencesStore()
        val historyReader = FakeMealHistoryReader()

        val repo = StatsRepositoryImpl(
            httpClient = client,
            preferencesStore = store,
            mealHistoryReader = historyReader,
            timeZoneProvider = tzProvider,
            clockProvider = clockProvider
        )

        // Remote has data for 2026-11-08, but 0 for 2026-11-10
        repo.refresh(StatsRange.SEVEN_DAYS)

        repo.observeTrends(StatsRange.SEVEN_DAYS).test {
            val initial = awaitItem()
            assertNotNull(initial)

            // Emit a meal logged today (365 kcal, 25g pro, 45g carb, 8g fat, 250ml water)
            val meal = MealHistoryEntry(
                clientId = "meal_1",
                timestampEpochMillis = nowMillis,
                date = today,
                localTime = LocalTime(8, 30),
                rawInput = "1 bowl oatmeal with blueberries",
                totals = MacroNutrients(
                    calories = 365,
                    proteinGrams = 25.0,
                    carbsGrams = 45.0,
                    fatGrams = 8.0,
                    waterMl = 250
                )
            )
            historyReader.mealsFlow.value = listOf(meal)

            val updated = awaitItem()
            assertNotNull(updated)

            // Verify today's calories point reflects 365.0
            val calPoints = updated.metricPoints[StatsMetric.CALORIES].orEmpty()
            val todayPoint = calPoints.firstOrNull { it.dateIso == "2026-11-10" }
            assertNotNull(todayPoint, "Expected today's date in calories points")
            assertEquals(365.0, todayPoint.value)

            // Verify macros for today
            val proPoints = updated.metricPoints[StatsMetric.PROTEIN].orEmpty()
            assertEquals(25.0, proPoints.firstOrNull { it.dateIso == "2026-11-10" }?.value)

            val carbPoints = updated.metricPoints[StatsMetric.CARBS].orEmpty()
            assertEquals(45.0, carbPoints.firstOrNull { it.dateIso == "2026-11-10" }?.value)

            val fatPoints = updated.metricPoints[StatsMetric.FAT].orEmpty()
            assertEquals(8.0, fatPoints.firstOrNull { it.dateIso == "2026-11-10" }?.value)

            // Verify today's activity tier is BRONZE because meal was logged
            val todayActivity = updated.activityStrip.firstOrNull { it.isToday }
            assertNotNull(todayActivity)
            assertEquals(StreakTier.BRONZE, todayActivity.highestTier)
        }
    }

    @Test
    fun observeTrends_localMealsTakePrecedenceOverRemoteSeries_forOverlappingDates() = runTest {
        val today = LocalDate(2026, 11, 8) // Same date as sampleJson in remote cache
        val nowMillis = Instant.parse("2026-11-08T12:00:00Z").toEpochMilliseconds()
        val tzProvider = TimeZoneProvider { TimeZone.UTC }
        val clockProvider = ClockProvider { nowMillis }

        val client = createHttpClient()
        val store = InMemoryPreferencesStore()
        val historyReader = FakeMealHistoryReader()

        val repo = StatsRepositoryImpl(
            httpClient = client,
            preferencesStore = store,
            mealHistoryReader = historyReader,
            timeZoneProvider = tzProvider,
            clockProvider = clockProvider
        )

        // Seed remote cache where 2026-11-08 has 2150.0 kcal
        repo.refresh(StatsRange.SEVEN_DAYS)

        repo.observeTrends(StatsRange.SEVEN_DAYS).test {
            val initial = awaitItem()
            assertNotNull(initial)

            // Local DB has authoritative 500 kcal for 2026-11-08
            val meal = MealHistoryEntry(
                clientId = "local_meal",
                timestampEpochMillis = nowMillis,
                date = today,
                localTime = LocalTime(12, 0),
                rawInput = "Lunch salad",
                totals = MacroNutrients(
                    calories = 500,
                    proteinGrams = 40.0,
                    carbsGrams = 30.0,
                    fatGrams = 15.0,
                    waterMl = 0
                )
            )
            historyReader.mealsFlow.value = listOf(meal)

            val updated = awaitItem()
            assertNotNull(updated)

            val calPoint = updated.metricPoints[StatsMetric.CALORIES]?.firstOrNull { it.dateIso == "2026-11-08" }
            assertNotNull(calPoint)
            assertEquals(500.0, calPoint.value, "Local meals must take precedence over remote series for overlapping date")
        }
    }

    @Test
    fun observeTrends_integratesStandaloneWater_fromMealHistoryReader() = runTest {
        val today = LocalDate(2026, 11, 10)
        val nowMillis = Instant.parse("2026-11-10T12:00:00Z").toEpochMilliseconds()
        val tzProvider = TimeZoneProvider { TimeZone.UTC }
        val clockProvider = ClockProvider { nowMillis }

        val client = createHttpClient()
        val store = InMemoryPreferencesStore()
        val historyReader = FakeMealHistoryReader()

        val repo = StatsRepositoryImpl(
            httpClient = client,
            preferencesStore = store,
            mealHistoryReader = historyReader,
            timeZoneProvider = tzProvider,
            clockProvider = clockProvider
        )

        repo.refresh(StatsRange.SEVEN_DAYS)

        repo.observeTrends(StatsRange.SEVEN_DAYS).test {
            awaitItem()

            // 1 meal with 200ml water + standalone water intake of 500ml
            val meal = MealHistoryEntry(
                clientId = "meal_w",
                timestampEpochMillis = nowMillis,
                date = today,
                localTime = LocalTime(10, 0),
                rawInput = "Watermelon",
                totals = MacroNutrients(calories = 80, proteinGrams = 1.0, carbsGrams = 20.0, fatGrams = 0.0, waterMl = 200)
            )
            historyReader.mealsFlow.value = listOf(meal)
            val withMealOnly = awaitItem()
            assertNotNull(withMealOnly)

            historyReader.waterFlow.value = mapOf(today to 500)
            val updated = awaitItem()
            assertNotNull(updated)

            val waterPoint = updated.metricPoints[StatsMetric.WATER]?.firstOrNull { it.dateIso == "2026-11-10" }
            assertNotNull(waterPoint)
            assertEquals(700.0, waterPoint.value, "Total water must sum meal water (200) and standalone water (500)")
        }
    }

    @Test
    fun observeTrends_constructsFallbackTrends_whenRemoteCacheEmpty() = runTest {
        val today = LocalDate(2026, 11, 10)
        val nowMillis = Instant.parse("2026-11-10T12:00:00Z").toEpochMilliseconds()
        val tzProvider = TimeZoneProvider { TimeZone.UTC }
        val clockProvider = ClockProvider { nowMillis }

        val client = createHttpClient()
        val store = InMemoryPreferencesStore() // Cache is empty!
        val historyReader = FakeMealHistoryReader(
            initialMeals = listOf(
                MealHistoryEntry(
                    clientId = "offline_meal",
                    timestampEpochMillis = nowMillis,
                    date = today,
                    localTime = LocalTime(9, 0),
                    rawInput = "Oatmeal",
                    totals = MacroNutrients(calories = 365, proteinGrams = 20.0, carbsGrams = 50.0, fatGrams = 8.0, waterMl = 250)
                )
            )
        )

        val repo = StatsRepositoryImpl(
            httpClient = client,
            preferencesStore = store,
            mealHistoryReader = historyReader,
            timeZoneProvider = tzProvider,
            clockProvider = clockProvider
        )

        repo.observeTrends(StatsRange.SEVEN_DAYS).test {
            val trends = awaitItem()
            assertNotNull(trends, "Should construct fallback trends even when remote cache is empty")
            assertEquals(StatsRange.SEVEN_DAYS, trends.range)

            val calPoint = trends.metricPoints[StatsMetric.CALORIES]?.firstOrNull { it.dateIso == "2026-11-10" }
            assertNotNull(calPoint)
            assertEquals(365.0, calPoint.value)
        }
    }
}
