package com.ofekpintok.bitecoach.feature.auth.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.navigation.AuthTab
import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.auth.api.Session
import com.ofekpintok.bitecoach.feature.auth.domain.AuthCredentials
import com.ofekpintok.bitecoach.feature.auth.domain.AuthRepository
import com.ofekpintok.bitecoach.feature.auth.domain.AuthenticatedUser
import com.ofekpintok.bitecoach.feature.auth.domain.GoogleIdTokenProvider
import com.ofekpintok.bitecoach.feature.auth.domain.LogInUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.SignInWithGoogleUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.SignUpUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAuthRepository : AuthRepository {
        val session = MutableStateFlow<Session?>(null)
        var nextRegisterResult: Result<AuthenticatedUser> = Result.success(
            AuthenticatedUser(
                session = Session("usr_1", "alex@bitecoach.ai", "tok_1", AuthProvider.EMAIL),
                goalsConfigured = false,
            )
        )
        var nextLoginResult: Result<AuthenticatedUser> = Result.success(
            AuthenticatedUser(
                session = Session("usr_1", "alex@bitecoach.ai", "tok_1", AuthProvider.EMAIL),
                goalsConfigured = true,
            )
        )
        var nextGoogleResult: Result<AuthenticatedUser> = Result.success(
            AuthenticatedUser(
                session = Session("usr_g", "google@bitecoach.ai", "tok_g", AuthProvider.GOOGLE),
                goalsConfigured = false,
            )
        )
        var registerCallCount = 0

        override fun observeSession(): Flow<Session?> = session

        override suspend fun signUp(credentials: AuthCredentials): Result<AuthenticatedUser> {
            registerCallCount++
            nextRegisterResult.onSuccess { session.value = it.session }
            return nextRegisterResult
        }

        override suspend fun logIn(credentials: AuthCredentials): Result<AuthenticatedUser> {
            nextLoginResult.onSuccess { session.value = it.session }
            return nextLoginResult
        }

        override suspend fun signInWithGoogle(idToken: String): Result<AuthenticatedUser> {
            nextGoogleResult.onSuccess { session.value = it.session }
            return nextGoogleResult
        }

        override suspend fun logOut(): Result<Unit> {
            session.value = null
            return Result.success(Unit)
        }

        override suspend fun clearSession() {
            session.value = null
        }
    }

    private fun createViewModel(
        repo: FakeAuthRepository,
        tokenProvider: GoogleIdTokenProvider = GoogleIdTokenProvider { Result.success("google_tok") },
    ): AuthViewModel = AuthViewModel(
        signUpUseCase = SignUpUseCase(repo),
        logInUseCase = LogInUseCase(repo),
        signInWithGoogleUseCase = SignInWithGoogleUseCase(repo, tokenProvider),
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `SelectTab switches between SIGN_UP and LOG_IN and clears any validation error`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val viewModel = createViewModel(repo)

        viewModel.onAction(AuthAction.SubmitEmailAuth)
        advanceUntilIdle()
        assertEquals(AuthErrorCode.INVALID_EMAIL, viewModel.uiState.value.errorCode)

        viewModel.onAction(AuthAction.SelectTab(AuthTab.LOG_IN))
        assertEquals(AuthTab.LOG_IN, viewModel.uiState.value.selectedTab)
        assertNull(viewModel.uiState.value.errorCode)
    }

    @Test
    fun `TogglePasswordVisibility flips isPasswordVisible`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val viewModel = createViewModel(repo)

        assertFalse(viewModel.uiState.value.isPasswordVisible)
        viewModel.onAction(AuthAction.TogglePasswordVisibility)
        assertTrue(viewModel.uiState.value.isPasswordVisible)
        viewModel.onAction(AuthAction.TogglePasswordVisibility)
        assertFalse(viewModel.uiState.value.isPasswordVisible)
    }

    @Test
    fun `SubmitEmailAuth on SIGN_UP with invalid email sets INVALID_EMAIL errorCode without calling repository`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val viewModel = createViewModel(repo)

        viewModel.onAction(AuthAction.UpdateEmail("not-an-email"))
        viewModel.onAction(AuthAction.UpdatePassword("password123"))
        viewModel.onAction(AuthAction.SubmitEmailAuth)
        advanceUntilIdle()

        assertEquals(AuthErrorCode.INVALID_EMAIL, viewModel.uiState.value.errorCode)
        assertEquals(0, repo.registerCallCount)
    }

    @Test
    fun `SubmitEmailAuth on SIGN_UP with short password sets PASSWORD_TOO_SHORT errorCode`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val viewModel = createViewModel(repo)

        viewModel.onAction(AuthAction.UpdateEmail("alex@bitecoach.ai"))
        viewModel.onAction(AuthAction.UpdatePassword("short"))
        viewModel.onAction(AuthAction.SubmitEmailAuth)
        advanceUntilIdle()

        assertEquals(AuthErrorCode.PASSWORD_TOO_SHORT, viewModel.uiState.value.errorCode)
        assertEquals(0, repo.registerCallCount)
    }

    @Test
    fun `SubmitEmailAuth on SIGN_UP with valid credentials emits NavigateToOnboardingProfile when goalsConfigured is false`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.onAction(AuthAction.UpdateEmail("alex@bitecoach.ai"))
            viewModel.onAction(AuthAction.UpdatePassword("password123"))
            viewModel.onAction(AuthAction.SubmitEmailAuth)
            advanceUntilIdle()

            assertEquals(AuthEffect.NavigateToOnboardingProfile, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `SubmitEmailAuth on LOG_IN with existing user whose goalsConfigured is true emits NavigateToMain`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.onAction(AuthAction.SelectTab(AuthTab.LOG_IN))
            viewModel.onAction(AuthAction.UpdateEmail("alex@bitecoach.ai"))
            viewModel.onAction(AuthAction.UpdatePassword("password123"))
            viewModel.onAction(AuthAction.SubmitEmailAuth)
            advanceUntilIdle()

            assertEquals(AuthEffect.NavigateToMain, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `ContinueWithGoogle emits NavigateToOnboardingProfile for new user and sets SUBMISSION_FAILED on error`() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.onAction(AuthAction.ContinueWithGoogle)
            advanceUntilIdle()
            assertEquals(AuthEffect.NavigateToOnboardingProfile, awaitItem())

            repo.nextGoogleResult = Result.failure(AppException.ValidationException("Google auth failed"))
            viewModel.onAction(AuthAction.ContinueWithGoogle)
            advanceUntilIdle()

            assertEquals(AuthErrorCode.SUBMISSION_FAILED, viewModel.uiState.value.errorCode)
            assertEquals("Google auth failed", viewModel.uiState.value.serverErrorMessage)
            expectNoEvents()
        }
    }
}
