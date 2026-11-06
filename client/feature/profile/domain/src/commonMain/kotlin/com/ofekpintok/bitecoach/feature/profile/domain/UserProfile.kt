package com.ofekpintok.bitecoach.feature.profile.domain

import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary

public enum class BiologicalSex {
    FEMALE,
    MALE,
    OTHER
}

public enum class ActivityLevel(public val multiplier: Double) {
    SEDENTARY(1.2),
    LIGHTLY_ACTIVE(1.375),
    MODERATELY_ACTIVE(1.55),
    VERY_ACTIVE(1.725),
    EXTRA_ACTIVE(1.9)
}

public enum class TargetObjective(public val calorieDelta: Int) {
    LOSE(-500),
    MAINTAIN(0),
    GAIN(300)
}

public data class BodyMetrics(
    val sex: BiologicalSex,
    val ageYears: Int,
    val heightCm: Int,
    val weightKg: Double,
    val activityLevel: ActivityLevel,
    val objective: TargetObjective
)

public data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val dailyGoals: DailyGoals,
    val bodyMetrics: BodyMetrics? = null,
    val goalsConfigured: Boolean = true
) {
    public fun toUserSummary(): UserSummary = UserSummary(
        id = id,
        name = name,
        email = email
    )
}
