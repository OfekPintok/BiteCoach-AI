package com.ofekpintok.bitecoach.core.navigation

import kotlinx.serialization.Serializable

public sealed interface NavKey

@Serializable
public data class LogKey(
    val dateIso: String? = null
) : NavKey {
    public val isReadOnly: Boolean get() = dateIso != null
}

@Serializable
public data object ProfileKey : NavKey
