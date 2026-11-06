package com.ofekpintok.bitecoach.feature.auth.data

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.auth.domain.AuthCredentials
import com.ofekpintok.bitecoach.mockbackend.MockBackendRouter
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthRepositoryImplTest {

    private fun createFixture(router: MockBackendRouter = MockBackendRouter()): Triple<AuthRepositoryImpl, SessionLocalDataSource, MockBackendRouter> {
        val store = InMemoryPreferencesStore()
        val sessionLocalDataSource = SessionLocalDataSource(store)
        val httpClient = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = sessionLocalDataSource
        )
        val remoteDataSource = AuthRemoteDataSource(httpClient)
        val repository = AuthRepositoryImpl(
            remoteDataSource = remoteDataSource,
            localDataSource = sessionLocalDataSource
        )
        return Triple(repository, sessionLocalDataSource, router)
    }

    @Test
    fun `signUp stores session updates SessionTokenProvider and returns goalsConfigured false`() = runTest {
        val (repository, sessionStore, _) = createFixture()

        val result = repository.signUp(
            AuthCredentials(email = "dana@bitecoach.ai", password = "password123")
        )

        assertTrue(result.isSuccess)
        val authUser = result.getOrThrow()
        assertEquals("dana@bitecoach.ai", authUser.session.email)
        assertEquals(AuthProvider.EMAIL, authUser.session.authProvider)
        assertFalse(authUser.goalsConfigured)
        assertEquals(authUser.session.accessToken, sessionStore.getAccessToken())

        repository.observeSession().test {
            assertEquals(authUser.session, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signUp with duplicate email returns 409 ValidationException and does not overwrite session`() = runTest {
        val (repository, sessionStore, _) = createFixture()

        val result = repository.signUp(
            AuthCredentials(email = "alex.rivera@bitecoach.ai", password = "password123")
        )

        assertTrue(result.isFailure)
        assertIs<AppException.ValidationException>(result.exceptionOrNull())
        assertNull(sessionStore.getAccessToken())
    }

    @Test
    fun `logIn with valid credentials stores session and wrong password returns UnauthorizedException`() = runTest {
        val (repository, sessionStore, _) = createFixture()

        val badResult = repository.logIn(
            AuthCredentials(email = "alex.rivera@bitecoach.ai", password = "wrong-password")
        )
        assertTrue(badResult.isFailure)
        assertIs<AppException.UnauthorizedException>(badResult.exceptionOrNull())
        assertNull(sessionStore.getAccessToken())

        val okResult = repository.logIn(
            AuthCredentials(email = "alex.rivera@bitecoach.ai", password = "password123")
        )
        assertTrue(okResult.isSuccess)
        val authUser = okResult.getOrThrow()
        assertEquals("usr_alex_01", authUser.session.userId)
        assertTrue(authUser.goalsConfigured)
        assertEquals("mock-jwt-usr_alex_01", sessionStore.getAccessToken())
    }

    @Test
    fun `signInWithGoogle exchanges idToken and stores GOOGLE session`() = runTest {
        val (repository, sessionStore, _) = createFixture()

        val result = repository.signInWithGoogle("token-sarah-1")

        assertTrue(result.isSuccess)
        val authUser = result.getOrThrow()
        assertEquals(AuthProvider.GOOGLE, authUser.session.authProvider)
        assertFalse(authUser.goalsConfigured)
        assertEquals(authUser.session.accessToken, sessionStore.getAccessToken())
    }

    @Test
    fun `logOut clears stored session and SessionTokenProvider token`() = runTest {
        val (repository, sessionStore, _) = createFixture()
        repository.logIn(AuthCredentials(email = "alex.rivera@bitecoach.ai", password = "password123"))

        repository.logOut()

        assertNull(sessionStore.getAccessToken())
        repository.observeSession().test {
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
