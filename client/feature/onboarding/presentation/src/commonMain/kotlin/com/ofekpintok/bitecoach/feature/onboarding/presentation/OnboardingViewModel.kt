package com.ofekpintok.bitecoach.feature.onboarding.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ofekpintok.bitecoach.feature.onboarding.domain.CompleteOnboardingUseCase
import com.ofekpintok.bitecoach.feature.onboarding.domain.RecordNudgesChoiceUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
public data class OnboardingUiState(
    val currentStep: Int = 0,
    val totalSteps: Int = 3,
    val isCompleting: Boolean = false,
) {
    public val isLastStep: Boolean get() = currentStep == totalSteps - 1
    public val showSkipButton: Boolean get() = !isLastStep
}

public sealed interface OnboardingAction {
    public data class SelectStep(val step: Int) : OnboardingAction
    public data object NextStep : OnboardingAction
    public data object SkipToEnd : OnboardingAction
    public data object EnableSmartNudges : OnboardingAction
    public data object MaybeLater : OnboardingAction
}

public sealed interface OnboardingEffect {
    public data object RequestNotificationPermission : OnboardingEffect
    public data object NavigateToAuth : OnboardingEffect
}

public class OnboardingViewModel(
    private val completeOnboardingUseCase: CompleteOnboardingUseCase,
    private val recordNudgesChoiceUseCase: RecordNudgesChoiceUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    public val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _effects = Channel<OnboardingEffect>(Channel.BUFFERED)
    public val effects: Flow<OnboardingEffect> = _effects.receiveAsFlow()

    public fun onAction(action: OnboardingAction) {
        when (action) {
            is OnboardingAction.SelectStep -> {
                val clamped = action.step.coerceIn(0, _uiState.value.totalSteps - 1)
                _uiState.update { it.copy(currentStep = clamped) }
            }
            OnboardingAction.NextStep -> {
                val current = _uiState.value.currentStep
                if (current < _uiState.value.totalSteps - 1) {
                    _uiState.update { it.copy(currentStep = current + 1) }
                }
            }
            OnboardingAction.SkipToEnd -> complete(enableNudges = false)
            OnboardingAction.EnableSmartNudges -> complete(enableNudges = true)
            OnboardingAction.MaybeLater -> complete(enableNudges = false)
        }
    }

    private fun complete(enableNudges: Boolean) {
        if (_uiState.value.isCompleting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCompleting = true) }
            if (enableNudges) {
                _effects.send(OnboardingEffect.RequestNotificationPermission)
                recordNudgesChoiceUseCase(granted = true)
            } else {
                recordNudgesChoiceUseCase.decline()
            }
            completeOnboardingUseCase()
            _uiState.update { it.copy(isCompleting = false) }
            _effects.send(OnboardingEffect.NavigateToAuth)
        }
    }
}
