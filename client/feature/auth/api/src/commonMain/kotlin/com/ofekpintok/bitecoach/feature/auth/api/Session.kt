package com.ofekpintok.bitecoach.feature.auth.api

import kotlinx.coroutines.flow.Flow

public enum class AuthProvider {
    EMAIL,
    GOOGLE
}

public data class Session(
    val userId: String,
    val email: String,
    val accessToken: String,
    val authProvider: AuthProvider = AuthProvider.EMAIL
)

public interface SessionProvider {
    public fun observeSession(): Flow<Session?>
    public suspend fun clearSession()
}
