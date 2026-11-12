package com.ofekpintok.bitecoach.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ofekpintok.bitecoach.core.common.DispatcherProvider
import com.ofekpintok.bitecoach.feature.settings.api.NotificationTriggerOutcome
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import com.ofekpintok.bitecoach.feature.settings.domain.MockNotificationTrigger
import com.ofekpintok.bitecoach.feature.settings.domain.QuietHoursEvaluator
import com.ofekpintok.bitecoach.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

public class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val mockNotificationTrigger: MockNotificationTrigger,
    private val quietHoursEvaluator: QuietHoursEvaluator = QuietHoursEvaluator(),
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val isQuietHoursDialogOpen = MutableStateFlow(false)
    private var languageJob: Job? = null

    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)
    public val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    public val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeNotificationPreferences(),
        settingsRepository.observeAppLanguage(),
        isQuietHoursDialogOpen
    ) { prefs, language, dialogOpen ->
        SettingsUiState(
            skippedMealsEnabled = prefs.skippedMealsEnabled,
            hydrationAlertsEnabled = prefs.hydrationAlertsEnabled,
            quietHours = prefs.quietHours,
            isQuietHoursDialogOpen = dialogOpen,
            selectedLanguage = language
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    init {
        viewModelScope.launch(dispatcherProvider.io) {
            settingsRepository.syncSettings()
        }
    }

    public fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.SelectLanguage -> {
                languageJob?.cancel()
                languageJob = viewModelScope.launch(dispatcherProvider.io) {
                    val result = settingsRepository.setAppLanguage(action.language)
                    result.onFailure { error ->
                        _effects.send(
                            SettingsEffect.ShowSnackbar(
                                SettingsSnackbarMessage.Error(error.message ?: "Failed to update language")
                            )
                        )
                    }
                }
            }
            is SettingsAction.ToggleSkippedMeals -> {
                viewModelScope.launch(dispatcherProvider.io) {
                    val result = settingsRepository.setSkippedMealsEnabled(action.enabled)
                    result.onFailure { error ->
                        _effects.send(
                            SettingsEffect.ShowSnackbar(
                                SettingsSnackbarMessage.Error(error.message ?: "Failed to update notification settings")
                            )
                        )
                    }
                }
            }
            is SettingsAction.ToggleHydrationAlerts -> {
                viewModelScope.launch(dispatcherProvider.io) {
                    val result = settingsRepository.setHydrationAlertsEnabled(action.enabled)
                    result.onFailure { error ->
                        _effects.send(
                            SettingsEffect.ShowSnackbar(
                                SettingsSnackbarMessage.Error(error.message ?: "Failed to update notification settings")
                            )
                        )
                    }
                }
            }
            is SettingsAction.OpenQuietHoursDialog -> {
                isQuietHoursDialogOpen.value = true
            }
            is SettingsAction.DismissQuietHoursDialog -> {
                isQuietHoursDialogOpen.value = false
            }
            is SettingsAction.SaveQuietHours -> {
                val startValid = quietHoursEvaluator.isValidTimeFormat(action.startTime)
                val endValid = quietHoursEvaluator.isValidTimeFormat(action.endTime)
                if (!startValid || !endValid) {
                    viewModelScope.launch(dispatcherProvider.main) {
                        _effects.send(SettingsEffect.ShowSnackbar(SettingsSnackbarMessage.InvalidTimeFormat))
                    }
                    return
                }
                viewModelScope.launch(dispatcherProvider.io) {
                    val result = settingsRepository.setQuietHours(
                        QuietHours(startTime = action.startTime, endTime = action.endTime)
                    )
                    result.fold(
                        onSuccess = {
                            isQuietHoursDialogOpen.value = false
                        },
                        onFailure = { error ->
                            _effects.send(
                                SettingsEffect.ShowSnackbar(
                                    SettingsSnackbarMessage.Error(error.message ?: "Failed to save quiet hours")
                                )
                            )
                        }
                    )
                }
            }
            is SettingsAction.TriggerMockNotification -> {
                viewModelScope.launch(dispatcherProvider.io) {
                    mockNotificationTrigger.triggerMockNotification(action.type).fold(
                        onSuccess = { outcome ->
                            val message = when (outcome) {
                                NotificationTriggerOutcome.POSTED -> SettingsSnackbarMessage.NudgeDispatched
                                NotificationTriggerOutcome.SUPPRESSED_PREFERENCE_DISABLED ->
                                    SettingsSnackbarMessage.SuppressedPreferenceDisabled
                                NotificationTriggerOutcome.SUPPRESSED_QUIET_HOURS ->
                                    SettingsSnackbarMessage.SuppressedQuietHours
                            }
                            _effects.send(SettingsEffect.ShowSnackbar(message))
                        },
                        onFailure = { error ->
                            _effects.send(
                                SettingsEffect.ShowSnackbar(
                                    SettingsSnackbarMessage.Error(error.message ?: "Failed to trigger notification")
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}
