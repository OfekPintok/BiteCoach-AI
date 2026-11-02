package com.bitecoach.sdk.internal.cache

internal interface MealCacheDataSource {
    fun get(cacheKey: String): CachedMealEntity?
    fun upsert(entity: CachedMealEntity)
    fun touch(cacheKey: String, accessedAt: Long)
    fun delete(cacheKey: String)
    fun deleteOlderThan(cutoffMillis: Long)
    fun trimToSize(maxEntries: Int)
    fun count(): Int
    fun clear()
}
