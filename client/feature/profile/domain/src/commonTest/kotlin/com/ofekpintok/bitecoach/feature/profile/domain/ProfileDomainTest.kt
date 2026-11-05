package com.ofekpintok.bitecoach.feature.profile.domain

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import com.ofekpintok.bitecoach.feature.profile.api.UserSummaryProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileDomainTest {

    private class FakeProfileRepository(
        var nextRefreshResult: Result<UserProfile> = Result.success(SAMPLE_PROFILE)
    ) : ProfileRepository, DailyGoalsProvider, UserSummaryProvider {
        private val state = MutableStateFlow<UserProfile?>(null)

        override fun observeProfile(): Flow<UserProfile?> = state
        override fun observeDailyGoals(): Flow<DailyGoals?> = state.map { it?.dailyGoals }
        override fun observeUserSummary(): Flow<UserSummary?> = state.map { it?.toUserSummary() }

        override suspend fun refreshProfile(): Result<UserProfile> {
            nextRefreshResult.onSuccess { state.value = it }
            return nextRefreshResult
        }

        override suspend fun updateGoals(
            dailyGoals: DailyGoals,
            bodyMetrics: BodyMetrics?
        ): Result<UserProfile> {
            val base = state.value ?: SAMPLE_PROFILE
            val updated = base.copy(
                dailyGoals = dailyGoals,
                bodyMetrics = bodyMetrics ?: base.bodyMetrics
            )
            state.value = updated
            return Result.success(updated)
        }
    }

    @Test
    fun `MacroTargetCalculator adjustCalories scales protein carbs and fat grams proportionally while preserving split percentages`() {
        val base = DailyGoals(
            calories = 1850,
            proteinGrams = 139.0,
            carbsGrams = 208.0,
            fatGrams = 51.0,
            waterMl = 2500
        )
        val initialSplit = MacroTargetCalculator.computeSplitPercentages(base)
        assertEquals(30, initialSplit.proteinPct)
        assertEquals(45, initialSplit.carbsPct)
        assertEquals(25, initialSplit.fatPct)
        assertEquals(100, initialSplit.totalPct)

        val scaled = MacroTargetCalculator.adjustCalories(base, newCalories = 2000)
        assertEquals(2000, scaled.calories)
        assertEquals(150.0, scaled.proteinGrams)
        assertEquals(225.0, scaled.carbsGrams)
        assertEquals(56.0, scaled.fatGrams)

        val scaledSplit = MacroTargetCalculator.computeSplitPercentages(scaled)
        assertEquals(30, scaledSplit.proteinPct)
        assertEquals(45, scaledSplit.carbsPct)
        assertEquals(25, scaledSplit.fatPct)
        assertEquals(100, scaledSplit.totalPct)
    }

    @Test
    fun `MacroTargetCalculator adjustProteinGrams adjustCarbsGrams adjustFatGrams increases total calories and recomputes 100 percent split`() {
        val base = DailyGoals(
            calories = 1850,
            proteinGrams = 139.0,
            carbsGrams = 208.0,
            fatGrams = 51.0,
            waterMl = 2500
        )

        // Increase protein by 21g (139g -> 160g): 160*4 + 208*4 + 51*9 = 640 + 832 + 459 = 1931 kcal
        val afterProtein = MacroTargetCalculator.adjustProteinGrams(base, newProteinGrams = 160.0)
        assertEquals(1931, afterProtein.calories)
        assertEquals(160.0, afterProtein.proteinGrams)
        assertEquals(208.0, afterProtein.carbsGrams)
        assertEquals(51.0, afterProtein.fatGrams)
        assertEquals(100, MacroTargetCalculator.computeSplitPercentages(afterProtein).totalPct)

        // Increase carbs to 250g: 160*4 + 250*4 + 51*9 = 640 + 1000 + 459 = 2099 kcal
        val afterCarbs = MacroTargetCalculator.adjustCarbsGrams(afterProtein, newCarbsGrams = 250.0)
        assertEquals(2099, afterCarbs.calories)
        assertEquals(250.0, afterCarbs.carbsGrams)
        assertEquals(100, MacroTargetCalculator.computeSplitPercentages(afterCarbs).totalPct)

        // Increase fat to 60g: 160*4 + 250*4 + 60*9 = 640 + 1000 + 540 = 2180 kcal
        val afterFat = MacroTargetCalculator.adjustFatGrams(afterCarbs, newFatGrams = 60.0)
        assertEquals(2180, afterFat.calories)
        assertEquals(60.0, afterFat.fatGrams)
        assertEquals(100, MacroTargetCalculator.computeSplitPercentages(afterFat).totalPct)
    }

    @Test
    fun `MacroTargetCalculator adjustWaterMl snaps to 250ml steps and clamps to 1000 to 5000ml`() {
        val base = SAMPLE_PROFILE.dailyGoals
        assertEquals(2750, MacroTargetCalculator.adjustWaterMl(base, 2700).waterMl)
        assertEquals(1000, MacroTargetCalculator.adjustWaterMl(base, 500).waterMl)
        assertEquals(5000, MacroTargetCalculator.adjustWaterMl(base, 6500).waterMl)
    }

    @Test
    fun `CalculateBaselineGoalsUseCase computes Mifflin St Jeor TDEE rounded to 25 kcal steps with 30-45-25 macro split`() {
        val useCase = CalculateBaselineGoalsUseCase()
        // Female, 29 yrs, 170 cm, 67 kg, Lightly Active (1.375), Maintain (0):
        // BMR = 10*67 + 6.25*170 - 5*29 - 161 = 670 + 1062.5 - 145 - 161 = 1426.5
        // TDEE = 1426.5 * 1.375 = 1961.4375 -> nearest 25 kcal = 1950 kcal
        // Protein = round(1950 * 0.30 / 4) = 146g, Carbs = round(1950 * 0.45 / 4) = 219g, Fat = round(1950 * 0.25 / 9) = 54g
        // Water = 67 * 35 = 2345ml -> nearest 250ml = 2250ml
        val metrics = BodyMetrics(
            sex = BiologicalSex.FEMALE,
            ageYears = 29,
            heightCm = 170,
            weightKg = 67.0,
            activityLevel = ActivityLevel.LIGHTLY_ACTIVE,
            objective = TargetObjective.MAINTAIN
        )
        val result = useCase(metrics)
        assertTrue(result.isSuccess)
        val goals = result.getOrThrow()
        assertEquals(1950, goals.calories)
        assertEquals(146.0, goals.proteinGrams)
        assertEquals(219.0, goals.carbsGrams)
        assertEquals(54.0, goals.fatGrams)
        assertEquals(2250, goals.waterMl)
    }

    @Test
    fun `CalculateBaselineGoalsUseCase rejects non-positive body metrics with ValidationException`() {
        val useCase = CalculateBaselineGoalsUseCase()
        val invalid = BodyMetrics(
            sex = BiologicalSex.MALE,
            ageYears = 0,
            heightCm = 180,
            weightKg = 75.0,
            activityLevel = ActivityLevel.SEDENTARY,
            objective = TargetObjective.LOSE
        )
        assertIs<AppException.ValidationException>(useCase(invalid).exceptionOrNull())
    }

    @Test
    fun `ObserveProfileUseCase ObserveDailyGoalsUseCase ObserveUserSummaryUseCase RefreshProfileUseCase and SaveProfileGoalsUseCase emit and persist updates`() = runTest {
        val repo = FakeProfileRepository()
        val observeProfile = ObserveProfileUseCase(repo)
        val observeGoals = ObserveDailyGoalsUseCase(repo)
        val observeSummary = ObserveUserSummaryUseCase(repo)
        val refreshProfile = RefreshProfileUseCase(repo)
        val saveGoals = SaveProfileGoalsUseCase(repo)

        observeProfile().test {
            assertNull(awaitItem())

            refreshProfile()
            assertEquals(SAMPLE_PROFILE, awaitItem())

            val updatedGoals = SAMPLE_PROFILE.dailyGoals.copy(calories = 2100, waterMl = 3000)
            val saveResult = saveGoals(updatedGoals, SAMPLE_PROFILE.bodyMetrics)
            assertTrue(saveResult.isSuccess)
            assertEquals(updatedGoals, awaitItem()?.dailyGoals)

            cancelAndIgnoreRemainingEvents()
        }

        observeGoals().test {
            assertEquals(2100, awaitItem()?.calories)
            cancelAndIgnoreRemainingEvents()
        }

        observeSummary().test {
            assertEquals("AR", awaitItem()?.initials)
            cancelAndIgnoreRemainingEvents()
        }

        // Reject invalid goals <= 0
        val badGoals = SAMPLE_PROFILE.dailyGoals.copy(calories = 0)
        assertIs<AppException.ValidationException>(
            saveGoals(badGoals, null).exceptionOrNull()
        )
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
