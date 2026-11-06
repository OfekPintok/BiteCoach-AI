package com.ofekpintok.bitecoach.feature.profile.data

import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import com.ofekpintok.bitecoach.feature.profile.api.UserSummaryProvider
import com.ofekpintok.bitecoach.feature.profile.domain.BodyMetrics
import com.ofekpintok.bitecoach.feature.profile.domain.ProfileRepository
import com.ofekpintok.bitecoach.feature.profile.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ProfileRepositoryImpl(
    private val remoteDataSource: ProfileRemoteDataSource,
    private val localDataSource: ProfileLocalDataSource
) : ProfileRepository, DailyGoalsProvider, UserSummaryProvider {

    override fun observeProfile(): Flow<UserProfile?> =
        localDataSource.observeProfile().distinctUntilChanged()

    override fun observeDailyGoals(): Flow<DailyGoals?> =
        observeProfile().map { it?.dailyGoals }.distinctUntilChanged()

    override fun observeGoalsConfigured(): Flow<Boolean> =
        observeProfile().map { it?.goalsConfigured ?: false }.distinctUntilChanged()

    override suspend fun clearProfileCache() {
        localDataSource.clearProfile()
    }

    override fun observeUserSummary(): Flow<UserSummary?> =
        observeProfile().map { it?.toUserSummary() }.distinctUntilChanged()

    override suspend fun clearCache() {
        localDataSource.clearProfile()
    }

    override suspend fun refreshProfile(): Result<UserProfile> {
        val dtoResult = remoteDataSource.fetchCurrentUser()
        return dtoResult.fold(
            onSuccess = { dto ->
                val domainResult = UserDtoMapper.toDomain(dto)
                domainResult.onSuccess { profile ->
                    localDataSource.saveProfile(profile)
                }
                domainResult
            },
            onFailure = { error ->
                Result.failure(error)
            }
        )
    }

    override suspend fun updateGoals(
        dailyGoals: DailyGoals,
        bodyMetrics: BodyMetrics?
    ): Result<UserProfile> {
        val request = UpdateGoalsRequestDto(
            dailyGoals = UserDtoMapper.toDailyGoalsDto(dailyGoals),
            bodyMetrics = bodyMetrics?.let(UserDtoMapper::toBodyMetricsDto)
        )
        return remoteDataSource.updateGoals(request).fold(
            onSuccess = { dto ->
                val domainResult = UserDtoMapper.toDomain(dto)
                domainResult.onSuccess { profile ->
                    localDataSource.saveProfile(profile)
                }
                domainResult
            },
            onFailure = { error ->
                Result.failure(error)
            }
        )
    }
}
