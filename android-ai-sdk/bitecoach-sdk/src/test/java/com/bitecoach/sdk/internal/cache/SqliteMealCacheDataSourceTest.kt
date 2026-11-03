package com.bitecoach.sdk.internal.cache

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SqliteMealCacheDataSourceTest {

    private lateinit var dbFile: File
    private lateinit var dbHelper: MealCacheDbHelper
    private lateinit var dataSource: SqliteMealCacheDataSource

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        dbFile = File(context.noBackupFilesDir, "test_meal_cache.db")
        if (dbFile.exists()) {
            dbFile.delete()
        }
        dbHelper = MealCacheDbHelper(context, dbFile.absolutePath)
        dataSource = SqliteMealCacheDataSource(dbHelper)
    }

    @After
    fun tearDown() {
        dbHelper.close()
        if (dbFile.exists()) {
            dbFile.delete()
        }
    }

    private fun entity(
        key: String = "key-1",
        prompt: String = "i ate 200g rice",
        payloadJson: String = """{"opening_text":"Got it!","items":[{"name":"rice","emoji":"🍚","qty":"200g","grams":200,"cal":260,"pro":5.0,"carb":56.0,"fat":1.0,"water":130}],"coach_tip":"Nice"}""",
        createdAt: Long = 1000L,
        lastAccessedAt: Long = 1000L,
        hitCount: Int = 1
    ) = CachedMealEntity(
        cacheKey = key,
        prompt = prompt,
        payloadJson = payloadJson,
        createdAt = createdAt,
        lastAccessedAt = lastAccessedAt,
        hitCount = hitCount
    )

    @Test
    fun getReturnsNullWhenKeyDoesNotExist() {
        assertNull(dataSource.get("non-existent"))
    }

    @Test
    fun upsertInsertsNewEntityAndGetRetrievesIt() {
        val expected = entity()
        dataSource.upsert(expected)

        val actual = dataSource.get("key-1")
        assertEquals(expected, actual)
        assertEquals(1, dataSource.count())
    }

    @Test
    fun upsertReplacesExistingEntityWithSameKey() {
        dataSource.upsert(entity(key = "key-1", lastAccessedAt = 1000L, hitCount = 1))
        val updated = entity(key = "key-1", lastAccessedAt = 2000L, hitCount = 5)
        dataSource.upsert(updated)

        assertEquals(1, dataSource.count())
        assertEquals(updated, dataSource.get("key-1"))
    }

    @Test
    fun touchUpdatesLastAccessedAtAndIncrementsHitCount() {
        dataSource.upsert(entity(key = "key-1", createdAt = 1000L, lastAccessedAt = 1000L, hitCount = 1))

        dataSource.touch("key-1", accessedAt = 5000L)

        val actual = dataSource.get("key-1")
        assertNotNull(actual)
        assertEquals(1000L, actual?.createdAt)
        assertEquals(5000L, actual?.lastAccessedAt)
        assertEquals(2, actual?.hitCount)
    }

    @Test
    fun deleteRemovesOnlyTargetKey() {
        dataSource.upsert(entity(key = "key-1"))
        dataSource.upsert(entity(key = "key-2"))

        dataSource.delete("key-1")

        assertNull(dataSource.get("key-1"))
        assertNotNull(dataSource.get("key-2"))
        assertEquals(1, dataSource.count())
    }

    @Test
    fun deleteOlderThanRemovesOnlyEntriesBeforeCutoff() {
        dataSource.upsert(entity(key = "old-1", lastAccessedAt = 1000L))
        dataSource.upsert(entity(key = "old-2", lastAccessedAt = 1999L))
        dataSource.upsert(entity(key = "fresh-1", lastAccessedAt = 2000L))
        dataSource.upsert(entity(key = "fresh-2", lastAccessedAt = 3000L))

        dataSource.deleteOlderThan(cutoffMillis = 2000L)

        assertNull(dataSource.get("old-1"))
        assertNull(dataSource.get("old-2"))
        assertNotNull(dataSource.get("fresh-1"))
        assertNotNull(dataSource.get("fresh-2"))
        assertEquals(2, dataSource.count())
    }

    @Test
    fun trimToSizeEvictsLeastRecentlyAccessedEntriesWhenOverLimit() {
        dataSource.upsert(entity(key = "k1", lastAccessedAt = 100L))
        dataSource.upsert(entity(key = "k2", lastAccessedAt = 400L))
        dataSource.upsert(entity(key = "k3", lastAccessedAt = 200L))
        dataSource.upsert(entity(key = "k4", lastAccessedAt = 300L))

        dataSource.trimToSize(maxEntries = 2)

        assertEquals(2, dataSource.count())
        assertNull(dataSource.get("k1"))
        assertNull(dataSource.get("k3"))
        assertNotNull(dataSource.get("k4"))
        assertNotNull(dataSource.get("k2"))
    }

    @Test
    fun trimToSizeDoesNothingWhenCountIsWithinLimit() {
        dataSource.upsert(entity(key = "k1", lastAccessedAt = 100L))
        dataSource.upsert(entity(key = "k2", lastAccessedAt = 200L))

        dataSource.trimToSize(maxEntries = 3)

        assertEquals(2, dataSource.count())
        assertNotNull(dataSource.get("k1"))
        assertNotNull(dataSource.get("k2"))
    }

    @Test
    fun clearRemovesAllEntries() {
        dataSource.upsert(entity(key = "k1"))
        dataSource.upsert(entity(key = "k2"))

        dataSource.clear()

        assertEquals(0, dataSource.count())
        assertNull(dataSource.get("k1"))
        assertNull(dataSource.get("k2"))
    }

    @Test
    fun onUpgradeDropsAndRecreatesTableCleanly() {
        dataSource.upsert(entity(key = "k1"))
        assertEquals(1, dataSource.count())

        dbHelper.onUpgrade(dbHelper.writableDatabase, 1, 2)

        assertEquals(0, dataSource.count())
        dataSource.upsert(entity(key = "k2"))
        assertEquals(1, dataSource.count())
    }
}
