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

public data class StatsTrends(
    val range: StatsRange,
    val metricPoints: Map<StatsMetric, List<StatsPoint>>,
    val goals: Map<StatsMetric, Double>,
)
