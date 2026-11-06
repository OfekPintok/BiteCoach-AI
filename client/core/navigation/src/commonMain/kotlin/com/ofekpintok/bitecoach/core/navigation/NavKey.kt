package com.ofekpintok.bitecoach.core.navigation

import kotlinx.serialization.Serializable

public sealed interface NavKey

@Serializable
public enum class AuthTab {
    SIGN_UP,
    LOG_IN
}

@Serializable
public enum class ProfileMode {
    ONBOARDING,
    TAB
}

@Serializable
public data object OnboardingKey : NavKey

@Serializable
public data class AuthKey(
    val initialTab: AuthTab = AuthTab.SIGN_UP
) : NavKey

@Serializable
public data class ProfileKey(
    val mode: ProfileMode = ProfileMode.TAB
) : NavKey

@Serializable
public data class LogKey(
    val dateIso: String? = null
) : NavKey {
    public val isReadOnly: Boolean get() = dateIso != null
}

@Serializable
public data object StatsKey : NavKey

@Serializable
public data object SettingsKey : NavKey
