package com.ofekpintok.bitecoach.feature.history.domain

import com.ofekpintok.bitecoach.feature.feed.api.DailyThreadSummary
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

public data class DailyThreadItem(
    val date: LocalDate,
    val isToday: Boolean,
    val isYesterday: Boolean,
    val mealCount: Int,
    val totalCalories: Int,
    val lastMealPreview: String?
)

public interface HistoryRepository {
    public fun observeDailySummaries(): Flow<List<DailyThreadSummary>>
    public fun observeUserSummary(): Flow<UserSummary?>
    public suspend fun refreshHistory(days: Int = DEFAULT_HISTORY_DAYS): Result<Unit>

    public companion object {
        public const val DEFAULT_HISTORY_DAYS: Int = 30
    }
}
