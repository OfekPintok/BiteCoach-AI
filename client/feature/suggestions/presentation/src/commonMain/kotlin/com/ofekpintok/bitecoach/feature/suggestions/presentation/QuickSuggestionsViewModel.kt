package com.ofekpintok.bitecoach.feature.suggestions.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ofekpintok.bitecoach.feature.feed.api.MealLogger
import com.ofekpintok.bitecoach.feature.suggestions.domain.GetDailyRemainingSummaryUseCase
import com.ofekpintok.bitecoach.feature.suggestions.domain.ObserveQuickSuggestionsUseCase
import com.ofekpintok.bitecoach.feature.suggestions.domain.QuickSuggestion
import com.ofekpintok.bitecoach.feature.suggestions.domain.SuggestionActionType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

public class QuickSuggestionsViewModel(
    private val observeQuickSuggestionsUseCase: ObserveQuickSuggestionsUseCase,
    private val getDailyRemainingSummaryUseCase: GetDailyRemainingSummaryUseCase,
    private val mealLogger: MealLogger
) : ViewModel() {

    private val isLoggingState = MutableStateFlow(false)

    private val _effects = Channel<QuickSuggestionsEffect>(Channel.BUFFERED)
    public val effects: Flow<QuickSuggestionsEffect> = _effects.receiveAsFlow()

    public val uiState: StateFlow<QuickSuggestionsUiState> = combine(
        observeQuickSuggestionsUseCase(),
        getDailyRemainingSummaryUseCase(),
        isLoggingState
    ) { chips, dailyRemaining, isLogging ->
        QuickSuggestionsUiState(
            inputChips = chips,
            emptyStateChips = chips,
            showDailyRemainingChip = dailyRemaining != null,
            isLogging = isLogging
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuickSuggestionsUiState()
    )

    public fun onAction(action: QuickSuggestionsAction) {
        when (action) {
            is QuickSuggestionsAction.ChipTapped -> handleChipTapped(action.suggestion)
            QuickSuggestionsAction.DailyRemainingTapped -> handleDailyRemainingTapped()
        }
    }

    private fun handleChipTapped(suggestion: QuickSuggestion) {
        if (isLoggingState.value) return
        when (suggestion.actionType) {
            SuggestionActionType.LOG_TEXT -> {
                isLoggingState.value = true
                viewModelScope.launch {
                    try {
                        mealLogger.logFromText(suggestion.rawQuery)
                    } finally {
                        isLoggingState.value = false
                    }
                }
            }
            SuggestionActionType.ADD_WATER_GLASS -> {
                isLoggingState.value = true
                viewModelScope.launch {
                    try {
                        mealLogger.addWaterGlass()
                    } finally {
                        isLoggingState.value = false
                    }
                }
            }
            SuggestionActionType.DAILY_REMAINING -> handleDailyRemainingTapped()
        }
    }

    private fun handleDailyRemainingTapped() {
        viewModelScope.launch {
            val summary = getDailyRemainingSummaryUseCase().first() ?: return@launch
            _effects.trySend(QuickSuggestionsEffect.ShowDailyRemaining(summary))
        }
    }
}
