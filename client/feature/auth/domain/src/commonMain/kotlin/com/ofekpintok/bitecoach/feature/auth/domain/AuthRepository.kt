package com.ofekpintok.bitecoach.feature.auth.domain

import com.ofekpintok.bitecoach.feature.auth.api.Session
import com.ofekpintok.bitecoach.feature.auth.api.SessionProvider

public data class AuthCredentials(
    val email: String,
    val password: String
)

public data class AuthenticatedUser(
    val session: Session,
    val goalsConfigured: Boolean
)

public fun interface GoogleIdTokenProvider {
    public suspend fun requestGoogleIdToken(): Result<String>
}

public interface AuthRepository : SessionProvider {
    public suspend fun signUp(credentials: AuthCredentials): Result<AuthenticatedUser>
    public suspend fun logIn(credentials: AuthCredentials): Result<AuthenticatedUser>
    public suspend fun signInWithGoogle(idToken: String): Result<AuthenticatedUser>
    public suspend fun logOut(): Result<Unit>
}
