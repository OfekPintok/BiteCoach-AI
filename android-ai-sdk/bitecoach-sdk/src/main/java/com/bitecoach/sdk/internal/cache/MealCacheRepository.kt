package com.bitecoach.sdk.internal.cache

import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.internal.network.models.ParseMealItemDto
import com.bitecoach.sdk.internal.network.models.ParseMealResponse
import kotlinx.serialization.json.Json

internal interface MealCacheRepository {
    suspend fun get(prompt: String): MealData?
    suspend fun put(prompt: String, mealData: MealData)
    suspend fun clear()
}

internal class DefaultMealCacheRepository(
    private val dataSource: MealCacheDataSource,
    private val keyGenerator: CacheKeyGenerator = Sha256CacheKeyGenerator(),
    private val clock: Clock = Clock.System,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : MealCacheRepository {

    override suspend fun get(prompt: String): MealData? {
        return try {
            val trimmed = prompt.trim()
            if (trimmed.isEmpty()) return null

            val key = keyGenerator.generateKey(trimmed)
            val entity = dataSource.get(key) ?: return null

            val now = clock.nowMillis()
            if (now - entity.lastAccessedAt > MealCacheConstants.TTL_MILLIS) {
                dataSource.delete(key)
                return null
            }

            val mealData = try {
                val dto = json.decodeFromString<ParseMealResponse>(entity.payloadJson)
                dto.toPublicModel()
            } catch (_: Exception) {
                dataSource.delete(key)
                return null
            }

            dataSource.touch(key, now)
            mealData
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun put(prompt: String, mealData: MealData) {
        try {
            val trimmed = prompt.trim()
            if (trimmed.isEmpty() || trimmed.length > MealCacheConstants.MAX_PROMPT_LENGTH) {
                return
            }

            val key = keyGenerator.generateKey(trimmed)
            val now = clock.nowMillis()
            val responseDto = ParseMealResponse(
                openingText = mealData.openingText,
                items = mealData.items.map { item ->
                    ParseMealItemDto(
                        name = item.name,
                        emoji = item.emoji,
                        portionDescription = item.portionDescription,
                        grams = item.grams,
                        calories = item.calories,
                        protein = item.protein,
                        carbs = item.carbs,
                        fat = item.fat,
                        water = item.water
                    )
                },
                coachTip = mealData.coachTip
            )
            val payloadJson = json.encodeToString(responseDto)

            val entity = CachedMealEntity(
                cacheKey = key,
                prompt = trimmed,
                payloadJson = payloadJson,
                createdAt = now,
                lastAccessedAt = now,
                hitCount = 1
            )

            dataSource.upsert(entity)
            dataSource.deleteOlderThan(now - MealCacheConstants.TTL_MILLIS)
            dataSource.trimToSize(MealCacheConstants.MAX_ENTRIES)
        } catch (_: Exception) {
            // Cache write failures must never break meal parsing
        }
    }

    override suspend fun clear() {
        try {
            dataSource.clear()
        } catch (_: Exception) {
            // Best-effort clear
        }
    }
}

internal object NoOpMealCacheRepository : MealCacheRepository {
    override suspend fun get(prompt: String): MealData? = null
    override suspend fun put(prompt: String, mealData: MealData) = Unit
    override suspend fun clear() = Unit
}
