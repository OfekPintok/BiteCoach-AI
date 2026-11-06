package com.ofekpintok.bitecoach.feature.profile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DailyGoalsDto(
    @SerialName("calories") val calories: Int? = null,
    @SerialName("proteinGrams") val proteinGrams: Double? = null,
    @SerialName("carbsGrams") val carbsGrams: Double? = null,
    @SerialName("fatGrams") val fatGrams: Double? = null,
    @SerialName("waterMl") val waterMl: Int? = null
)

@Serializable
internal data class BodyMetricsDto(
    @SerialName("sex") val sex: String,
    @SerialName("ageYears") val ageYears: Int,
    @SerialName("heightCm") val heightCm: Int,
    @SerialName("weightKg") val weightKg: Double,
    @SerialName("activityLevel") val activityLevel: String,
    @SerialName("objective") val objective: String
)

@Serializable
internal data class UserDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("email") val email: String,
    @SerialName("dailyGoals") val dailyGoals: DailyGoalsDto? = null,
    @SerialName("bodyMetrics") val bodyMetrics: BodyMetricsDto? = null,
    @SerialName("goalsConfigured") val goalsConfigured: Boolean = true
)

@Serializable
internal data class UpdateGoalsRequestDto(
    @SerialName("dailyGoals") val dailyGoals: DailyGoalsDto,
    @SerialName("bodyMetrics") val bodyMetrics: BodyMetricsDto? = null
)
