package com.bitecoach.sdk.internal.cache

import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.api.models.MealItem
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class DefaultMealCacheRepositoryTest {

    private val dataSource = mockk<MealCacheDataSource>(relaxed = true)
    private val keyGenerator = CacheKeyGenerator { prompt -> "key:$prompt" }
    private var currentTimeMillis: Long = 1_000_000L
    private val clock = Clock { currentTimeMillis }

    private lateinit var repository: DefaultMealCacheRepository

    private val sampleMealData = MealData(
        items = listOf(
            MealItem("rice", "200g", 200, 260, 5, 56, 1, 130),
            MealItem("chicken", "150g", 150, 248, 46, 0, 5, 95)
        ),
        calories = 508,
        protein = 51,
        carbs = 56,
        fat = 6,
        water = 225
    )

    private val sampleItemsJson =
        """[{"name":"rice","qty":"200g","grams":200,"cal":260,"pro":5,"carb":56,"fat":1,"water":130},{"name":"chicken","qty":"150g","grams":150,"cal":248,"pro":46,"carb":0,"fat":5,"water":95}]"""

    @Before
    fun setUp() {
        repository = DefaultMealCacheRepository(
            dataSource = dataSource,
            keyGenerator = keyGenerator,
            clock = clock
        )
    }

    @Test
    fun getReturnsNullOnCacheMiss() = runTest {
        every { dataSource.get("key:i ate 200g rice") } returns null

        val result = repository.get("i ate 200g rice")

        assertNull(result)
    }

    @Test
    fun getReturnsMealDataWithRecomputedTotalsAndTouchesEntryOnCacheHit() = runTest {
        val storedEntity = CachedMealEntity(
            cacheKey = "key:i ate 200g rice",
            prompt = "i ate 200g rice",
            itemsJson = sampleItemsJson,
            createdAt = currentTimeMillis - 10_000L,
            lastAccessedAt = currentTimeMillis - 5_000L,
            hitCount = 1
        )
        every { dataSource.get("key:i ate 200g rice") } returns storedEntity

        val result = repository.get("i ate 200g rice")

        assertEquals(sampleMealData, result)
        verify(exactly = 1) { dataSource.touch("key:i ate 200g rice", currentTimeMillis) }
    }

    @Test
    fun getTrimsLeadingAndTrailingWhitespaceFromPrompt() = runTest {
        val storedEntity = CachedMealEntity(
            cacheKey = "key:i ate 200g rice",
            prompt = "i ate 200g rice",
            itemsJson = sampleItemsJson,
            createdAt = currentTimeMillis,
            lastAccessedAt = currentTimeMillis,
            hitCount = 1
        )
        every { dataSource.get("key:i ate 200g rice") } returns storedEntity

        val result = repository.get("   i ate 200g rice  \n ")

        assertEquals(sampleMealData, result)
        verify(exactly = 1) { dataSource.touch("key:i ate 200g rice", currentTimeMillis) }
    }

    @Test
    fun getDeletesEntryAndReturnsNullWhenExpiredPastTtl() = runTest {
        val expiredEntity = CachedMealEntity(
            cacheKey = "key:i ate 200g rice",
            prompt = "i ate 200g rice",
            itemsJson = sampleItemsJson,
            createdAt = currentTimeMillis - MealCacheConstants.TTL_MILLIS - 5_000L,
            lastAccessedAt = currentTimeMillis - MealCacheConstants.TTL_MILLIS - 1L,
            hitCount = 3
        )
        every { dataSource.get("key:i ate 200g rice") } returns expiredEntity

        val result = repository.get("i ate 200g rice")

        assertNull(result)
        verify(exactly = 1) { dataSource.delete("key:i ate 200g rice") }
        verify(exactly = 0) { dataSource.touch(any(), any()) }
    }

    @Test
    fun getReturnsNullWhenPromptIsBlank() = runTest {
        val result = repository.get("   \t\n  ")

        assertNull(result)
        verify(exactly = 0) { dataSource.get(any()) }
    }

    @Test
    fun getDeletesCorruptedJsonEntryAndReturnsNullWithoutThrowing() = runTest {
        val corruptedEntity = CachedMealEntity(
            cacheKey = "key:i ate 200g rice",
            prompt = "i ate 200g rice",
            itemsJson = "{not-valid-json",
            createdAt = currentTimeMillis,
            lastAccessedAt = currentTimeMillis,
            hitCount = 1
        )
        every { dataSource.get("key:i ate 200g rice") } returns corruptedEntity

        val result = repository.get("i ate 200g rice")

        assertNull(result)
        verify(exactly = 1) { dataSource.delete("key:i ate 200g rice") }
    }

    @Test
    fun getSwallowsDataSourceExceptionsAndReturnsNull() = runTest {
        every { dataSource.get(any()) } throws RuntimeException("SQLite disk I/O error")

        val result = repository.get("i ate 200g rice")

        assertNull(result)
    }

    @Test
    fun putStoresEntitySweepsExpiredEntriesAndTrimsToMaxEntries() = runTest {
        val entitySlot = slot<CachedMealEntity>()
        every { dataSource.upsert(capture(entitySlot)) } just runs

        repository.put("  i ate 200g rice ", sampleMealData)

        val saved = entitySlot.captured
        assertEquals("key:i ate 200g rice", saved.cacheKey)
        assertEquals("i ate 200g rice", saved.prompt)
        assertEquals(currentTimeMillis, saved.createdAt)
        assertEquals(currentTimeMillis, saved.lastAccessedAt)
        assertEquals(1, saved.hitCount)
        verify(exactly = 1) { dataSource.deleteOlderThan(currentTimeMillis - MealCacheConstants.TTL_MILLIS) }
        verify(exactly = 1) { dataSource.trimToSize(MealCacheConstants.MAX_ENTRIES) }
    }

    @Test
    fun putSkipsStoringWhenPromptExceedsMaxLength() = runTest {
        val overlyLongPrompt = "a".repeat(MealCacheConstants.MAX_PROMPT_LENGTH + 1)

        repository.put(overlyLongPrompt, sampleMealData)

        verify(exactly = 0) { dataSource.upsert(any()) }
    }

    @Test
    fun putSkipsStoringWhenPromptIsBlank() = runTest {
        repository.put("   ", sampleMealData)

        verify(exactly = 0) { dataSource.upsert(any()) }
    }

    @Test
    fun putSwallowsDataSourceExceptionsWithoutThrowing() = runTest {
        every { dataSource.upsert(any()) } throws RuntimeException("Database full")

        repository.put("i ate 200g rice", sampleMealData)
    }

    @Test
    fun clearDelegatesToDataSourceAndSwallowsExceptions() = runTest {
        every { dataSource.clear() } throws RuntimeException("Disk error")

        repository.clear()

        verify(exactly = 1) { dataSource.clear() }
    }
}
