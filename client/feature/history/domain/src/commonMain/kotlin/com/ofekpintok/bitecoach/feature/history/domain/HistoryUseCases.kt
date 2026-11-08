package com.ofekpintok.bitecoach.feature.history.domain

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

public class ObserveDailyThreadsUseCase(
    private val repository: HistoryRepository,
    private val clock: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider
) {
    public operator fun invoke(): Flow<List<DailyThreadItem>> =
        repository.observeDailySummaries().map { summaries ->
            val timeZone = timeZoneProvider.currentTimeZone()
            val today = Instant.fromEpochMilliseconds(clock.nowEpochMillis())
                .toLocalDateTime(timeZone)
                .date
            val yesterday = today.minus(1, DateTimeUnit.DAY)

            val byDate = summaries.associateBy { it.date }
            val todaySummary = byDate[today]
            val todayItem = DailyThreadItem(
                date = today,
                isToday = true,
                isYesterday = false,
                mealCount = todaySummary?.mealCount ?: 0,
                totalCalories = todaySummary?.totalCalories ?: 0,
                lastMealPreview = todaySummary?.lastMealPreview
            )

            val pastItems = summaries
                .filter { it.date < today && it.mealCount > 0 }
                .sortedByDescending { it.date }
                .map { summary ->
                    DailyThreadItem(
                        date = summary.date,
                        isToday = false,
                        isYesterday = summary.date == yesterday,
                        mealCount = summary.mealCount,
                        totalCalories = summary.totalCalories,
                        lastMealPreview = summary.lastMealPreview
                    )
                }

            listOf(todayItem) + pastItems
        }
}

public class ObserveHistoryUserSummaryUseCase(
    private val repository: HistoryRepository
) {
    public operator fun invoke(): Flow<UserSummary?> = repository.observeUserSummary()
}

public class RefreshHistoryThreadsUseCase(
    private val repository: HistoryRepository
) {
    public suspend operator fun invoke(days: Int = HistoryRepository.DEFAULT_HISTORY_DAYS): Result<Unit> =
        repository.refreshHistory(days)
}
