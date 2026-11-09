package com.ofekpintok.bitecoach.feature.feed.api

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

public interface MealLogger {
    public val loggedMealDates: Flow<LocalDate>
    public suspend fun logFromText(rawText: String): Result<Unit>
    public suspend fun addWaterGlass(): Result<Unit>
}
