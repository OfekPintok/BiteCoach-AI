package com.ofekpintok.bitecoach.feature.onboarding.data

import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import com.ofekpintok.bitecoach.feature.onboarding.api.NudgesChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class OnboardingLocalDataSource(
    private val preferencesStore: PreferencesStore
) {
    fun observeOnboardingCompleted(): Flow<Boolean> =
        preferencesStore.observeString(KEY_ONBOARDING_COMPLETED)
            .map { raw -> raw?.toBooleanStrictOrNull() ?: false }
            .distinctUntilChanged()

    suspend fun markOnboardingCompleted() {
        preferencesStore.putString(KEY_ONBOARDING_COMPLETED, "true")
    }

    fun observeNudgesChoice(): Flow<NudgesChoice> =
        preferencesStore.observeString(KEY_NUDGES_CHOICE)
            .map { raw ->
                raw?.let { value ->
                    runCatching { NudgesChoice.valueOf(value.uppercase()) }.getOrNull()
                } ?: NudgesChoice.UNSET
            }
            .distinctUntilChanged()

    suspend fun setNudgesChoice(choice: NudgesChoice) {
        preferencesStore.putString(KEY_NUDGES_CHOICE, choice.name)
    }

    companion object {
        const val KEY_ONBOARDING_COMPLETED: String = "onboarding_completed_v1"
        const val KEY_NUDGES_CHOICE: String = "onboarding_nudges_choice_v1"
    }
}
