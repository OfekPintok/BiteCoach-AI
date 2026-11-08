package com.ofekpintok.bitecoach.feature.auth.domain

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.feature.auth.api.Session
import kotlinx.coroutines.flow.Flow

public enum class EmailValidationError {
    BLANK,
    INVALID_FORMAT
}

public enum class PasswordValidationError {
    BLANK,
    TOO_SHORT
}

public data class CredentialsValidationResult(
    val normalizedEmail: String,
    val emailError: EmailValidationError? = null,
    val passwordError: PasswordValidationError? = null
) {
    public val isValid: Boolean
        get() = emailError == null && passwordError == null
}

public class ValidateCredentialsUseCase {

    public operator fun invoke(
        email: String,
        password: String,
        requireMinPasswordLength: Boolean
    ): CredentialsValidationResult {
        val normalizedEmail = email.trim().lowercase()
        val emailError = when {
            normalizedEmail.isEmpty() -> EmailValidationError.BLANK
            !EMAIL_REGEX.matches(normalizedEmail) -> EmailValidationError.INVALID_FORMAT
            else -> null
        }

        val passwordError = when {
            password.isBlank() -> PasswordValidationError.BLANK
            requireMinPasswordLength && password.length < MIN_PASSWORD_LENGTH -> PasswordValidationError.TOO_SHORT
            else -> null
        }

        return CredentialsValidationResult(
            normalizedEmail = normalizedEmail,
            emailError = emailError,
            passwordError = passwordError
        )
    }

    public companion object {
        public const val MIN_PASSWORD_LENGTH: Int = 8
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}

public class ObserveSessionUseCase(
    private val repository: AuthRepository
) {
    public operator fun invoke(): Flow<Session?> = repository.observeSession()
}

public class SignUpUseCase(
    private val repository: AuthRepository,
    private val validateCredentials: ValidateCredentialsUseCase = ValidateCredentialsUseCase()
) {
    public suspend operator fun invoke(
        email: String,
        password: String
    ): Result<AuthenticatedUser> {
        val validation = validateCredentials(
            email = email,
            password = password,
            requireMinPasswordLength = true
        )
        if (!validation.isValid) {
            return Result.failure(
                AppException.ValidationException("Invalid sign-up credentials")
            )
        }
        return repository.signUp(
            AuthCredentials(
                email = validation.normalizedEmail,
                password = password
            )
        )
    }
}

public class LogInUseCase(
    private val repository: AuthRepository,
    private val validateCredentials: ValidateCredentialsUseCase = ValidateCredentialsUseCase()
) {
    public suspend operator fun invoke(
        email: String,
        password: String
    ): Result<AuthenticatedUser> {
        val validation = validateCredentials(
            email = email,
            password = password,
            requireMinPasswordLength = false
        )
        if (!validation.isValid) {
            return Result.failure(
                AppException.ValidationException("Invalid log-in credentials")
            )
        }
        return repository.logIn(
            AuthCredentials(
                email = validation.normalizedEmail,
                password = password
            )
        )
    }
}

public class SignInWithGoogleUseCase(
    private val repository: AuthRepository,
    private val googleIdTokenProvider: GoogleIdTokenProvider
) {
    public suspend operator fun invoke(): Result<AuthenticatedUser> {
        return googleIdTokenProvider.requestGoogleIdToken().fold(
            onSuccess = { idToken -> repository.signInWithGoogle(idToken) },
            onFailure = { error -> Result.failure(error) }
        )
    }
}

public fun interface UserSessionDataCleaner {
    public suspend fun clearUserData()
}

public class LogOutUseCase(
    private val repository: AuthRepository,
    private val userSessionDataCleaner: UserSessionDataCleaner = UserSessionDataCleaner {}
) {
    public suspend operator fun invoke(): Result<Unit> {
        val result = repository.logOut()
        userSessionDataCleaner.clearUserData()
        return result
    }
}

