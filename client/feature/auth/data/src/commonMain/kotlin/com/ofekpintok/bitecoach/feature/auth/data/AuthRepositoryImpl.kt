package com.ofekpintok.bitecoach.feature.auth.data

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.auth.api.Session
import com.ofekpintok.bitecoach.feature.auth.domain.AuthCredentials
import com.ofekpintok.bitecoach.feature.auth.domain.AuthRepository
import com.ofekpintok.bitecoach.feature.auth.domain.AuthenticatedUser
import com.ofekpintok.bitecoach.feature.auth.domain.UserSessionDataCleaner
import kotlinx.coroutines.flow.Flow

internal class AuthRepositoryImpl(
    private val remoteDataSource: AuthRemoteDataSource,
    private val localDataSource: SessionLocalDataSource,
    private val userSessionDataCleaner: UserSessionDataCleaner = UserSessionDataCleaner {}
) : AuthRepository {

    override fun observeSession(): Flow<Session?> =
        localDataSource.observeSession()

    override suspend fun clearSession() {
        localDataSource.clearSession()
        userSessionDataCleaner.clearUserData()
    }

    override suspend fun signUp(credentials: AuthCredentials): Result<AuthenticatedUser> {
        val request = EmailAuthRequestDto(
            email = credentials.email,
            password = credentials.password
        )
        return remoteDataSource.register(request).fold(
            onSuccess = { dto -> mapAndSaveSession(dto, AuthProvider.EMAIL) },
            onFailure = { error -> Result.failure(error) }
        )
    }

    override suspend fun logIn(credentials: AuthCredentials): Result<AuthenticatedUser> {
        val request = EmailAuthRequestDto(
            email = credentials.email,
            password = credentials.password
        )
        return remoteDataSource.login(request).fold(
            onSuccess = { dto -> mapAndSaveSession(dto, AuthProvider.EMAIL) },
            onFailure = { error -> Result.failure(error) }
        )
    }

    override suspend fun signInWithGoogle(idToken: String): Result<AuthenticatedUser> {
        if (idToken.isBlank()) {
            return Result.failure(AppException.ValidationException("Google idToken must not be blank"))
        }
        val request = GoogleAuthRequestDto(idToken = idToken)
        return remoteDataSource.googleSignIn(request).fold(
            onSuccess = { dto -> mapAndSaveSession(dto, AuthProvider.GOOGLE) },
            onFailure = { error -> Result.failure(error) }
        )
    }

    override suspend fun logOut(): Result<Unit> {
        localDataSource.clearSession()
        userSessionDataCleaner.clearUserData()
        return Result.success(Unit)
    }

    private suspend fun mapAndSaveSession(
        dto: AuthResponseDto,
        provider: AuthProvider
    ): Result<AuthenticatedUser> {
        if (dto.accessToken.isBlank() || dto.user.id.isBlank() || dto.user.email.isBlank()) {
            return Result.failure(AppException.ValidationException("Invalid auth response payload"))
        }
        val session = Session(
            userId = dto.user.id,
            email = dto.user.email,
            accessToken = dto.accessToken,
            authProvider = provider
        )
        localDataSource.saveSession(session)
        return Result.success(
            AuthenticatedUser(
                session = session,
                goalsConfigured = dto.user.goalsConfigured
            )
        )
    }
}
