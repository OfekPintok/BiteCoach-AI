package com.ofekpintok.bitecoach.feature.stats.presentation

import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.domain.StatsTrends
import kotlinx.datetime.LocalDate

internal object StatsChartMapper {

    fun map(
        trends: StatsTrends?,
        metric: StatsMetric,
        range: StatsRange,
    ): ChartUiModel? {
        if (trends == null) return null
        val rawPoints = trends.metricPoints[metric].orEmpty()
        val goalValue = trends.goals[metric] ?: 0.0
        val unit = when (metric) {
            StatsMetric.CALORIES -> "kcal"
            StatsMetric.PROTEIN -> "g"
            StatsMetric.CARBS -> "g"
            StatsMetric.FAT -> "g"
            StatsMetric.WATER -> "ml"
        }

        val pointsUi = rawPoints.map { pt ->
            val parsed = runCatching { LocalDate.parse(pt.dateIso) }.getOrNull()
            val label = formatLabel(pt.dateIso, range)
            ChartPointUi(
                label = label,
                value = pt.value,
                dateIso = pt.dateIso,
                dayOfWeek = parsed?.dayOfWeek,
            )
        }

        return ChartUiModel(
            points = pointsUi,
            goalValue = goalValue,
            unit = unit,
        )
    }

    private fun formatLabel(dateIso: String, range: StatsRange): String {
        val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return dateIso
        return when (range) {
            StatsRange.SEVEN_DAYS -> {
                when (parsed.dayOfWeek.name) {
                    "MONDAY" -> "Mon"
                    "TUESDAY" -> "Tue"
                    "WEDNESDAY" -> "Wed"
                    "THURSDAY" -> "Thu"
                    "FRIDAY" -> "Fri"
                    "SATURDAY" -> "Sat"
                    "SUNDAY" -> "Sun"
                    else -> "${parsed.day}"
                }
            }
            StatsRange.THIRTY_DAYS -> "${parsed.day}/${parsed.month.ordinal + 1}"
        }
    }
}
