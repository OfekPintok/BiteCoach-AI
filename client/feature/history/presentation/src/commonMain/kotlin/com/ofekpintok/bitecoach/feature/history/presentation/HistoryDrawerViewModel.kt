package com.ofekpintok.bitecoach.feature.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ofekpintok.bitecoach.feature.history.domain.ObserveDailyThreadsUseCase
import com.ofekpintok.bitecoach.feature.history.domain.ObserveHistoryUserSummaryUseCase
import com.ofekpintok.bitecoach.feature.history.domain.RefreshHistoryThreadsUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

public class HistoryDrawerViewModel(
    observeDailyThreadsUseCase: ObserveDailyThreadsUseCase,
    observeUserSummaryUseCase: ObserveHistoryUserSummaryUseCase,
    private val refreshHistoryThreadsUseCase: RefreshHistoryThreadsUseCase
) : ViewModel() {

    private val selectedDateIsoState = MutableStateFlow<String?>(null)
    private val isRefreshingState = MutableStateFlow(false)
    private val effectsChannel = Channel<HistoryDrawerEffect>(Channel.BUFFERED)
    public val effects: Flow<HistoryDrawerEffect> = effectsChannel.receiveAsFlow()

    public val uiState: StateFlow<HistoryDrawerUiState> = combine(
        observeUserSummaryUseCase(),
        observeDailyThreadsUseCase(),
        selectedDateIsoState,
        isRefreshingState
    ) { userSummary, threads, selectedDateIso, isRefreshing ->
        HistoryDrawerUiState(
            userSummary = userSummary,
            threads = threads,
            selectedDateIso = selectedDateIso,
            isRefreshing = isRefreshing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryDrawerUiState()
    )

    init {
        refreshHistory()
    }

    public fun onAction(action: HistoryDrawerAction) {
        when (action) {
            is HistoryDrawerAction.SyncSelectedDate -> {
                selectedDateIsoState.value = action.dateIso
            }

            is HistoryDrawerAction.SelectDay -> {
                val targetDateIso = if (action.isToday) null else action.date.toString()
                selectedDateIsoState.value = targetDateIso
                viewModelScope.launch {
                    effectsChannel.send(HistoryDrawerEffect.NavigateToDay(targetDateIso))
                }
            }

            HistoryDrawerAction.OpenSettings -> {
                viewModelScope.launch {
                    effectsChannel.send(HistoryDrawerEffect.NavigateToSettings)
                }
            }

            HistoryDrawerAction.Refresh -> {
                refreshHistory()
            }
        }
    }

    private fun refreshHistory() {
        if (isRefreshingState.value) return
        viewModelScope.launch {
            isRefreshingState.value = true
            try {
                refreshHistoryThreadsUseCase()
            } finally {
                isRefreshingState.value = false
            }
        }
    }
}
