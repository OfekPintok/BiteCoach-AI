package com.ofekpintok.bitecoach.feature.stats.domain

public enum class StatsRange {
    SEVEN_DAYS,
    THIRTY_DAYS
}

public enum class StatsMetric {
    CALORIES,
    PROTEIN,
    CARBS,
    FAT,
    WATER
}

public data class StatsPoint(
    val dateIso: String,
    val value: Double,
)

public enum class StreakTier {
    NONE,
    BRONZE,
    SILVER,
    GOLD
}

public data class StreakSummary(
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val isTodayCompleted: Boolean,
)

public data class StreaksInfo(
    val bronze: StreakSummary,
    val silver: StreakSummary,
    val gold: StreakSummary,
)

public data class DayActivity(
    val dateIso: String,
    val highestTier: StreakTier,
    val isToday: Boolean,
)

public data class StatsStreaksData(
    val streaks: StreaksInfo,
    val activityStrip: List<DayActivity>,
)

public data class DailyMetricRecord(
    val dateIso: String,
    val calories: Double,
    val waterMl: Double,
    val hasEntry: Boolean,
)

public data class Badge(
    val id: String,
    val tier: StreakTier,
    val title: String,
    val description: String,
    val isUnlocked: Boolean,
    val currentProgress: Int,
    val target: Int,
)

public data class StatsTrends(
    val range: StatsRange,
    val metricPoints: Map<StatsMetric, List<StatsPoint>>,
    val goals: Map<StatsMetric, Double>,
    val streaks: StreaksInfo? = null,
    val activityStrip: List<DayActivity> = emptyList(),
    val badges: List<Badge> = emptyList(),
)
