package com.ofekpintok.bitecoach.feature.stats.presentation

import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange

public data class StatsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val selectedRange: StatsRange = StatsRange.SEVEN_DAYS,
    val selectedMetric: StatsMetric = StatsMetric.CALORIES,
    val chart: ChartUiModel? = null,
    val errorMessage: String? = null,
)

public data class ChartUiModel(
    val points: List<ChartPointUi>,
    val goalValue: Double,
    val unit: String,
)

public data class ChartPointUi(
    val label: String,
    val value: Double,
    val dateIso: String,
)

public sealed interface StatsAction {
    public data class SelectRange(val range: StatsRange) : StatsAction
    public data class SelectMetric(val metric: StatsMetric) : StatsAction
    public data object Refresh : StatsAction
}

public sealed interface StatsEffect {
    public data class ShowSnackbar(val message: String) : StatsEffect
}
