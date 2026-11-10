package com.ofekpintok.bitecoach.feature.feed.api

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

public interface MealHistoryReader {
    public fun observeMeals(startDate: LocalDate, endDate: LocalDate): Flow<List<MealHistoryEntry>>
    public fun observeDailyWaterIntakeMl(date: LocalDate): Flow<Int> = kotlinx.coroutines.flow.flowOf(0)
    public fun observeDailyWater(startDate: LocalDate, endDate: LocalDate): Flow<Map<LocalDate, Int>> = kotlinx.coroutines.flow.flowOf(emptyMap())
    public fun observeDailySummaries(): Flow<List<DailyThreadSummary>>
    public suspend fun refreshHistory(days: Int = 14): Result<Unit>
}

public fun interface FeedCacheCleaner {
    public suspend fun clearFeedCache()
}
