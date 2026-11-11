package com.ofekpintok.bitecoach.feature.settings.presentation

public sealed interface SettingsEffect {
    public data class ShowSnackbar(val message: String) : SettingsEffect
}
