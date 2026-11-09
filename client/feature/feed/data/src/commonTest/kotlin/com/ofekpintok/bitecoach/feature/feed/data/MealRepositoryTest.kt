package com.ofekpintok.bitecoach.feature.feed.data

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.database.InMemoryMealDao
import com.ofekpintok.bitecoach.core.database.SqliteMealDao
import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.core.network.SessionTokenProvider
import com.ofekpintok.bitecoach.core.sync.RecordingSyncScheduler
import com.ofekpintok.bitecoach.feature.feed.data.MealMapper.toCreateRequestDto
import com.ofekpintok.bitecoach.feature.feed.data.MealMapper.toDomain
import com.ofekpintok.bitecoach.feature.feed.data.MealMapper.toEntity
import com.ofekpintok.bitecoach.feature.feed.domain.Meal
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.MealSource
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import com.ofekpintok.bitecoach.mockbackend.ChaosConfig
import com.ofekpintok.bitecoach.mockbackend.MockBackendRouter
import com.ofekpintok.bitecoach.mockbackend.MockBackendRouter.Companion.respondJson
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class MealRepositoryTest {

    private val testTimeZone = TimeZone.of("UTC+2")

    @Test
    fun `mappers round-trip between DTO domain and Entity without UI base fields`() {
        val originalMeal = sampleMeal(
            clientId = "client_101",
            serverId = "srv_101",
            timestampEpochMillis = 1778052720000L,
            note = "Felt energized after breakfast",
            source = MealSource.MANUAL_EDITED,
            syncStatus = SyncStatus.SYNCED
        ).let { meal ->
            meal.copy(
                items = meal.items.map { item ->
                    item.copy(
                        grams = 50,
                        macros = item.macros.scale(0.5)
                    )
                }
            )
        }

        val entity = originalMeal.toEntity()
        val fromEntity = entity.toDomain()
        assertEquals(originalMeal, fromEntity)

        val createRequest = originalMeal.toCreateRequestDto()
        val dto = MealDto(
            serverId = "srv_101",
            clientId = createRequest.clientId,
            timestampEpochMillis = createRequest.timestampEpochMillis,
            rawInput = createRequest.rawInput,
            openingText = createRequest.openingText,
            items = createRequest.items,
            totals = createRequest.totals,
            coachTip = createRequest.coachTip,
            note = createRequest.note,
            source = createRequest.source,
            chatInteractions = createRequest.chatInteractions
        )
        val fromDto = dto.toDomain(syncStatus = SyncStatus.SYNCED)
        assertEquals(originalMeal, fromDto)
        assertEquals(50, fromDto.items.first().grams)
    }

    @Test
    fun `observeDailyLog filters by the user local day across 23_59 and 00_01 timezone edge`() = runTest {
        val router = MockBackendRouter()
        val dao = InMemoryMealDao()
        val repository = createRepository(router = router, dao = dao, timeZone = testTimeZone)

        val may6LateEpoch = LocalDateTime(2026, 5, 6, 23, 59, 0)
            .toInstant(testTimeZone).toEpochMilliseconds()
        val may7EarlyEpoch = LocalDateTime(2026, 5, 7, 0, 1, 0)
            .toInstant(testTimeZone).toEpochMilliseconds()

        val mealMay6 = sampleMeal(clientId = "c_may6", timestampEpochMillis = may6LateEpoch)
        val mealMay7 = sampleMeal(clientId = "c_may7", timestampEpochMillis = may7EarlyEpoch)

        dao.upsertAll(listOf(mealMay6.toEntity(), mealMay7.toEntity()))

        repository.observeDailyLog(LocalDate(2026, 5, 6)).test {
            val logMay6 = awaitItem()
            assertEquals(1, logMay6.meals.size)
            assertEquals("c_may6", logMay6.meals.single().clientId)
            cancelAndIgnoreRemainingEvents()
        }

        repository.observeDailyLog(LocalDate(2026, 5, 7)).test {
            val logMay7 = awaitItem()
            assertEquals(1, logMay7.meals.size)
            assertEquals("c_may7", logMay7.meals.single().clientId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `optimistic save transitions PENDING to SYNCED or FAILED and duplicate retry does not duplicate`() = runTest {
        val router = MockBackendRouter()
        val dao = SqliteMealDao(dbPath = ":memory:")
        val scheduler = RecordingSyncScheduler()
        val repository = createRepository(
            router = router,
            dao = dao,
            scheduler = scheduler,
            timeZone = testTimeZone
        )

        // 1. Force server error on initial save -> meal is saved locally as FAILED
        router.updateChaos(ChaosConfig(forcedHttpCode = 500))
        val meal1 = sampleMeal(clientId = "c_opt_1", timestampEpochMillis = 1778052720000L)
        val failedSave = repository.saveOptimisticMeal(meal1).getOrThrow()

        assertEquals(SyncStatus.FAILED, failedSave.syncStatus)
        assertNull(failedSave.serverId)
        assertTrue(scheduler.enqueuedClientIds.contains("c_opt_1"))

        // 2. Restore server and retry syncPendingMeal -> transitions to SYNCED with serverId
        router.updateChaos(ChaosConfig())
        val retried = repository.syncPendingMeal("c_opt_1").getOrThrow()
        assertEquals(SyncStatus.SYNCED, retried.syncStatus)
        assertNotNull(retried.serverId)

        // 3. Duplicate POST with the same clientId on the server must be idempotent (no duplicate meal)
        val remoteSource = MealRemoteDataSource(
            HttpClientFactory.create(
                engine = router.createEngine(),
                tokenProvider = SessionTokenProvider { "token" }
            )
        )
        val duplicatePostDto = remoteSource.createMeal(meal1.toCreateRequestDto()).getOrThrow()
        assertEquals(retried.serverId, duplicatePostDto.serverId)

        val dateIso = LocalDateTime(2026, 5, 6, 10, 0, 0).date.toString()
        val serverMeals = remoteSource.fetchMealsByDate(dateIso).getOrThrow()
        assertEquals(1, serverMeals.count { it.clientId == "c_opt_1" })
        assertEquals(1, dao.getAllMeals().count { it.clientId == "c_opt_1" })
    }

    @Test
    fun `editing PENDING meal updates queued POST without PATCH while editing SYNCED meal sends PATCH`() = runTest {
        val router = MockBackendRouter()
        var patchCallCount = 0
        router.registerPrefix(HttpMethod.Patch, "/meals/") {
            patchCallCount++
            respondJson("""{"error":"Should not be called for PENDING"}""", HttpStatusCode.InternalServerError)
        }

        val dao = InMemoryMealDao()
        val repository = createRepository(router = router, dao = dao, timeZone = testTimeZone)

        val pendingMeal = sampleMeal(
            clientId = "c_pending_edit",
            serverId = null,
            timestampEpochMillis = 1778052720000L,
            syncStatus = SyncStatus.PENDING
        )
        dao.upsertMeal(pendingMeal.toEntity())

        val doubledItems = pendingMeal.items.map {
            it.copy(grams = it.grams * 2, macros = it.macros.scale(2.0))
        }
        val doubledTotals = pendingMeal.totals.scale(2.0)

        val updatedPending = repository.updateMealPortions(
            clientId = "c_pending_edit",
            updatedItems = doubledItems,
            updatedTotals = doubledTotals
        ).getOrThrow()

        assertEquals(0, patchCallCount)
        assertEquals(SyncStatus.PENDING, updatedPending.syncStatus)
        assertEquals(MealSource.MANUAL_EDITED, updatedPending.source)
        assertEquals(doubledTotals.calories, updatedPending.totals.calories)

        val cleanRouter = MockBackendRouter()
        val cleanDao = InMemoryMealDao()
        val cleanRepo = createRepository(router = cleanRouter, dao = cleanDao, timeZone = testTimeZone)

        val syncedMeal = cleanRepo.saveOptimisticMeal(
            sampleMeal(clientId = "c_synced_edit", timestampEpochMillis = 1778052720000L)
        ).getOrThrow()
        assertEquals(SyncStatus.SYNCED, syncedMeal.syncStatus)
        assertNotNull(syncedMeal.serverId)

        val halfItems = syncedMeal.items.map {
            it.copy(grams = it.grams / 2, macros = it.macros.scale(0.5))
        }
        val halfTotals = syncedMeal.totals.scale(0.5)
        val patchedMeal = cleanRepo.updateMealPortions(
            clientId = "c_synced_edit",
            updatedItems = halfItems,
            updatedTotals = halfTotals
        ).getOrThrow()

        assertEquals(SyncStatus.SYNCED, patchedMeal.syncStatus)
        assertEquals(MealSource.MANUAL_EDITED, patchedMeal.source)
        assertEquals(halfTotals.calories, patchedMeal.totals.calories)

        cleanRouter.updateChaos(ChaosConfig(forcedHttpCode = 503))
        val failedNoteMeal = cleanRepo.updateMealNote(
            clientId = "c_synced_edit",
            note = "Post-workout meal"
        ).getOrThrow()

        assertEquals(SyncStatus.FAILED, failedNoteMeal.syncStatus)
        assertEquals("Post-workout meal", failedNoteMeal.note)
        assertEquals(halfTotals.calories, failedNoteMeal.totals.calories)
    }

    @Test
    fun `in-flight POST from saveOptimisticMeal never overwrites concurrent local portion edit and dispatches follow-up PATCH`() = runTest {
        val router = MockBackendRouter(ChaosConfig(latencyMs = 100L))
        val dao = InMemoryMealDao()
        val repository = createRepository(router = router, dao = dao, timeZone = testTimeZone)

        val initialMeal = sampleMeal(clientId = "c_race_1", timestampEpochMillis = 1778052720000L)
        val saveDeferred = async {
            repository.saveOptimisticMeal(initialMeal)
        }

        // Wait 30ms so saveOptimisticMeal has inserted rev=1 locally and POST /meals is in-flight
        delay(30L)
        val editedItems = initialMeal.items.map {
            it.copy(grams = 200, macros = it.macros.scale(2.0))
        }
        val editedTotals = initialMeal.totals.scale(2.0)

        val optimisticEdited = repository.updateMealPortions(
            clientId = "c_race_1",
            updatedItems = editedItems,
            updatedTotals = editedTotals
        ).getOrThrow()
        assertEquals(280, optimisticEdited.totals.calories)

        val finalSaved = saveDeferred.await().getOrThrow()
        assertEquals(SyncStatus.SYNCED, finalSaved.syncStatus)
        assertNotNull(finalSaved.serverId)
        assertEquals(280, finalSaved.totals.calories)
        assertEquals(200, finalSaved.items.single().grams)
        assertEquals(MealSource.MANUAL_EDITED, finalSaved.source)
    }

    @Test
    fun `refresh does not overwrite local PENDING or FAILED meals`() = runTest {
        val router = MockBackendRouter()
        val dao = InMemoryMealDao()
        val repository = createRepository(router = router, dao = dao, timeZone = testTimeZone)

        val ts = LocalDateTime(2026, 5, 6, 12, 0, 0).toInstant(testTimeZone).toEpochMilliseconds()
        val initialSynced = repository.saveOptimisticMeal(
            sampleMeal(clientId = "c_keep_local", timestampEpochMillis = ts)
        ).getOrThrow()
        assertEquals(SyncStatus.SYNCED, initialSynced.syncStatus)

        router.updateChaos(ChaosConfig(forcedHttpCode = 500))
        val locallyEdited = repository.updateMealNote("c_keep_local", "Offline local note").getOrThrow()
        assertEquals(SyncStatus.FAILED, locallyEdited.syncStatus)
        assertEquals("Offline local note", locallyEdited.note)

        router.updateChaos(ChaosConfig())
        val refreshResult = repository.refresh(LocalDate(2026, 5, 6))
        assertTrue(refreshResult.isSuccess)

        val afterRefresh = repository.getMealByClientId("c_keep_local")
        assertNotNull(afterRefresh)
        assertEquals(SyncStatus.FAILED, afterRefresh.syncStatus)
        assertEquals("Offline local note", afterRefresh.note)
    }

    @Test
    fun `HydrationRepository addGlass tracks standalone water intake without adding fake Meal to timeline`() = runTest {
        val router = MockBackendRouter()
        val dao = InMemoryMealDao()
        val localDataSource = MealLocalDataSource(dao)
        val httpClient = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "test-jwt" }
        )
        val remoteDataSource = MealRemoteDataSource(httpClient)
        val mealRepository = MealRepositoryImpl(
            localDataSource = localDataSource,
            remoteDataSource = remoteDataSource,
            syncScheduler = RecordingSyncScheduler(),
            timeZoneProvider = TimeZoneProvider { testTimeZone }
        )
        val hydrationRepository = HydrationRepositoryImpl(
            localDataSource = localDataSource,
            remoteDataSource = remoteDataSource,
            clockProvider = ClockProvider {
                LocalDateTime(2026, 5, 6, 14, 30, 0).toInstant(testTimeZone).toEpochMilliseconds()
            },
            timeZoneProvider = TimeZoneProvider { testTimeZone }
        )

        val newTotalMl = hydrationRepository.addGlass().getOrThrow()
        assertEquals(HydrationConstants.WATER_GLASS_ML, newTotalMl)

        val dailyLog = mealRepository.observeDailyLog(LocalDate(2026, 5, 6)).first()
        assertTrue(dailyLog.meals.isEmpty())
        assertEquals(HydrationConstants.WATER_GLASS_ML, dailyLog.waterIntakeMl)
        assertEquals(HydrationConstants.WATER_GLASS_ML, dailyLog.totals.waterMl)
    }

    @Test
    fun `MealHistoryReader exposes LocalDate LocalTime and DailyThreadSummary`() = runTest {
        val router = MockBackendRouter()
        val dao = InMemoryMealDao()
        val repository = createRepository(router = router, dao = dao, timeZone = testTimeZone)

        val ts = LocalDateTime(2026, 5, 6, 8, 15, 0).toInstant(testTimeZone).toEpochMilliseconds()
        repository.saveOptimisticMeal(sampleMeal(clientId = "c_hist_1", timestampEpochMillis = ts))

        val entries = repository.observeMeals(LocalDate(2026, 5, 1), LocalDate(2026, 5, 7)).first()
        assertEquals(1, entries.size)
        assertEquals(LocalDate(2026, 5, 6), entries.single().date)
        assertEquals(LocalTime(8, 15, 0), entries.single().localTime)

        val summaries = repository.observeDailySummaries().first()
        assertEquals(1, summaries.size)
        val summary = summaries.single()
        assertEquals(LocalDate(2026, 5, 6), summary.date)
        assertEquals(1, summary.mealCount)
        assertEquals(140, summary.totalCalories)
        assertEquals("2 medium eggs", summary.lastMealPreview)
    }

    @Test
    fun `concurrent HydrationRepository addGlass calls never clobber newer local water intake when older response finishes later`() = runTest {
        val router = MockBackendRouter()
        var callIndex = 0
        router.register(HttpMethod.Post, "/hydration/add") {
            callIndex++
            if (callIndex == 1) {
                // First request is slow and returns stale 250ml
                delay(80L)
                respondJson("""{"date":"2026-05-06","waterMl":250}""", HttpStatusCode.OK)
            } else {
                // Second request finishes quickly and returns 250ml (or lower than local 500ml)
                delay(10L)
                respondJson("""{"date":"2026-05-06","waterMl":250}""", HttpStatusCode.OK)
            }
        }

        val dao = InMemoryMealDao()
        val localDataSource = MealLocalDataSource(dao)
        val httpClient = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "test-jwt" }
        )
        val hydrationRepository = HydrationRepositoryImpl(
            localDataSource = localDataSource,
            remoteDataSource = MealRemoteDataSource(httpClient),
            clockProvider = ClockProvider {
                LocalDateTime(2026, 5, 6, 14, 30, 0).toInstant(testTimeZone).toEpochMilliseconds()
            },
            timeZoneProvider = TimeZoneProvider { testTimeZone }
        )

        val tap1 = async { hydrationRepository.addGlass(LocalDate(2026, 5, 6)) }
        delay(5L)
        val tap2 = async { hydrationRepository.addGlass(LocalDate(2026, 5, 6)) }

        tap2.await().getOrThrow()
        tap1.await().getOrThrow()

        val finalWaterMl = localDataSource.getWaterIntakeMl("2026-05-06")
        assertEquals(HydrationConstants.WATER_GLASS_ML * 2, finalWaterMl)
    }

    @Test
    fun `stale refresh response started before a local edit and PATCH does not overwrite the newer synced meal`() = runTest {
        val router = MockBackendRouter()
        val dao = InMemoryMealDao()
        val repository = createRepository(router = router, dao = dao, timeZone = testTimeZone)

        val ts = LocalDateTime(2026, 5, 6, 12, 0, 0).toInstant(testTimeZone).toEpochMilliseconds()
        val initialMeal = repository.saveOptimisticMeal(
            sampleMeal(clientId = "c_stale_refresh", timestampEpochMillis = ts)
        ).getOrThrow()
        assertEquals(140, initialMeal.totals.calories)

        // Intercept GET /meals so it captures the old 140 kcal snapshot and delays 80ms
        router.register(HttpMethod.Get, "/meals") {
            delay(80L)
            respondJson(
                """[{"serverId":"${initialMeal.serverId}","clientId":"c_stale_refresh","timestampEpochMillis":$ts,"rawInput":"2 medium eggs","openingText":"Opening","items":[{"id":"item_c_stale_refresh_1","name":"Medium Eggs","emoji":"🥚","portionDescription":"2 units (100g)","grams":100,"macros":{"calories":140,"proteinGrams":12.0,"carbsGrams":1.0,"fatGrams":10.0,"waterMl":0}}],"totals":{"calories":140,"proteinGrams":12.0,"carbsGrams":1.0,"fatGrams":10.0,"waterMl":0},"coachTip":"Tip","note":null,"source":"AI"}]""",
                HttpStatusCode.OK
            )
        }

        val refreshDeferred = async {
            repository.refresh(LocalDate(2026, 5, 6))
        }

        // While GET /meals is in-flight, user edits meal to 280 kcal and PATCH succeeds immediately
        delay(15L)
        val doubledItems = initialMeal.items.map { it.copy(grams = 200, macros = it.macros.scale(2.0)) }
        val doubledTotals = initialMeal.totals.scale(2.0)
        val patched = repository.updateMealPortions(
            clientId = "c_stale_refresh",
            updatedItems = doubledItems,
            updatedTotals = doubledTotals
        ).getOrThrow()
        assertEquals(SyncStatus.SYNCED, patched.syncStatus)
        assertEquals(280, patched.totals.calories)

        // Now let the slow GET /meals from t=0 complete
        refreshDeferred.await().getOrThrow()

        val afterRefresh = repository.getMealByClientId("c_stale_refresh")!!
        assertEquals(280, afterRefresh.totals.calories)
        assertEquals(200, afterRefresh.items.single().grams)
    }

    @Test
    fun `refreshHistory fetches summaries in bounded date range and caches in daily_summaries`() = runTest {
        val router = MockBackendRouter()
        val dao = InMemoryMealDao()
        val fixedClock = ClockProvider {
            LocalDateTime(2026, 11, 8, 12, 0, 0).toInstant(testTimeZone).toEpochMilliseconds()
        }
        val httpClient = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "test-jwt" }
        )
        val repository = MealRepositoryImpl(
            localDataSource = MealLocalDataSource(dao),
            remoteDataSource = MealRemoteDataSource(httpClient),
            syncScheduler = RecordingSyncScheduler(),
            timeZoneProvider = TimeZoneProvider { testTimeZone },
            clockProvider = fixedClock
        )

        // Seed 2 meals in mock router: yesterday and 5 days ago
        val yesterdayTs = LocalDateTime(2026, 11, 7, 13, 0, 0).toInstant(testTimeZone).toEpochMilliseconds()
        repository.saveOptimisticMeal(sampleMeal(clientId = "c_seed_yest", timestampEpochMillis = yesterdayTs))

        val result = repository.refreshHistory(days = 7)
        assertTrue(result.isSuccess)

        val summaries = repository.observeDailySummaries().first()
        assertEquals(1, summaries.size)
        assertEquals(LocalDate(2026, 11, 7), summaries.first().date)
        assertEquals(1, summaries.first().mealCount)
        assertEquals(140, summaries.first().totalCalories)
    }

    @Test
    fun `appendMealItems on existing synced meal fires PATCH with merged items and aggregated totals`() = runTest {
        val router = MockBackendRouter()
        val dao = InMemoryMealDao()
        val repository = createRepository(router = router, dao = dao, timeZone = testTimeZone)

        val mealTs = LocalDateTime(2026, 5, 6, 23, 10, 0).toInstant(testTimeZone).toEpochMilliseconds()
        val initialMeal = sampleMeal(clientId = "c_appended", timestampEpochMillis = mealTs)
        val saveResult = repository.saveOptimisticMeal(initialMeal)
        assertTrue(saveResult.isSuccess)
        val saved = saveResult.getOrThrow()
        assertEquals(SyncStatus.SYNCED, saved.syncStatus)
        val serverId = saved.serverId
        assertNotNull(serverId)

        val newItem = MealItem(
            id = "item_c_appended_2",
            name = "Banana",
            emoji = "🍌",
            portionDescription = "1 medium",
            grams = 118,
            macros = MacroNutrients(calories = 105, proteinGrams = 1.3, carbsGrams = 27.0, fatGrams = 0.3, waterMl = 0)
        )
        val interaction = com.ofekpintok.bitecoach.feature.feed.domain.MealChatInteraction(
            id = "chat_2",
            rawInput = "1 banana",
            openingText = "Logged banana",
            timestampEpochMillis = mealTs + 60000L
        )

        val appendResult = repository.appendMealItems(
            clientId = saved.clientId,
            newItems = listOf(newItem),
            newTotals = newItem.macros,
            interaction = interaction,
            latestCoachTip = "Great carb boost!"
        )
        assertTrue(appendResult.isSuccess)
        val appended = appendResult.getOrThrow()
        assertEquals(2, appended.items.size)
        assertEquals(245, appended.totals.calories)
        assertEquals("Great carb boost!", appended.coachTip)
        assertEquals(SyncStatus.SYNCED, appended.syncStatus)

        val remoteMeals = repository.refresh(LocalDate(2026, 5, 6))
        assertTrue(remoteMeals.isSuccess)
        val remoteStored = repository.getMealByClientId(saved.clientId)
        assertNotNull(remoteStored)
        assertEquals(2, remoteStored.items.size)
        assertEquals(245, remoteStored.totals.calories)
    }

    @Test
    fun `syncPendingMeal falls back to createMeal when patchMeal returns 404`() = runTest {
        val router = MockBackendRouter()
        val dao = InMemoryMealDao()
        val repository = createRepository(router = router, dao = dao, timeZone = testTimeZone)

        val mealTs = LocalDateTime(2026, 5, 6, 23, 10, 0).toInstant(testTimeZone).toEpochMilliseconds()
        // Meal has a serverId that does NOT exist on the router
        val staleMeal = sampleMeal(
            clientId = "c_stale_server",
            serverId = "stale_srv_999",
            timestampEpochMillis = mealTs,
            syncStatus = SyncStatus.PENDING
        )
        dao.upsertMeal(staleMeal.toEntity(localRevision = 1L))

        val syncResult = repository.syncPendingMeal(staleMeal.clientId)
        assertTrue(syncResult.isSuccess)
        val synced = syncResult.getOrThrow()
        assertEquals(SyncStatus.SYNCED, synced.syncStatus)
        assertNotNull(synced.serverId)
    }

    private fun createRepository(
        router: MockBackendRouter,
        dao: com.ofekpintok.bitecoach.core.database.MealDao,
        scheduler: RecordingSyncScheduler = RecordingSyncScheduler(),
        timeZone: TimeZone = testTimeZone
    ): MealRepositoryImpl {
        val httpClient = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "test-jwt" }
        )
        return MealRepositoryImpl(
            localDataSource = MealLocalDataSource(dao),
            remoteDataSource = MealRemoteDataSource(httpClient),
            syncScheduler = scheduler,
            timeZoneProvider = TimeZoneProvider { timeZone }
        )
    }

    private fun sampleMeal(
        clientId: String,
        serverId: String? = null,
        timestampEpochMillis: Long,
        note: String? = null,
        source: MealSource = MealSource.AI,
        syncStatus: SyncStatus = SyncStatus.PENDING
    ): Meal {
        val itemMacros = MacroNutrients(
            calories = 140,
            proteinGrams = 12.0,
            carbsGrams = 1.0,
            fatGrams = 10.0,
            waterMl = 0
        )
        val rawInput = "2 medium eggs"
        val openingText = "Great protein-packed start to your morning!"
        val chatInteractions = listOf(
            com.ofekpintok.bitecoach.feature.feed.domain.MealChatInteraction(
                id = "chat_$clientId",
                rawInput = rawInput,
                openingText = openingText,
                timestampEpochMillis = timestampEpochMillis
            )
        )
        return Meal(
            clientId = clientId,
            serverId = serverId,
            timestampEpochMillis = timestampEpochMillis,
            rawInput = rawInput,
            openingText = openingText,
            items = listOf(
                MealItem(
                    id = "item_${clientId}_1",
                    name = "Medium Eggs",
                    emoji = "🥚",
                    portionDescription = "2 units (100g)",
                    grams = 100,
                    macros = itemMacros
                )
            ),
            totals = itemMacros,
            coachTip = "Pairing eggs with fiber keeps you full until lunch.",
            note = note,
            source = source,
            syncStatus = syncStatus,
            chatInteractions = chatInteractions
        )
    }
}

