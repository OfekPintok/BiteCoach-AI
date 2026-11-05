package com.ofekpintok.bitecoach.feature.profile.api

public data class UserSummary(
    val id: String,
    val name: String,
    val email: String
) {
    public val initials: String
        get() = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "?" }
}
