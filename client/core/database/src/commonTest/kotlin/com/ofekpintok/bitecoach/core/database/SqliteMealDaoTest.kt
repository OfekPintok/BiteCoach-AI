package com.ofekpintok.bitecoach.core.database

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SqliteMealDaoTest {

    @Test
    fun `relational meals and meal_items round-trip with ordering and updateMeal`() = runTest {
        val dao = SqliteMealDao(dbPath = ":memory:")
        try {
            val meal = MealEntity(
                clientId = "meal-1",
                serverId = null,
                timestampEpochMillis = 1_710_000_000_000L,
                rawInput = "Salmon and rice",
                openingText = "Logged your lunch",
                items = listOf(
                    MealItemEntity(
                        id = "item-1",
                        name = "Salmon",
                        emoji = "🐟",
                        portionDescription = "1 fillet",
                        grams = 150,
                        calories = 310,
                        proteinGrams = 34.0,
                        carbsGrams = 0.0,
                        fatGrams = 18.0,
                        waterMl = 0
                    ),
                    MealItemEntity(
                        id = "item-2",
                        name = "Rice",
                        emoji = "🍚",
                        portionDescription = "1 cup",
                        grams = 180,
                        calories = 230,
                        proteinGrams = 4.5,
                        carbsGrams = 50.0,
                        fatGrams = 0.5,
                        waterMl = 0
                    )
                ),
                totalCalories = 540,
                totalProteinGrams = 38.5,
                totalCarbsGrams = 50.0,
                totalFatGrams = 18.5,
                totalWaterMl = 0,
                coachTip = "Solid protein!",
                note = "With soy sauce",
                source = "AI",
                syncStatus = "PENDING",
                localRevision = 1L
            )

            dao.upsertMeal(meal)

            val loaded = dao.getMealByClientId("meal-1")
            assertNotNull(loaded)
            assertEquals(2, loaded.items.size)
            assertEquals("Salmon", loaded.items[0].name)
            assertEquals("Rice", loaded.items[1].name)
            assertEquals("With soy sauce", loaded.note)

            val updated = dao.updateMeal("meal-1") { existing ->
                existing.copy(
                    items = listOf(existing.items[0].copy(grams = 200, calories = 413)),
                    totalCalories = 413,
                    note = "Only salmon",
                    localRevision = existing.localRevision + 1L
                )
            }
            assertNotNull(updated)
            assertEquals(2L, updated.localRevision)
            assertEquals(1, dao.getMealByClientId("meal-1")?.items?.size)
            assertEquals(200, dao.getMealByClientId("meal-1")?.items?.first()?.grams)

            val observed = dao.observeAllMeals().first()
            assertEquals(1, observed.size)
            assertEquals("Only salmon", observed.first().note)

            dao.clearAll()
            assertTrue(dao.getAllMeals().isEmpty())
            assertNull(dao.getMealByClientId("meal-1"))
        } finally {
            dao.close()
        }
    }

    @Test
    fun `mergeRemoteMeals preserves PENDING local rows and updates SYNCED rows`() = runTest {
        val dao = SqliteMealDao(dbPath = ":memory:")
        try {
            val pendingLocal = MealEntity(
                clientId = "meal-pending",
                serverId = "srv-1",
                timestampEpochMillis = 1_000L,
                rawInput = "Toast",
                openingText = "Opening",
                items = emptyList(),
                totalCalories = 250,
                totalProteinGrams = 8.0,
                totalCarbsGrams = 30.0,
                totalFatGrams = 10.0,
                totalWaterMl = 0,
                coachTip = "Tip",
                note = "Edited locally",
                syncStatus = "PENDING",
                localRevision = 3L
            )
            val syncedLocal = pendingLocal.copy(
                clientId = "meal-synced",
                serverId = "srv-2",
                timestampEpochMillis = 2_000L,
                note = "Old server note",
                syncStatus = "SYNCED",
                localRevision = 2L
            )
            dao.upsertAll(listOf(pendingLocal, syncedLocal))

            dao.mergeRemoteMeals(
                listOf(
                    pendingLocal.copy(note = "Stale remote note", syncStatus = "SYNCED", localRevision = 1L),
                    syncedLocal.copy(note = "Fresh remote note", syncStatus = "SYNCED", localRevision = 1L)
                )
            )

            assertEquals("Edited locally", dao.getMealByClientId("meal-pending")?.note)
            assertEquals(3L, dao.getMealByClientId("meal-pending")?.localRevision)
            assertEquals("Fresh remote note", dao.getMealByClientId("meal-synced")?.note)
            assertEquals(2L, dao.getMealByClientId("meal-synced")?.localRevision)
        } finally {
            dao.close()
        }
    }

    @Test
    fun `daily_hydration table persists and increments water intake`() = runTest {
        val dao = SqliteMealDao(dbPath = ":memory:")
        try {
            assertEquals(0, dao.getWaterIntakeMl("2026-11-08"))

            val afterFirstGlass = dao.addWaterIntakeMl("2026-11-08", 250)
            assertEquals(250, afterFirstGlass)
            assertEquals(250, dao.getWaterIntakeMl("2026-11-08"))

            dao.setWaterIntakeMl("2026-11-09", 750)
            val map = dao.observeWaterIntakeMap().first()
            assertEquals(250, map["2026-11-08"])
            assertEquals(750, map["2026-11-09"])

            dao.clearWaterIntake()
            assertTrue(dao.observeWaterIntakeMap().first().isEmpty())
        } finally {
            dao.close()
        }
    }

    @Test
    fun `PRAGMA foreign_keys is enabled and ON DELETE CASCADE removes child meal_items`() = runTest {
        val dao = SqliteMealDao(dbPath = ":memory:")
        try {
            assertTrue(dao.isForeignKeysEnabled(), "PRAGMA foreign_keys must be enabled on the SQLiteConnection")

            dao.upsertMeal(
                MealEntity(
                    clientId = "meal-cascade",
                    timestampEpochMillis = 1_000L,
                    rawInput = "Eggs",
                    openingText = "Logged",
                    items = listOf(
                        MealItemEntity(
                            id = "i1",
                            name = "Egg",
                            emoji = "🥚",
                            portionDescription = "2 large",
                            grams = 100,
                            calories = 140,
                            proteinGrams = 12.0,
                            carbsGrams = 1.0,
                            fatGrams = 10.0
                        )
                    ),
                    totalCalories = 140,
                    totalProteinGrams = 12.0,
                    totalCarbsGrams = 1.0,
                    totalFatGrams = 10.0,
                    totalWaterMl = 0,
                    coachTip = "Tip"
                )
            )
            assertEquals(1, dao.countMealItems())

            // clearAll() deletes only from `meals`; ON DELETE CASCADE must delete `meal_items`
            dao.clearAll()
            assertEquals(0, dao.countMealItems())
        } finally {
            dao.close()
        }
    }

    @Test
    fun `concurrent reads and transactional writes are serialized without nested transaction errors`() = runTest {
        val dao = SqliteMealDao(dbPath = ":memory:")
        try {
            val jobs = (1..24).map { idx ->
                async(Dispatchers.Default) {
                    val clientId = "meal-$idx"
                    dao.upsertMeal(
                        MealEntity(
                            clientId = clientId,
                            timestampEpochMillis = idx * 1_000L,
                            rawInput = "Meal $idx",
                            openingText = "Opening",
                            items = listOf(
                                MealItemEntity(
                                    id = "item-$idx",
                                    name = "Food $idx",
                                    emoji = "🥗",
                                    portionDescription = "1 bowl",
                                    grams = 100,
                                    calories = 200,
                                    proteinGrams = 10.0,
                                    carbsGrams = 20.0,
                                    fatGrams = 5.0
                                )
                            ),
                            totalCalories = 200,
                            totalProteinGrams = 10.0,
                            totalCarbsGrams = 20.0,
                            totalFatGrams = 5.0,
                            totalWaterMl = 0,
                            coachTip = "Tip"
                        )
                    )
                    dao.updateMeal(clientId) { it.copy(note = "Updated $idx", localRevision = it.localRevision + 1L) }
                    dao.addWaterIntakeMl("2026-11-08", 250)
                    dao.getAllMeals()
                }
            }
            jobs.awaitAll()

            assertEquals(24, dao.getAllMeals().size)
            assertEquals(24 * 250, dao.getWaterIntakeMl("2026-11-08"))
        } finally {
            dao.close()
        }
    }

    @Test
    fun `mergeRemoteMeals does not overwrite meal created after fetch started when maxRevisionByClientId is non-empty`() = runTest {
        val dao = SqliteMealDao(dbPath = ":memory:")
        try {
            val existingAtStart = MealEntity(
                clientId = "meal-existing",
                serverId = "srv-1",
                timestampEpochMillis = 1_000L,
                rawInput = "Toast",
                openingText = "Opening",
                items = emptyList(),
                totalCalories = 250,
                totalProteinGrams = 8.0,
                totalCarbsGrams = 30.0,
                totalFatGrams = 10.0,
                totalWaterMl = 0,
                coachTip = "Tip",
                syncStatus = "SYNCED",
                localRevision = 1L
            )
            dao.upsertMeal(existingAtStart)

            // Snapshot taken before network fetch started (only meal-existing was present)
            val revisionsAtStart = mapOf("meal-existing" to 1L)

            // While network fetch is in flight, a new meal is created, synced, and edited to revision 2
            val createdDuringFetch = existingAtStart.copy(
                clientId = "meal-new",
                serverId = "srv-2",
                timestampEpochMillis = 2_000L,
                totalCalories = 600,
                note = "Edited to rev 2",
                syncStatus = "SYNCED",
                localRevision = 2L
            )
            dao.upsertMeal(createdDuringFetch)

            // Stale remote payload arrives with old 300 kcal version of meal-new
            dao.mergeRemoteMeals(
                remoteMeals = listOf(
                    existingAtStart.copy(totalCalories = 275, note = "Updated from server"),
                    createdDuringFetch.copy(totalCalories = 300, note = "Stale rev 1 from server", localRevision = 1L)
                ),
                maxRevisionByClientId = revisionsAtStart
            )

            assertEquals(275, dao.getMealByClientId("meal-existing")?.totalCalories)
            assertEquals(600, dao.getMealByClientId("meal-new")?.totalCalories)
            assertEquals("Edited to rev 2", dao.getMealByClientId("meal-new")?.note)
            assertEquals(2L, dao.getMealByClientId("meal-new")?.localRevision)
        } finally {
            dao.close()
        }
    }

    @Test
    fun `daily_summaries table persists range replacements and clears on clearAll`() = runTest {
        val dao = SqliteMealDao(dbPath = ":memory:")
        try {
            dao.replaceDailySummariesInRange(
                fromDateIso = "2026-11-01",
                toDateIso = "2026-11-08",
                summaries = listOf(
                    DailySummaryEntity(
                        dateIso = "2026-11-07",
                        mealCount = 3,
                        totalCalories = 1850,
                        lastMealPreview = "Salmon bowl"
                    ),
                    DailySummaryEntity(
                        dateIso = "2026-11-08",
                        mealCount = 1,
                        totalCalories = 420,
                        lastMealPreview = "Oatmeal"
                    )
                )
            )

            val stored = dao.observeDailySummaries().first()
            assertEquals(2, stored.size)
            assertEquals("2026-11-08", stored[0].dateIso)
            assertEquals("2026-11-07", stored[1].dateIso)

            dao.clearAll()
            assertTrue(dao.observeDailySummaries().first().isEmpty())
        } finally {
            dao.close()
        }
    }
}

