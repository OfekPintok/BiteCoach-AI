package com.ofekpintok.bitecoach.feature.stats.data

import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsPoint
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.domain.StatsTrends
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class StatsDto(
    @SerialName("range") val range: String,
    @SerialName("series") val series: List<StatsSeriesPointDto> = emptyList(),
    @SerialName("goals") val goals: StatsGoalsDto = StatsGoalsDto(),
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

internal fun StatsDto.toDomain(range: StatsRange): StatsTrends {
    val caloriesPoints = series.map { StatsPoint(it.date, it.calories) }
    val proteinPoints = series.map { StatsPoint(it.date, it.protein) }
    val carbsPoints = series.map { StatsPoint(it.date, it.carbs) }
    val fatPoints = series.map { StatsPoint(it.date, it.fat) }
    val waterPoints = series.map { StatsPoint(it.date, it.waterMl) }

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
    )
}
