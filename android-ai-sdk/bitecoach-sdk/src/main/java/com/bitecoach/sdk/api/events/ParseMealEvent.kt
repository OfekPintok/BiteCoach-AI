package com.bitecoach.sdk.api.events

import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MealData

public interface ParseMealEvent {
    public data class StatusUpdate(val message: String) : ParseMealEvent
    public data class Result(val mealData: MealData) : ParseMealEvent
    public data class Error(val exception: BiteCoachException) : ParseMealEvent
}