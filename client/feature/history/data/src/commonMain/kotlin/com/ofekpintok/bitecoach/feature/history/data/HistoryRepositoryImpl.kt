package com.ofekpintok.bitecoach.feature.history.data

import com.ofekpintok.bitecoach.feature.feed.api.DailyThreadSummary
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryReader
import com.ofekpintok.bitecoach.feature.history.domain.HistoryRepository
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import com.ofekpintok.bitecoach.feature.profile.api.UserSummaryProvider
import kotlinx.coroutines.flow.Flow

internal class HistoryRepositoryImpl(
    private val mealHistoryReader: MealHistoryReader,
    private val userSummaryProvider: UserSummaryProvider
) : HistoryRepository {

    override fun observeDailySummaries(): Flow<List<DailyThreadSummary>> =
        mealHistoryReader.observeDailySummaries()

    override fun observeUserSummary(): Flow<UserSummary?> =
        userSummaryProvider.observeUserSummary()

    override suspend fun refreshHistory(days: Int): Result<Unit> =
        mealHistoryReader.refreshHistory(days)
}
