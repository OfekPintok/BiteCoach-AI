package com.ofekpintok.bitecoach.feature.settings.api

import kotlinx.coroutines.flow.Flow

public enum class AppLanguage(public val code: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    HEBREW("he")
}

public interface LanguagePreferenceProvider {
    public fun observeAppLanguage(): Flow<AppLanguage>
    public suspend fun syncSettings(): Result<Unit>
}
