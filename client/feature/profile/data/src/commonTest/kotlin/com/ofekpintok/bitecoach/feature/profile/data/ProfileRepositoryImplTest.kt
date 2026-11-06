package com.ofekpintok.bitecoach.feature.profile.data

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.core.network.SessionTokenProvider
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import com.ofekpintok.bitecoach.feature.profile.domain.ActivityLevel
import com.ofekpintok.bitecoach.feature.profile.domain.BiologicalSex
import com.ofekpintok.bitecoach.feature.profile.domain.BodyMetrics
import com.ofekpintok.bitecoach.feature.profile.domain.TargetObjective
import com.ofekpintok.bitecoach.mockbackend.ChaosConfig
import com.ofekpintok.bitecoach.mockbackend.MockBackendRouter
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileRepositoryImplTest {

    @Test
    fun `UserDtoMapper maps complete valid payload including BodyMetrics to UserProfile`() {
        val dto = UserDto(
            id = "usr_1",
            name = "Alex Rivera",
            email = "alex@bitecoach.ai",
            dailyGoals = DailyGoalsDto(
                calories = 1850,
                proteinGrams = 139.0,
                carbsGrams = 208.0,
                fatGrams = 51.0,
                waterMl = 2500
            ),
            bodyMetrics = BodyMetricsDto(
                sex = "FEMALE",
                ageYears = 29,
                heightCm = 170,
                weightKg = 67.0,
                activityLevel = "LIGHTLY_ACTIVE",
                objective = "MAINTAIN"
            )
        )

        val result = UserDtoMapper.toDomain(dto)
        assertTrue(result.isSuccess)
        val profile = result.getOrThrow()
        assertEquals("usr_1", profile.id)
        assertEquals(
            DailyGoals(
                calories = 1850,
                proteinGrams = 139.0,
                carbsGrams = 208.0,
                fatGrams = 51.0,
                waterMl = 2500
            ),
            profile.dailyGoals
        )
        assertEquals(
            BodyMetrics(
                sex = BiologicalSex.FEMALE,
                ageYears = 29,
                heightCm = 170,
                weightKg = 67.0,
                activityLevel = ActivityLevel.LIGHTLY_ACTIVE,
                objective = TargetObjective.MAINTAIN
            ),
            profile.bodyMetrics
        )
    }

    @Test
    fun `UserDtoMapper rejects missing or non-positive DailyGoals fields with ValidationException`() {
        val missingGoalsDto = UserDto(
            id = "usr_1",
            name = "Alex Rivera",
            email = "alex@bitecoach.ai",
            dailyGoals = null
        )
        assertIs<AppException.ValidationException>(
            UserDtoMapper.toDomain(missingGoalsDto).exceptionOrNull()
        )

        val nullWaterDto = UserDto(
            id = "usr_1",
            name = "Alex Rivera",
            email = "alex@bitecoach.ai",
            dailyGoals = DailyGoalsDto(
                calories = 1850,
                proteinGrams = 139.0,
                carbsGrams = 208.0,
                fatGrams = 51.0,
                waterMl = null
            )
        )
        assertIs<AppException.ValidationException>(
            UserDtoMapper.toDomain(nullWaterDto).exceptionOrNull()
        )

        val zeroCaloriesDto = UserDto(
            id = "usr_1",
            name = "Alex Rivera",
            email = "alex@bitecoach.ai",
            dailyGoals = DailyGoalsDto(
                calories = 0,
                proteinGrams = 139.0,
                carbsGrams = 208.0,
                fatGrams = 51.0,
                waterMl = 2500
            )
        )
        assertIs<AppException.ValidationException>(
            UserDtoMapper.toDomain(zeroCaloriesDto).exceptionOrNull()
        )
    }

    @Test
    fun `refreshProfile fetches from GET users me and updates local cache and provider flows`() = runTest {
        val router = MockBackendRouter()
        val client = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "dev-token" }
        )
        val store = InMemoryPreferencesStore()
        val repository = ProfileRepositoryImpl(
            remoteDataSource = ProfileRemoteDataSource(client),
            localDataSource = ProfileLocalDataSource(store)
        )

        repository.observeDailyGoals().test {
            assertNull(awaitItem())

            val refreshResult = repository.refreshProfile()
            assertTrue(refreshResult.isSuccess)

            val expectedGoals = DailyGoals(
                calories = 1850,
                proteinGrams = 139.0,
                carbsGrams = 208.0,
                fatGrams = 51.0,
                waterMl = 2500
            )
            assertEquals(expectedGoals, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        repository.observeUserSummary().test {
            val summary = awaitItem()
            assertEquals(
                UserSummary(
                    id = "usr_alex_01",
                    name = "Alex Rivera",
                    email = "alex.rivera@bitecoach.ai"
                ),
                summary
            )
            assertEquals("AR", summary?.initials)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `refreshProfile preserves existing local cache when network fails with 500`() = runTest {
        val router = MockBackendRouter()
        val client = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "dev-token" }
        )
        val store = InMemoryPreferencesStore()
        val repository = ProfileRepositoryImpl(
            remoteDataSource = ProfileRemoteDataSource(client),
            localDataSource = ProfileLocalDataSource(store)
        )

        val firstResult = repository.refreshProfile()
        assertTrue(firstResult.isSuccess)

        router.updateChaos(ChaosConfig(forcedHttpCode = 500))
        val secondResult = repository.refreshProfile()
        assertIs<AppException.ServerException>(secondResult.exceptionOrNull())

        repository.observeProfile().test {
            val cached = awaitItem()
            assertEquals("usr_alex_01", cached?.id)
            assertEquals(1850, cached?.dailyGoals?.calories)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updateGoals sends PUT users me goals and updates local cache and DailyGoalsProvider flow`() = runTest {
        val router = MockBackendRouter()
        val client = HttpClientFactory.create(
            engine = router.createEngine(),
            tokenProvider = SessionTokenProvider { "dev-token" }
        )
        val store = InMemoryPreferencesStore()
        val repository = ProfileRepositoryImpl(
            remoteDataSource = ProfileRemoteDataSource(client),
            localDataSource = ProfileLocalDataSource(store)
        )

        repository.refreshProfile()

        val newGoals = DailyGoals(
            calories = 2200,
            proteinGrams = 165.0,
            carbsGrams = 248.0,
            fatGrams = 61.0,
            waterMl = 3000
        )
        val newMetrics = BodyMetrics(
            sex = BiologicalSex.MALE,
            ageYears = 31,
            heightCm = 180,
            weightKg = 78.0,
            activityLevel = ActivityLevel.MODERATELY_ACTIVE,
            objective = TargetObjective.GAIN
        )

        repository.observeDailyGoals().test {
            assertEquals(1850, awaitItem()?.calories)

            val updateResult = repository.updateGoals(newGoals, newMetrics)
            assertTrue(updateResult.isSuccess)

            assertEquals(newGoals, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        // Verify mock server also persisted the updated goals across subsequent GET /users/me
        val refreshed = repository.refreshProfile().getOrThrow()
        assertEquals(newGoals, refreshed.dailyGoals)
        assertEquals(newMetrics, refreshed.bodyMetrics)
        assertTrue(refreshed.goalsConfigured)
    }

    @Test
    fun `UserDtoMapper maps goalsConfigured false and clearCache removes cached profile`() = runTest {
        val unconfiguredDto = UserDto(
            id = "usr_2",
            name = "Dana",
            email = "dana@bitecoach.ai",
            dailyGoals = DailyGoalsDto(
                calories = 1850,
                proteinGrams = 139.0,
                carbsGrams = 208.0,
                fatGrams = 51.0,
                waterMl = 2500
            ),
            goalsConfigured = false
        )
        val mapped = UserDtoMapper.toDomain(unconfiguredDto).getOrThrow()
        assertEquals(false, mapped.goalsConfigured)

        val store = InMemoryPreferencesStore()
        val localDataSource = ProfileLocalDataSource(store)
        localDataSource.saveProfile(mapped)
        assertEquals(mapped, localDataSource.getProfile())

        localDataSource.clearProfile()
        assertNull(localDataSource.getProfile())
    }
}
