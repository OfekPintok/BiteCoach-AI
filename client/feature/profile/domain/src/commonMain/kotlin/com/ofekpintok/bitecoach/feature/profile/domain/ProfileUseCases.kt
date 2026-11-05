package com.ofekpintok.bitecoach.feature.profile.domain

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.feature.profile.api.DailyGoalsProvider
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import com.ofekpintok.bitecoach.feature.profile.api.UserSummaryProvider
import kotlinx.coroutines.flow.Flow

public class ObserveProfileUseCase(
    private val repository: ProfileRepository
) {
    public operator fun invoke(): Flow<UserProfile?> = repository.observeProfile()
}

public class ObserveDailyGoalsUseCase(
    private val dailyGoalsProvider: DailyGoalsProvider
) {
    public operator fun invoke(): Flow<DailyGoals?> = dailyGoalsProvider.observeDailyGoals()
}

public class ObserveUserSummaryUseCase(
    private val userSummaryProvider: UserSummaryProvider
) {
    public operator fun invoke(): Flow<UserSummary?> = userSummaryProvider.observeUserSummary()
}

public class RefreshProfileUseCase(
    private val repository: ProfileRepository
) {
    public suspend operator fun invoke(): Result<UserProfile> = repository.refreshProfile()
}

public class SaveProfileGoalsUseCase(
    private val repository: ProfileRepository
) {
    public suspend operator fun invoke(
        dailyGoals: DailyGoals,
        bodyMetrics: BodyMetrics?
    ): Result<UserProfile> {
        if (dailyGoals.calories <= 0 ||
            dailyGoals.proteinGrams <= 0.0 ||
            dailyGoals.carbsGrams <= 0.0 ||
            dailyGoals.fatGrams <= 0.0 ||
            dailyGoals.waterMl <= 0
        ) {
            return Result.failure(AppException.ValidationException("All DailyGoals values must be > 0"))
        }
        return repository.updateGoals(dailyGoals = dailyGoals, bodyMetrics = bodyMetrics)
    }
}
