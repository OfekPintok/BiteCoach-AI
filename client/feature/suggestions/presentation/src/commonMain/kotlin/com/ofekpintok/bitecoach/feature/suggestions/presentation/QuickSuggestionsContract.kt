package com.ofekpintok.bitecoach.feature.suggestions.presentation

import com.ofekpintok.bitecoach.feature.suggestions.domain.DailyRemainingSummary
import com.ofekpintok.bitecoach.feature.suggestions.domain.QuickSuggestion

public data class QuickSuggestionsUiState(
    val inputChips: List<QuickSuggestion> = emptyList(),
    val emptyStateChips: List<QuickSuggestion> = emptyList(),
    val showDailyRemainingChip: Boolean = true,
    val isLogging: Boolean = false
)

public sealed interface QuickSuggestionsAction {
    public data class ChipTapped(val suggestion: QuickSuggestion) : QuickSuggestionsAction
    public data object DailyRemainingTapped : QuickSuggestionsAction
}

public sealed interface QuickSuggestionsEffect {
    public data class ShowDailyRemaining(val summary: DailyRemainingSummary) : QuickSuggestionsEffect
}
