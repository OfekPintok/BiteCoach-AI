package com.ofekpintok.bitecoach.feature.history.presentation

import com.ofekpintok.bitecoach.feature.history.domain.DailyThreadItem
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import kotlinx.datetime.LocalDate

public data class HistoryDrawerUiState(
    val userSummary: UserSummary? = null,
    val threads: List<DailyThreadItem> = emptyList(),
    val selectedDateIso: String? = null,
    val isRefreshing: Boolean = false
)

public sealed interface HistoryDrawerAction {
    public data class SyncSelectedDate(val dateIso: String?) : HistoryDrawerAction
    public data class SelectDay(val date: LocalDate, val isToday: Boolean) : HistoryDrawerAction
    public data object OpenSettings : HistoryDrawerAction
    public data object Refresh : HistoryDrawerAction
}

public sealed interface HistoryDrawerEffect {
    public data class NavigateToDay(val dateIso: String?) : HistoryDrawerEffect
    public data object NavigateToSettings : HistoryDrawerEffect
}
