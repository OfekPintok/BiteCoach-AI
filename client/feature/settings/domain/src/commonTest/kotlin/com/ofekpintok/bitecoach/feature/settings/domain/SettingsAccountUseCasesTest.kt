package com.ofekpintok.bitecoach.feature.settings.domain

import com.ofekpintok.bitecoach.feature.auth.api.Session
import com.ofekpintok.bitecoach.feature.auth.api.SessionProvider
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.NotificationPreferences
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsAccountUseCasesTest {

    private class FakeSessionProvider : SessionProvider {
        val sessionFlow = MutableStateFlow<Session?>(null)
        var clearSessionCallCount = 0

        override fun observeSession(): Flow<Session?> = sessionFlow

        override suspend fun clearSession() {
            clearSessionCallCount++
            sessionFlow.value = null
        }
    }

    private class FakeSettingsRepository : SettingsRepository {
        var deleteAccountResult: Result<Unit> = Result.success(Unit)
        var deleteAccountCallCount = 0

        override suspend fun deleteAccount(): Result<Unit> {
            deleteAccountCallCount++
            return deleteAccountResult
        }

        override fun observeNotificationPreferences(): Flow<NotificationPreferences> =
            MutableStateFlow(NotificationPreferences())

        override suspend fun setSkippedMealsEnabled(enabled: Boolean): Result<Unit> = Result.success(Unit)
        override suspend fun setHydrationAlertsEnabled(enabled: Boolean): Result<Unit> = Result.success(Unit)
        override suspend fun setQuietHours(quietHours: QuietHours): Result<Unit> = Result.success(Unit)
        override fun observeAppLanguage(): Flow<AppLanguage> = MutableStateFlow(AppLanguage.SYSTEM)
        override suspend fun setAppLanguage(language: AppLanguage): Result<Unit> = Result.success(Unit)
        override suspend fun syncSettings(): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun `LogOutFromSettingsUseCase calls sessionProvider clearSession`() = runTest {
        val sessionProvider = FakeSessionProvider()
        val useCase = LogOutFromSettingsUseCase(sessionProvider)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(1, sessionProvider.clearSessionCallCount)
    }

    @Test
    fun `DeleteAccountUseCase on success calls repo and clears session`() = runTest {
        val sessionProvider = FakeSessionProvider()
        val repo = FakeSettingsRepository().apply {
            deleteAccountResult = Result.success(Unit)
        }
        val useCase = DeleteAccountUseCase(repo, sessionProvider)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(1, repo.deleteAccountCallCount)
        assertEquals(1, sessionProvider.clearSessionCallCount)
    }

    @Test
    fun `DeleteAccountUseCase on failure does not clear session`() = runTest {
        val sessionProvider = FakeSessionProvider()
        val repo = FakeSettingsRepository().apply {
            deleteAccountResult = Result.failure(IllegalStateException("Server error"))
        }
        val useCase = DeleteAccountUseCase(repo, sessionProvider)

        val result = useCase()

        assertFalse(result.isSuccess)
        assertEquals(1, repo.deleteAccountCallCount)
        assertEquals(0, sessionProvider.clearSessionCallCount)
    }
}
