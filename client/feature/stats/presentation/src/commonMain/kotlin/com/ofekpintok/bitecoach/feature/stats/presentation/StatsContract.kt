package com.ofekpintok.bitecoach.feature.stats.presentation

import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.domain.StreakTier
import kotlinx.datetime.DayOfWeek

public data class StatsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val selectedRange: StatsRange = StatsRange.SEVEN_DAYS,
    val selectedMetric: StatsMetric = StatsMetric.CALORIES,
    val chart: ChartUiModel? = null,
    val streaks: StreaksUiModel? = null,
    val activityStrip: List<DayActivityUi> = emptyList(),
    val badges: List<BadgeUiModel> = emptyList(),
    val errorMessage: String? = null,
)

public data class BadgeUiModel(
    val id: String,
    val tier: StreakTier,
    val title: String,
    val description: String,
    val isUnlocked: Boolean,
    val currentProgress: Int,
    val target: Int,
    val progressFraction: String,
    val progressPercent: Float,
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
    val dayOfWeek: DayOfWeek? = null,
)

public data class StreaksUiModel(
    val bronze: StreakCardUi,
    val silver: StreakCardUi,
    val gold: StreakCardUi,
)

public data class StreakCardUi(
    val tier: StreakTier,
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val isTodayCompleted: Boolean,
)

public data class DayActivityUi(
    val dateIso: String,
    val dayOfWeek: DayOfWeek?,
    val dayOfMonth: Int,
    val highestTier: StreakTier,
    val isToday: Boolean,
)

public sealed interface StatsAction {
    public data class SelectRange(val range: StatsRange) : StatsAction
    public data class SelectMetric(val metric: StatsMetric) : StatsAction
    public data object Refresh : StatsAction
    public data object ScreenAppeared : StatsAction
}

public sealed interface StatsEffect {
    public data class ShowSnackbar(val message: String) : StatsEffect
}
