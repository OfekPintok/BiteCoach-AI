package com.ofekpintok.bitecoach.feature.suggestions.domain

import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import kotlinx.coroutines.flow.Flow

public interface SuggestionsRepository {
    public fun observeRecentMeals(days: Int = 14): Flow<List<MealHistoryEntry>>
    public fun observeTodayWaterIntakeMl(): Flow<Int>
    public fun observeDailyGoals(): Flow<DailyGoals?>
    public fun getDefaultSuggestionsForSlot(slot: MealSlot): List<QuickSuggestion>
}
