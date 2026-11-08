package com.ofekpintok.bitecoach.feature.feed.api

public interface MealLogger {
    public suspend fun logFromText(rawText: String): Result<Unit>
    public suspend fun addWaterGlass(): Result<Unit>
}
