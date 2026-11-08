package com.ofekpintok.bitecoach.feature.auth.domain

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.auth.api.Session
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthDomainTest {

    private class FakeAuthRepository : AuthRepository {
        val sessionFlow = MutableStateFlow<Session?>(null)
        var signUpCalls = 0
        var logInCalls = 0
        var googleCalls = 0
        var lastCredentials: AuthCredentials? = null
        var lastGoogleToken: String? = null

        override fun observeSession(): Flow<Session?> = sessionFlow

        override suspend fun clearSession() {
            sessionFlow.value = null
        }

        override suspend fun signUp(credentials: AuthCredentials): Result<AuthenticatedUser> {
            signUpCalls++
            lastCredentials = credentials
            val session = Session("usr_1", credentials.email, "jwt-1", AuthProvider.EMAIL)
            sessionFlow.value = session
            return Result.success(AuthenticatedUser(session, goalsConfigured = false))
        }

        override suspend fun logIn(credentials: AuthCredentials): Result<AuthenticatedUser> {
            logInCalls++
            lastCredentials = credentials
            val session = Session("usr_1", credentials.email, "jwt-1", AuthProvider.EMAIL)
            sessionFlow.value = session
            return Result.success(AuthenticatedUser(session, goalsConfigured = true))
        }

        override suspend fun signInWithGoogle(idToken: String): Result<AuthenticatedUser> {
            googleCalls++
            lastGoogleToken = idToken
            val session = Session("usr_g1", "google@bitecoach.ai", "jwt-g1", AuthProvider.GOOGLE)
            sessionFlow.value = session
            return Result.success(AuthenticatedUser(session, goalsConfigured = false))
        }

        override suspend fun logOut(): Result<Unit> {
            sessionFlow.value = null
            return Result.success(Unit)
        }
    }

    @Test
    fun `ValidateCredentialsUseCase normalizes email and checks format and password length`() {
        val validate = ValidateCredentialsUseCase()

        val validSignUp = validate("  Alex.Rivera@BiteCoach.AI ", "12345678", requireMinPasswordLength = true)
        assertTrue(validSignUp.isValid)
        assertEquals("alex.rivera@bitecoach.ai", validSignUp.normalizedEmail)
        assertNull(validSignUp.emailError)
        assertNull(validSignUp.passwordError)

        val blankEmail = validate("   ", "12345678", requireMinPasswordLength = true)
        assertFalse(blankEmail.isValid)
        assertEquals(EmailValidationError.BLANK, blankEmail.emailError)

        for (malformed in listOf("not-an-email", "user@", "@domain.com", "user@domain")) {
            val res = validate(malformed, "12345678", requireMinPasswordLength = true)
            assertFalse(res.isValid)
            assertEquals(EmailValidationError.INVALID_FORMAT, res.emailError)
        }

        val shortSignUpPassword = validate("user@bitecoach.ai", "1234567", requireMinPasswordLength = true)
        assertFalse(shortSignUpPassword.isValid)
        assertEquals(PasswordValidationError.TOO_SHORT, shortSignUpPassword.passwordError)

        val shortLogInPassword = validate("user@bitecoach.ai", "1234", requireMinPasswordLength = false)
        assertTrue(shortLogInPassword.isValid)
        assertNull(shortLogInPassword.passwordError)

        val blankPassword = validate("user@bitecoach.ai", "", requireMinPasswordLength = false)
        assertFalse(blankPassword.isValid)
        assertEquals(PasswordValidationError.BLANK, blankPassword.passwordError)
    }

    @Test
    fun `SignUpUseCase and LogInUseCase reject invalid input without calling repository`() = runTest {
        val repo = FakeAuthRepository()
        val signUp = SignUpUseCase(repo)
        val logIn = LogInUseCase(repo)

        val invalidSignUp = signUp("user@bitecoach.ai", "short77")
        assertTrue(invalidSignUp.isFailure)
        assertIs<AppException.ValidationException>(invalidSignUp.exceptionOrNull())
        assertEquals(0, repo.signUpCalls)

        val invalidLogIn = logIn("bad-email", "password123")
        assertTrue(invalidLogIn.isFailure)
        assertIs<AppException.ValidationException>(invalidLogIn.exceptionOrNull())
        assertEquals(0, repo.logInCalls)

        val validSignUp = signUp("  Dana@BiteCoach.AI ", "password123")
        assertTrue(validSignUp.isSuccess)
        assertEquals(1, repo.signUpCalls)
        assertEquals("dana@bitecoach.ai", repo.lastCredentials?.email)
    }

    @Test
    fun `SignInWithGoogleUseCase propagates token provider failure without calling repository`() = runTest {
        val repo = FakeAuthRepository()
        val failingUseCase = SignInWithGoogleUseCase(
            repository = repo,
            googleIdTokenProvider = GoogleIdTokenProvider {
                Result.failure(AppException.UnknownException("User cancelled Google sign-in"))
            }
        )

        val failResult = failingUseCase()
        assertTrue(failResult.isFailure)
        assertEquals(0, repo.googleCalls)

        val successUseCase = SignInWithGoogleUseCase(
            repository = repo,
            googleIdTokenProvider = GoogleIdTokenProvider {
                Result.success("google-id-token-xyz")
            }
        )
        val okResult = successUseCase()
        assertTrue(okResult.isSuccess)
        assertEquals(1, repo.googleCalls)
        assertEquals("google-id-token-xyz", repo.lastGoogleToken)
    }

    @Test
    fun `LogOutUseCase clears session and invokes UserSessionDataCleaner`() = runTest {
        val repo = FakeAuthRepository()
        repo.sessionFlow.value = Session("usr_1", "user@bitecoach.ai", "jwt-1", AuthProvider.EMAIL)
        var cleanedCount = 0
        val logOut = LogOutUseCase(
            repository = repo,
            userSessionDataCleaner = UserSessionDataCleaner { cleanedCount++ }
        )

        val result = logOut()
        assertTrue(result.isSuccess)
        assertNull(repo.sessionFlow.value)
        assertEquals(1, cleanedCount)
    }
}

