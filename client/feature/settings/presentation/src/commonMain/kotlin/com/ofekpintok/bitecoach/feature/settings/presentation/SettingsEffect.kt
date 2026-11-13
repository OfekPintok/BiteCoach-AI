package com.ofekpintok.bitecoach.feature.settings.presentation

public sealed interface SettingsSnackbarMessage {
    public data object InvalidTimeFormat : SettingsSnackbarMessage
    public data object NudgeDispatched : SettingsSnackbarMessage
    public data object SuppressedPreferenceDisabled : SettingsSnackbarMessage
    public data object SuppressedQuietHours : SettingsSnackbarMessage
    public data class Error(val message: String) : SettingsSnackbarMessage
}

public sealed interface SettingsEffect {
    public data class ShowSnackbar(val message: SettingsSnackbarMessage) : SettingsEffect
    public data object NavigateToAuth : SettingsEffect
    public data class OpenUri(val uri: String) : SettingsEffect
}
