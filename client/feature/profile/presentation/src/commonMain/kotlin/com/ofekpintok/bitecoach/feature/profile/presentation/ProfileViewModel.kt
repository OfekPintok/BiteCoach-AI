package com.ofekpintok.bitecoach.feature.profile.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.navigation.ProfileMode
import com.ofekpintok.bitecoach.feature.profile.domain.ActivityLevel
import com.ofekpintok.bitecoach.feature.profile.domain.BiologicalSex
import com.ofekpintok.bitecoach.feature.profile.domain.BodyMetrics
import com.ofekpintok.bitecoach.feature.profile.domain.CalculateBaselineGoalsUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.MacroSplitPercentages
import com.ofekpintok.bitecoach.feature.profile.domain.MacroTargetCalculator
import com.ofekpintok.bitecoach.feature.profile.domain.ObserveProfileUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.RefreshProfileUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.SaveProfileGoalsUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.TargetObjective
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
public data class BodyMetricsWizardUiState(
    val metrics: BodyMetrics
)

@Immutable
public data class ProfileUiState(
    val mode: ProfileMode = ProfileMode.TAB,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isError: Boolean = false,
    val draftGoals: DailyGoals? = null,
    val splitPercentages: MacroSplitPercentages = MacroSplitPercentages(30, 45, 25),
    val waterGlassesEquivalent: Int = 10,
    val hasUnsavedChanges: Boolean = false,
    val isSaving: Boolean = false,
    val wizardSheet: BodyMetricsWizardUiState? = null
) {
    public val isSaveEnabled: Boolean
        get() = !isSaving && draftGoals != null && (mode == ProfileMode.ONBOARDING || hasUnsavedChanges)
}

public sealed interface ProfileAction {
    public data object Refresh : ProfileAction
    public data class UpdateCalories(val calories: Int) : ProfileAction
    public data class UpdateProteinGrams(val grams: Double) : ProfileAction
    public data class UpdateCarbsGrams(val grams: Double) : ProfileAction
    public data class UpdateFatGrams(val grams: Double) : ProfileAction
    public data class StepWater(val deltaMl: Int) : ProfileAction
    public data class UpdateWaterMl(val waterMl: Int) : ProfileAction
    public data object OpenWizardSheet : ProfileAction
    public data object DismissWizardSheet : ProfileAction
    public data class UpdateWizardSex(val sex: BiologicalSex) : ProfileAction
    public data class UpdateWizardAge(val ageYears: Int) : ProfileAction
    public data class UpdateWizardHeight(val heightCm: Int) : ProfileAction
    public data class UpdateWizardWeight(val weightKg: Double) : ProfileAction
    public data class UpdateWizardActivityLevel(val activityLevel: ActivityLevel) : ProfileAction
    public data class UpdateWizardObjective(val objective: TargetObjective) : ProfileAction
    public data object ApplyWizardBaseline : ProfileAction
    public data object SaveChanges : ProfileAction
}

public sealed interface ProfileEffect {
    public data class ShowSnackbar(val message: String) : ProfileEffect
    public data object NavigateToMain : ProfileEffect
}

public class ProfileViewModel(
    observeProfileUseCase: ObserveProfileUseCase,
    private val refreshProfileUseCase: RefreshProfileUseCase,
    private val saveProfileGoalsUseCase: SaveProfileGoalsUseCase,
    private val calculateBaselineGoalsUseCase: CalculateBaselineGoalsUseCase = CalculateBaselineGoalsUseCase(),
    private val mode: ProfileMode = ProfileMode.TAB,
) : ViewModel() {

    private data class EditorState(
        val draftGoalsOverride: DailyGoals? = null,
        val appliedBodyMetrics: BodyMetrics? = null,
        val wizardSheet: BodyMetricsWizardUiState? = null,
        val isRefreshing: Boolean = true,
        val isSaving: Boolean = false
    )

    private val editorState = MutableStateFlow(EditorState())
    private val latestSavedProfile = MutableStateFlow<com.ofekpintok.bitecoach.feature.profile.domain.UserProfile?>(null)

    private val _effects = Channel<ProfileEffect>(Channel.BUFFERED)
    public val effects: Flow<ProfileEffect> = _effects.receiveAsFlow()

    public val uiState: StateFlow<ProfileUiState> = combine(
        observeProfileUseCase(),
        editorState
    ) { savedProfile, editor ->
        latestSavedProfile.value = savedProfile
        val activeGoals = editor.draftGoalsOverride ?: savedProfile?.dailyGoals
        val split = activeGoals?.let(MacroTargetCalculator::computeSplitPercentages)
            ?: MacroSplitPercentages(30, 45, 25)
        val glasses = activeGoals?.let { HydrationConstants.glassGoal(it.waterMl) } ?: 10
        val hasUnsaved = activeGoals != null && savedProfile != null &&
            (activeGoals != savedProfile.dailyGoals ||
                (editor.appliedBodyMetrics != null && editor.appliedBodyMetrics != savedProfile.bodyMetrics))

        ProfileUiState(
            mode = mode,
            isLoading = editor.isRefreshing && savedProfile == null && activeGoals == null,
            isRefreshing = editor.isRefreshing && savedProfile != null,
            isError = !editor.isRefreshing && savedProfile == null && activeGoals == null,
            draftGoals = activeGoals,
            splitPercentages = split,
            waterGlassesEquivalent = glasses,
            hasUnsavedChanges = hasUnsaved,
            isSaving = editor.isSaving,
            wizardSheet = editor.wizardSheet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(mode = mode)
    )

    init {
        refresh(isManual = false)
    }

    public fun onAction(action: ProfileAction) {
        when (action) {
            ProfileAction.Refresh -> refresh(isManual = true)
            is ProfileAction.UpdateCalories -> updateDraftGoals { current ->
                MacroTargetCalculator.adjustCalories(current, action.calories)
            }
            is ProfileAction.UpdateProteinGrams -> updateDraftGoals { current ->
                MacroTargetCalculator.adjustProteinGrams(current, action.grams)
            }
            is ProfileAction.UpdateCarbsGrams -> updateDraftGoals { current ->
                MacroTargetCalculator.adjustCarbsGrams(current, action.grams)
            }
            is ProfileAction.UpdateFatGrams -> updateDraftGoals { current ->
                MacroTargetCalculator.adjustFatGrams(current, action.grams)
            }
            is ProfileAction.StepWater -> updateDraftGoals { current ->
                MacroTargetCalculator.adjustWaterMl(current, current.waterMl + action.deltaMl)
            }
            is ProfileAction.UpdateWaterMl -> updateDraftGoals { current ->
                MacroTargetCalculator.adjustWaterMl(current, action.waterMl)
            }
            ProfileAction.OpenWizardSheet -> {
                val initialMetrics = editorState.value.appliedBodyMetrics
                    ?: latestSavedProfile.value?.bodyMetrics
                    ?: DEFAULT_WIZARD_METRICS
                editorState.update {
                    it.copy(wizardSheet = BodyMetricsWizardUiState(initialMetrics))
                }
            }
            ProfileAction.DismissWizardSheet -> {
                editorState.update { it.copy(wizardSheet = null) }
            }
            is ProfileAction.UpdateWizardSex -> updateWizardMetrics { it.copy(sex = action.sex) }
            is ProfileAction.UpdateWizardAge -> updateWizardMetrics { it.copy(ageYears = action.ageYears) }
            is ProfileAction.UpdateWizardHeight -> updateWizardMetrics { it.copy(heightCm = action.heightCm) }
            is ProfileAction.UpdateWizardWeight -> updateWizardMetrics { it.copy(weightKg = action.weightKg) }
            is ProfileAction.UpdateWizardActivityLevel -> updateWizardMetrics { it.copy(activityLevel = action.activityLevel) }
            is ProfileAction.UpdateWizardObjective -> updateWizardMetrics { it.copy(objective = action.objective) }
            ProfileAction.ApplyWizardBaseline -> applyWizardBaseline()
            ProfileAction.SaveChanges -> saveChanges()
        }
    }

    private fun currentEditableGoals(): DailyGoals? =
        editorState.value.draftGoalsOverride ?: latestSavedProfile.value?.dailyGoals

    private fun updateDraftGoals(transform: (DailyGoals) -> DailyGoals) {
        val current = currentEditableGoals() ?: return
        val updated = transform(current)
        editorState.update { it.copy(draftGoalsOverride = updated) }
    }

    private fun updateWizardMetrics(transform: (BodyMetrics) -> BodyMetrics) {
        editorState.update { state ->
            val currentSheet = state.wizardSheet ?: return@update state
            state.copy(wizardSheet = currentSheet.copy(metrics = transform(currentSheet.metrics)))
        }
    }

    private fun applyWizardBaseline() {
        val metrics = editorState.value.wizardSheet?.metrics ?: return
        calculateBaselineGoalsUseCase(metrics).fold(
            onSuccess = { calculatedGoals ->
                editorState.update {
                    it.copy(
                        draftGoalsOverride = calculatedGoals,
                        appliedBodyMetrics = metrics,
                        wizardSheet = null
                    )
                }
            },
            onFailure = { error ->
                viewModelScope.launch {
                    _effects.send(ProfileEffect.ShowSnackbar(error.message ?: "Invalid body metrics"))
                }
            }
        )
    }

    private fun refresh(isManual: Boolean) {
        viewModelScope.launch {
            editorState.update { it.copy(isRefreshing = true) }
            val result = refreshProfileUseCase()
            editorState.update { it.copy(isRefreshing = false) }
            if (isManual) {
                result.onFailure { throwable ->
                    _effects.send(
                        ProfileEffect.ShowSnackbar(throwable.message ?: "Failed to refresh profile")
                    )
                }
            }
        }
    }

    private fun saveChanges() {
        val goalsToSave = currentEditableGoals() ?: return
        val metricsToSave = editorState.value.appliedBodyMetrics ?: latestSavedProfile.value?.bodyMetrics
        viewModelScope.launch {
            editorState.update { it.copy(isSaving = true) }
            val result = saveProfileGoalsUseCase(goalsToSave, metricsToSave)
            result.fold(
                onSuccess = {
                    editorState.update {
                        it.copy(
                            isSaving = false,
                            draftGoalsOverride = null,
                            appliedBodyMetrics = null
                        )
                    }
                    if (mode == ProfileMode.ONBOARDING) {
                        _effects.send(ProfileEffect.NavigateToMain)
                    } else {
                        _effects.send(ProfileEffect.ShowSnackbar("Goals saved"))
                    }
                },
                onFailure = { error ->
                    editorState.update { it.copy(isSaving = false) }
                    _effects.send(
                        ProfileEffect.ShowSnackbar(error.message ?: "Failed to save goals")
                    )
                }
            )
        }
    }

    public companion object {
        internal val DEFAULT_WIZARD_METRICS = BodyMetrics(
            sex = BiologicalSex.FEMALE,
            ageYears = 29,
            heightCm = 170,
            weightKg = 67.0,
            activityLevel = ActivityLevel.LIGHTLY_ACTIVE,
            objective = TargetObjective.MAINTAIN
        )
    }
}
