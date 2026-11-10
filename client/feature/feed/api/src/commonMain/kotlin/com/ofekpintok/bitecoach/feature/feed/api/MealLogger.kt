package com.ofekpintok.bitecoach.feature.feed.api

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

public interface MealLogger {
    public val loggedMealDates: Flow<LocalDate>
    public val isParsing: Flow<Boolean> get() = flowOf(false)
    public suspend fun logFromText(rawText: String): Result<Unit>
    public suspend fun addWaterGlass(): Result<Unit>
}
