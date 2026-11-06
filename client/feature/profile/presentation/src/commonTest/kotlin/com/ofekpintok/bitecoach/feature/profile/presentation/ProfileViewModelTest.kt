package com.ofekpintok.bitecoach.feature.profile.presentation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.navigation.ProfileMode
import com.ofekpintok.bitecoach.feature.profile.domain.ActivityLevel
import com.ofekpintok.bitecoach.feature.profile.domain.BiologicalSex
import com.ofekpintok.bitecoach.feature.profile.domain.BodyMetrics
import com.ofekpintok.bitecoach.feature.profile.domain.ObserveProfileUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.ProfileRepository
import com.ofekpintok.bitecoach.feature.profile.domain.RefreshProfileUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.SaveProfileGoalsUseCase
import com.ofekpintok.bitecoach.feature.profile.domain.TargetObjective
import com.ofekpintok.bitecoach.feature.profile.domain.UserProfile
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeProfileRepository(
        initialProfile: UserProfile? = null,
        var nextRefreshResult: Result<UserProfile> = Result.success(SAMPLE_PROFILE),
        var nextUpdateResult: Result<UserProfile>? = null
    ) : ProfileRepository {
        private val state = MutableStateFlow(initialProfile)

        override fun observeProfile(): Flow<UserProfile?> = state

        override suspend fun refreshProfile(): Result<UserProfile> {
            nextRefreshResult.onSuccess { state.value = it }
            return nextRefreshResult
        }

        override suspend fun updateGoals(
            dailyGoals: DailyGoals,
            bodyMetrics: BodyMetrics?
        ): Result<UserProfile> {
            val custom = nextUpdateResult
            if (custom != null) {
                custom.onSuccess { state.value = it }
                return custom
            }
            val base = state.value ?: SAMPLE_PROFILE
            val updated = base.copy(
                dailyGoals = dailyGoals,
                bodyMetrics = bodyMetrics ?: base.bodyMetrics,
                goalsConfigured = true,
            )
            state.value = updated
            return Result.success(updated)
        }
    }

    private fun createViewModel(
        repo: FakeProfileRepository,
        mode: ProfileMode = ProfileMode.TAB,
    ): ProfileViewModel =
        ProfileViewModel(
            observeProfileUseCase = ObserveProfileUseCase(repo),
            refreshProfileUseCase = RefreshProfileUseCase(repo),
            saveProfileGoalsUseCase = SaveProfileGoalsUseCase(repo),
            mode = mode,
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
    fun `initial load populates draftGoals splitPercentages and waterGlassesEquivalent with hasUnsavedChanges false`() = runTest(testDispatcher) {
        val repo = FakeProfileRepository()
        val viewModel = createViewModel(repo)

        viewModel.uiState.test {
            assertEquals(ProfileUiState(isLoading = true), awaitItem())
            advanceUntilIdle()
            val loaded = expectMostRecentItem()
            assertFalse(loaded.isLoading)
            assertFalse(loaded.isError)
            assertEquals(SAMPLE_PROFILE.dailyGoals, loaded.draftGoals)
            assertEquals(30, loaded.splitPercentages.proteinPct)
            assertEquals(45, loaded.splitPercentages.carbsPct)
            assertEquals(25, loaded.splitPercentages.fatPct)
            assertEquals(10, loaded.waterGlassesEquivalent)
            assertFalse(loaded.hasUnsavedChanges)
            assertFalse(loaded.isSaveEnabled)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `initial refresh failure with no cache sets isError true without emitting snackbar`() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(
            initialProfile = null,
            nextRefreshResult = Result.failure(
                AppException.NetworkException(httpCode = null, message = "Offline")
            )
        )
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.uiState.test {
                assertEquals(ProfileUiState(isLoading = true), awaitItem())
                advanceUntilIdle()
                val errorState = expectMostRecentItem()
                assertFalse(errorState.isLoading)
                assertTrue(errorState.isError)
                assertNull(errorState.draftGoals)
                cancelAndIgnoreRemainingEvents()
            }
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `manual pull to refresh failure keeps cached profile on screen and emits ShowSnackbar effect`() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(
            initialProfile = SAMPLE_PROFILE,
            nextRefreshResult = Result.success(SAMPLE_PROFILE)
        )
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.uiState.test {
                advanceUntilIdle()
                val loaded = expectMostRecentItem()
                assertEquals(SAMPLE_PROFILE.dailyGoals, loaded.draftGoals)

                repo.nextRefreshResult = Result.failure(
                    AppException.ServerException(httpCode = 500, message = "Server down")
                )
                viewModel.onAction(ProfileAction.Refresh)
                advanceUntilIdle()

                val afterFail = viewModel.uiState.value
                assertFalse(afterFail.isError)
                assertEquals(SAMPLE_PROFILE.dailyGoals, afterFail.draftGoals)
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(ProfileEffect.ShowSnackbar("Server down"), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `UpdateCalories scales all macro grams proportionally and sets hasUnsavedChanges true`() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(initialProfile = SAMPLE_PROFILE)
        val viewModel = createViewModel(repo)

        viewModel.uiState.test {
            advanceUntilIdle()
            expectMostRecentItem()

            viewModel.onAction(ProfileAction.UpdateCalories(2000))
            advanceUntilIdle()

            val updated = expectMostRecentItem()
            assertTrue(updated.hasUnsavedChanges)
            assertEquals(2000, updated.draftGoals?.calories)
            assertEquals(150.0, updated.draftGoals?.proteinGrams)
            assertEquals(225.0, updated.draftGoals?.carbsGrams)
            assertEquals(56.0, updated.draftGoals?.fatGrams)
            assertEquals(100, updated.splitPercentages.totalPct)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `UpdateProteinGrams increases calories count and recomputes split percentages`() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(initialProfile = SAMPLE_PROFILE)
        val viewModel = createViewModel(repo)

        viewModel.uiState.test {
            advanceUntilIdle()
            expectMostRecentItem()

            // Increase protein from 139g to 160g (+21g * 4 = +84 kcal -> 1931 kcal)
            viewModel.onAction(ProfileAction.UpdateProteinGrams(160.0))
            advanceUntilIdle()

            val updated = expectMostRecentItem()
            assertTrue(updated.hasUnsavedChanges)
            assertEquals(1931, updated.draftGoals?.calories)
            assertEquals(160.0, updated.draftGoals?.proteinGrams)
            assertEquals(208.0, updated.draftGoals?.carbsGrams)
            assertEquals(51.0, updated.draftGoals?.fatGrams)
            assertEquals(100, updated.splitPercentages.totalPct)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `OpenWizardSheet UpdateWizardObjective and ApplyWizardBaseline calculates smart targets and closes sheet`() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(initialProfile = SAMPLE_PROFILE)
        val viewModel = createViewModel(repo)

        viewModel.uiState.test {
            advanceUntilIdle()
            expectMostRecentItem()

            viewModel.onAction(ProfileAction.OpenWizardSheet)
            advanceUntilIdle()
            val sheetOpen = expectMostRecentItem()
            assertNotNull(sheetOpen.wizardSheet)
            assertEquals(TargetObjective.MAINTAIN, sheetOpen.wizardSheet?.metrics?.objective)

            viewModel.onAction(ProfileAction.UpdateWizardObjective(TargetObjective.GAIN))
            advanceUntilIdle()
            assertEquals(TargetObjective.GAIN, expectMostRecentItem().wizardSheet?.metrics?.objective)

            viewModel.onAction(ProfileAction.ApplyWizardBaseline)
            advanceUntilIdle()
            val applied = expectMostRecentItem()
            assertNull(applied.wizardSheet)
            assertTrue(applied.hasUnsavedChanges)
            // 1961.4 + 300 = 2261.4 -> nearest 25 = 2250 kcal
            assertEquals(2250, applied.draftGoals?.calories)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `SaveChanges persists updated draftGoals resets hasUnsavedChanges false and emits confirmation snackbar`() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(initialProfile = SAMPLE_PROFILE)
        val viewModel = createViewModel(repo)

        viewModel.effects.test {
            viewModel.uiState.test {
                advanceUntilIdle()
                expectMostRecentItem()

                viewModel.onAction(ProfileAction.StepWater(deltaMl = 250))
                advanceUntilIdle()
                val dirty = expectMostRecentItem()
                assertEquals(2750, dirty.draftGoals?.waterMl)
                assertEquals(11, dirty.waterGlassesEquivalent)
                assertTrue(dirty.hasUnsavedChanges)

                viewModel.onAction(ProfileAction.SaveChanges)
                advanceUntilIdle()
                val saved = expectMostRecentItem()
                assertFalse(saved.isSaving)
                assertFalse(saved.hasUnsavedChanges)
                assertEquals(2750, saved.draftGoals?.waterMl)
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(ProfileEffect.ShowSnackbar("Goals saved"), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `in ONBOARDING mode isSaveEnabled is true even when hasUnsavedChanges is false and SaveChanges emits NavigateToMain`() = runTest(testDispatcher) {
        val repo = FakeProfileRepository(initialProfile = SAMPLE_PROFILE.copy(goalsConfigured = false))
        val viewModel = createViewModel(repo, mode = ProfileMode.ONBOARDING)

        viewModel.effects.test {
            viewModel.uiState.test {
                advanceUntilIdle()
                val loaded = expectMostRecentItem()
                assertEquals(ProfileMode.ONBOARDING, loaded.mode)
                assertFalse(loaded.hasUnsavedChanges)
                assertTrue(loaded.isSaveEnabled)

                viewModel.onAction(ProfileAction.SaveChanges)
                advanceUntilIdle()
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(ProfileEffect.NavigateToMain, awaitItem())
            expectNoEvents()
        }
    }

    companion object {
        private val SAMPLE_PROFILE = UserProfile(
            id = "usr_alex_01",
            name = "Alex Rivera",
            email = "alex.rivera@bitecoach.ai",
            dailyGoals = DailyGoals(
                calories = 1850,
                proteinGrams = 139.0,
                carbsGrams = 208.0,
                fatGrams = 51.0,
                waterMl = 2500
            ),
            bodyMetrics = BodyMetrics(
                sex = BiologicalSex.FEMALE,
                ageYears = 29,
                heightCm = 170,
                weightKg = 67.0,
                activityLevel = ActivityLevel.LIGHTLY_ACTIVE,
                objective = TargetObjective.MAINTAIN
            )
        )
    }
}
