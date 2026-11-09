package com.ofekpintok.bitecoach.feature.stats.presentation

import androidx.lifecycle.ViewModel
import com.ofekpintok.bitecoach.core.common.DispatcherProvider
import com.ofekpintok.bitecoach.feature.stats.domain.ObserveStatsTrendsUseCase
import com.ofekpintok.bitecoach.feature.stats.domain.RefreshStatsUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

public class StatsViewModel(
    private val observeStatsTrendsUseCase: ObserveStatsTrendsUseCase,
    private val refreshStatsUseCase: RefreshStatsUseCase,
    private val dispatcherProvider: DispatcherProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    public val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<StatsEffect>()
    public val effects: SharedFlow<StatsEffect> = _effects.asSharedFlow()

    public fun onAction(action: StatsAction) {
        throw NotImplementedError("StatsViewModel.onAction not implemented yet")
    }
}
