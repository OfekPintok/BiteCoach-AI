package com.ofekpintok.bitecoach.feature.stats.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ofekpintok.bitecoach.core.common.DispatcherProvider
import com.ofekpintok.bitecoach.feature.stats.domain.ObserveStatsTrendsUseCase
import com.ofekpintok.bitecoach.feature.stats.domain.RefreshStatsUseCase
import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

public class StatsViewModel(
    private val observeStatsTrendsUseCase: ObserveStatsTrendsUseCase,
    private val refreshStatsUseCase: RefreshStatsUseCase,
    private val dispatcherProvider: DispatcherProvider,
) : ViewModel() {

    private val selectedRange = MutableStateFlow(StatsRange.SEVEN_DAYS)
    private val selectedMetric = MutableStateFlow(StatsMetric.CALORIES)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private var refreshJob: Job? = null

    private val _effects = Channel<StatsEffect>(Channel.BUFFERED)
    public val effects: Flow<StatsEffect> = _effects.receiveAsFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val trendsFlow = selectedRange.flatMapLatest { range ->
        observeStatsTrendsUseCase(range)
    }

    public val uiState: StateFlow<StatsUiState> = combine(
        trendsFlow,
        selectedRange,
        selectedMetric,
        isRefreshing,
        errorMessage,
    ) { trends, range, metric, refreshing, error ->
        val matchingTrends = if (trends?.range == range) trends else null
        val chart = StatsChartMapper.map(matchingTrends, metric, range)
        val streaks = trends?.streaks?.let {
            StreaksUiModel(
                bronze = StreakCardUi(
                    tier = com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.BRONZE,
                    currentStreakDays = it.bronze.currentStreakDays,
                    bestStreakDays = it.bronze.bestStreakDays,
                    isTodayCompleted = it.bronze.isTodayCompleted,
                ),
                silver = StreakCardUi(
                    tier = com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.SILVER,
                    currentStreakDays = it.silver.currentStreakDays,
                    bestStreakDays = it.silver.bestStreakDays,
                    isTodayCompleted = it.silver.isTodayCompleted,
                ),
                gold = StreakCardUi(
                    tier = com.ofekpintok.bitecoach.feature.stats.domain.StreakTier.GOLD,
                    currentStreakDays = it.gold.currentStreakDays,
                    bestStreakDays = it.gold.bestStreakDays,
                    isTodayCompleted = it.gold.isTodayCompleted,
                ),
            )
        }
        val activityStrip = trends?.activityStrip.orEmpty().map { day ->
            val parsed = runCatching { kotlinx.datetime.LocalDate.parse(day.dateIso) }.getOrNull()
            DayActivityUi(
                dateIso = day.dateIso,
                dayOfWeek = parsed?.dayOfWeek,
                dayOfMonth = parsed?.day ?: 0,
                highestTier = day.highestTier,
                isToday = day.isToday,
            )
        }
        val badges = trends?.badges.orEmpty().map { b ->
            val percent = if (b.target > 0) {
                (b.currentProgress.toFloat() / b.target).coerceIn(0f, 1f)
            } else if (b.isUnlocked) {
                1f
            } else {
                0f
            }
            BadgeUiModel(
                id = b.id,
                tier = b.tier,
                title = b.title,
                description = b.description,
                isUnlocked = b.isUnlocked,
                currentProgress = b.currentProgress,
                target = b.target,
                progressFraction = "${b.currentProgress}/${b.target}",
                progressPercent = percent,
            )
        }
        StatsUiState(
            isLoading = matchingTrends == null && error == null,
            isRefreshing = refreshing,
            selectedRange = range,
            selectedMetric = metric,
            chart = chart,
            streaks = streaks,
            activityStrip = activityStrip,
            badges = badges,
            errorMessage = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = StatsUiState(),
    )

    init {
        triggerRefresh(StatsRange.SEVEN_DAYS, isManual = false)
    }

    public fun onAction(action: StatsAction) {
        when (action) {
            is StatsAction.SelectRange -> {
                if (selectedRange.value != action.range) {
                    selectedRange.value = action.range
                    errorMessage.value = null
                    triggerRefresh(action.range, isManual = false)
                }
            }
            is StatsAction.SelectMetric -> {
                selectedMetric.value = action.metric
            }
            is StatsAction.Refresh -> {
                triggerRefresh(selectedRange.value, isManual = true)
            }
            is StatsAction.ScreenAppeared -> {
                triggerRefresh(selectedRange.value, isManual = false)
            }
        }
    }

    private fun triggerRefresh(range: StatsRange, isManual: Boolean) {
        refreshJob?.cancel()
        if (isManual) {
            isRefreshing.value = true
        }
        refreshJob = viewModelScope.launch(dispatcherProvider.io) {
            try {
                val result = refreshStatsUseCase(range)
                if (result.isSuccess) {
                    errorMessage.value = null
                } else {
                    val message = result.exceptionOrNull()?.message ?: "Refresh failed"
                    errorMessage.value = message
                    if (isManual) {
                        _effects.send(StatsEffect.ShowSnackbar(message))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = e.message ?: "Refresh failed"
                errorMessage.value = message
                if (isManual) {
                    _effects.send(StatsEffect.ShowSnackbar(message))
                }
            } finally {
                if (isManual) {
                    isRefreshing.value = false
                }
            }
        }
    }
}
