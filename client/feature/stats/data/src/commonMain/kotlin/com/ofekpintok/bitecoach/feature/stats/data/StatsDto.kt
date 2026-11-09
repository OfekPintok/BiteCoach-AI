package com.ofekpintok.bitecoach.feature.stats.data

import com.ofekpintok.bitecoach.feature.stats.domain.DayActivity
import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsPoint
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.domain.StatsTrends
import com.ofekpintok.bitecoach.feature.stats.domain.StreakSummary
import com.ofekpintok.bitecoach.feature.stats.domain.StreakTier
import com.ofekpintok.bitecoach.feature.stats.domain.StreaksInfo
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class StatsDto(
    @SerialName("range") val range: String,
    @SerialName("series") val series: List<StatsSeriesPointDto> = emptyList(),
    @SerialName("goals") val goals: StatsGoalsDto = StatsGoalsDto(),
    @SerialName("streaks") val streaks: StatsStreaksDto? = null,
    @SerialName("activityStrip") val activityStrip: List<StatsDayActivityDto> = emptyList(),
)

@Serializable
internal data class StatsSeriesPointDto(
    @SerialName("date") val date: String,
    @SerialName("calories") val calories: Double = 0.0,
    @SerialName("protein") val protein: Double = 0.0,
    @SerialName("carbs") val carbs: Double = 0.0,
    @SerialName("fat") val fat: Double = 0.0,
    @SerialName("waterMl") val waterMl: Double = 0.0,
)

@Serializable
internal data class StatsGoalsDto(
    @SerialName("calories") val calories: Double = 0.0,
    @SerialName("protein") val protein: Double = 0.0,
    @SerialName("carbs") val carbs: Double = 0.0,
    @SerialName("fat") val fat: Double = 0.0,
    @SerialName("waterMl") val waterMl: Double = 0.0,
)

@Serializable
internal data class StatsStreaksDto(
    @SerialName("bronze") val bronze: StatsStreakSummaryDto = StatsStreakSummaryDto(),
    @SerialName("silver") val silver: StatsStreakSummaryDto = StatsStreakSummaryDto(),
    @SerialName("gold") val gold: StatsStreakSummaryDto = StatsStreakSummaryDto(),
)

@Serializable
internal data class StatsStreakSummaryDto(
    @SerialName("currentStreakDays") val currentStreakDays: Int = 0,
    @SerialName("bestStreakDays") val bestStreakDays: Int = 0,
    @SerialName("isTodayCompleted") val isTodayCompleted: Boolean = false,
)

@Serializable
internal data class StatsDayActivityDto(
    @SerialName("date") val date: String,
    @SerialName("highestTier") val highestTier: String = "NONE",
    @SerialName("isToday") val isToday: Boolean = false,
)

internal fun StatsDto.toDomain(range: StatsRange): StatsTrends {
    val caloriesPoints = series.map { StatsPoint(it.date, it.calories) }
    val proteinPoints = series.map { StatsPoint(it.date, it.protein) }
    val carbsPoints = series.map { StatsPoint(it.date, it.carbs) }
    val fatPoints = series.map { StatsPoint(it.date, it.fat) }
    val waterPoints = series.map { StatsPoint(it.date, it.waterMl) }

    val domainStreaks = streaks?.let {
        StreaksInfo(
            bronze = StreakSummary(it.bronze.currentStreakDays, it.bronze.bestStreakDays, it.bronze.isTodayCompleted),
            silver = StreakSummary(it.silver.currentStreakDays, it.silver.bestStreakDays, it.silver.isTodayCompleted),
            gold = StreakSummary(it.gold.currentStreakDays, it.gold.bestStreakDays, it.gold.isTodayCompleted),
        )
    }

    val domainStrip = activityStrip.map {
        DayActivity(
            dateIso = it.date,
            highestTier = runCatching { StreakTier.valueOf(it.highestTier.uppercase()) }.getOrDefault(StreakTier.NONE),
            isToday = it.isToday,
        )
    }

    return StatsTrends(
        range = range,
        metricPoints = mapOf(
            StatsMetric.CALORIES to caloriesPoints,
            StatsMetric.PROTEIN to proteinPoints,
            StatsMetric.CARBS to carbsPoints,
            StatsMetric.FAT to fatPoints,
            StatsMetric.WATER to waterPoints,
        ),
        goals = mapOf(
            StatsMetric.CALORIES to goals.calories,
            StatsMetric.PROTEIN to goals.protein,
            StatsMetric.CARBS to goals.carbs,
            StatsMetric.FAT to goals.fat,
            StatsMetric.WATER to goals.waterMl,
        ),
        streaks = domainStreaks,
        activityStrip = domainStrip,
    )
}
