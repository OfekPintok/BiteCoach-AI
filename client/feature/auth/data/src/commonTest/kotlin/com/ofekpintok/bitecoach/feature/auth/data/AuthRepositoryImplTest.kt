package com.ofekpintok.bitecoach.feature.auth.data

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.datastore.EncryptedPreferencesSecureStorage
import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.core.datastore.PlatformTestCipherEngine
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.auth.domain.AuthCredentials
import com.ofekpintok.bitecoach.mockbackend.MockBackendRouter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class AuthRepositoryImplTest {

    private data class AuthTestFixture(
        val repository: AuthRepositoryImpl,
        val sessionLocalDataSource: SessionLocalDataSource,
        val rawBackingStore: InMemoryPreferencesStore,
        val router: MockBackendRouter
    )

    private fun createFixture(router: MockBackendRouter = MockBackendRouter()): AuthTestFixture {
        val rawBackingStore = InMemoryPreferencesStore()
        val secureStorage = EncryptedPreferencesSecureStorage(
            backingStore = rawBackingStore,
            cipherEngine = PlatformTestCipherEngine.createAesGcmEngine()
        )
        val sessionLocalDataSource = SessionLocalDataSource(secureStorage = secureStorage)
        val httpClient = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = sessionLocalDataSource
        )
        val remoteDataSource = AuthRemoteDataSource(httpClient)
        val repository = AuthRepositoryImpl(
            remoteDataSource = remoteDataSource,
            localDataSource = sessionLocalDataSource
        )
        return AuthTestFixture(repository, sessionLocalDataSource, rawBackingStore, router)
    }

    @Test
    fun `signUp stores session updates SessionTokenProvider and returns goalsConfigured false`() = runTest {
        val (repository, sessionStore, _, _) = createFixture()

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
        val (repository, sessionStore, _, _) = createFixture()

        val result = repository.signUp(
            AuthCredentials(email = "alex.rivera@bitecoach.ai", password = "password123")
        )

        assertTrue(result.isFailure)
        assertIs<AppException.ValidationException>(result.exceptionOrNull())
        assertNull(sessionStore.getAccessToken())
    }

    @Test
    fun `logIn with valid credentials stores session and wrong password returns UnauthorizedException`() = runTest {
        val (repository, sessionStore, _, _) = createFixture()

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
    fun `session credentials and JWT are encrypted at rest and never stored in plaintext preferences`() = runTest {
        val (repository, sessionStore, rawBackingStore, _) = createFixture()

        val okResult = repository.logIn(
            AuthCredentials(email = "alex.rivera@bitecoach.ai", password = "password123")
        )
        assertTrue(okResult.isSuccess)
        assertEquals("mock-jwt-usr_alex_01", sessionStore.getAccessToken())

        // Plaintext key must not exist in raw preferences
        assertNull(rawBackingStore.getString(SessionLocalDataSource.KEY_SESSION_JSON))

        // Encrypted entry must exist and must NOT contain plaintext JWT or email
        val encryptedEntry = rawBackingStore.getString(
            EncryptedPreferencesSecureStorage.encryptedKey(SessionLocalDataSource.KEY_SESSION_JSON)
        )
        assertNotNull(encryptedEntry)
        assertFalse(encryptedEntry.contains("mock-jwt-usr_alex_01"))
        assertFalse(encryptedEntry.contains("alex.rivera@bitecoach.ai"))
    }

    @Test
    fun `signInWithGoogle exchanges idToken and stores GOOGLE session`() = runTest {
        val (repository, sessionStore, _, _) = createFixture()

        val result = repository.signInWithGoogle("token-sarah-1")

        assertTrue(result.isSuccess)
        val authUser = result.getOrThrow()
        assertEquals(AuthProvider.GOOGLE, authUser.session.authProvider)
        assertFalse(authUser.goalsConfigured)
        assertEquals(authUser.session.accessToken, sessionStore.getAccessToken())
    }

    @Test
    fun `logOut clears stored session and SessionTokenProvider token`() = runTest {
        val (repository, sessionStore, _, _) = createFixture()
        repository.logIn(AuthCredentials(email = "alex.rivera@bitecoach.ai", password = "password123"))

        repository.logOut()

        assertNull(sessionStore.getAccessToken())
        repository.observeSession().test {
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
