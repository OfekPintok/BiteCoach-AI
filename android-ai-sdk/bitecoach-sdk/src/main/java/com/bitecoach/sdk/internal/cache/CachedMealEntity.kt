package com.bitecoach.sdk.internal.cache

internal data class CachedMealEntity(
    val cacheKey: String,
    val prompt: String,
    val payloadJson: String,
    val createdAt: Long,
    val lastAccessedAt: Long,
    val hitCount: Int
)
