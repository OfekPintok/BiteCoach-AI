package com.bitecoach.sdk.internal.cache

internal object MealCacheConstants {
    const val VERSION: Int = 1
    const val MAX_ENTRIES: Int = 300
    const val TTL_MILLIS: Long = 30L * 24 * 60 * 60 * 1000 // 30 days
    const val MAX_PROMPT_LENGTH: Int = 500
    const val DB_NAME: String = "bitecoach_meal_cache.db"
}
