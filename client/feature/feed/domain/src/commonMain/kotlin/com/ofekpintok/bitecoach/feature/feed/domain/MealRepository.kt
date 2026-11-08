package com.ofekpintok.bitecoach.feature.feed.domain

import com.ofekpintok.bitecoach.core.model.MacroNutrients
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

public interface MealRepository {
    public fun observeDailyLog(date: LocalDate): Flow<DailyLog>
    public suspend fun refresh(date: LocalDate): Result<Unit>
    public suspend fun saveOptimisticMeal(meal: Meal): Result<Meal>
    public suspend fun updateMealPortions(
        clientId: String,
        updatedItems: List<MealItem>,
        updatedTotals: MacroNutrients
    ): Result<Meal>
    public suspend fun updateMealNote(clientId: String, note: String?): Result<Meal>
    public suspend fun syncPendingMeal(clientId: String): Result<Meal>
    public suspend fun getMealByClientId(clientId: String): Meal?
    public suspend fun clearLocalMeals()
}

public interface HydrationRepository {
    public fun observeWaterIntakeMl(date: LocalDate): Flow<Int>
    public suspend fun addGlass(date: LocalDate? = null): Result<Int>
    public suspend fun clearLocalHydration()
}
