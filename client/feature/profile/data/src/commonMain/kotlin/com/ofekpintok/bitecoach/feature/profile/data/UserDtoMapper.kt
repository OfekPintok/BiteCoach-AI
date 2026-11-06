package com.ofekpintok.bitecoach.feature.profile.data

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.feature.profile.domain.ActivityLevel
import com.ofekpintok.bitecoach.feature.profile.domain.BiologicalSex
import com.ofekpintok.bitecoach.feature.profile.domain.BodyMetrics
import com.ofekpintok.bitecoach.feature.profile.domain.TargetObjective
import com.ofekpintok.bitecoach.feature.profile.domain.UserProfile

internal object UserDtoMapper {
    fun toDomain(dto: UserDto): Result<UserProfile> {
        val goalsDto = dto.dailyGoals
            ?: return Result.failure(AppException.ValidationException("Missing mandatory dailyGoals"))

        val calories = goalsDto.calories
            ?.takeIf { it > 0 }
            ?: return Result.failure(AppException.ValidationException("DailyGoals.calories must be > 0"))
        val proteinGrams = goalsDto.proteinGrams
            ?.takeIf { it > 0.0 }
            ?: return Result.failure(AppException.ValidationException("DailyGoals.proteinGrams must be > 0"))
        val carbsGrams = goalsDto.carbsGrams
            ?.takeIf { it > 0.0 }
            ?: return Result.failure(AppException.ValidationException("DailyGoals.carbsGrams must be > 0"))
        val fatGrams = goalsDto.fatGrams
            ?.takeIf { it > 0.0 }
            ?: return Result.failure(AppException.ValidationException("DailyGoals.fatGrams must be > 0"))
        val waterMl = goalsDto.waterMl
            ?.takeIf { it > 0 }
            ?: return Result.failure(AppException.ValidationException("DailyGoals.waterMl must be > 0"))

        val bodyMetrics = dto.bodyMetrics?.let { metricsDto ->
            if (metricsDto.ageYears <= 0 || metricsDto.heightCm <= 0 || metricsDto.weightKg <= 0.0) {
                return Result.failure(AppException.ValidationException("BodyMetrics values must be > 0"))
            }
            val sex = runCatching { BiologicalSex.valueOf(metricsDto.sex.uppercase()) }
                .getOrElse { return Result.failure(AppException.ValidationException("Invalid sex: ${metricsDto.sex}")) }
            val activity = runCatching { ActivityLevel.valueOf(metricsDto.activityLevel.uppercase()) }
                .getOrElse { return Result.failure(AppException.ValidationException("Invalid activityLevel: ${metricsDto.activityLevel}")) }
            val objective = runCatching { TargetObjective.valueOf(metricsDto.objective.uppercase()) }
                .getOrElse { return Result.failure(AppException.ValidationException("Invalid objective: ${metricsDto.objective}")) }

            BodyMetrics(
                sex = sex,
                ageYears = metricsDto.ageYears,
                heightCm = metricsDto.heightCm,
                weightKg = metricsDto.weightKg,
                activityLevel = activity,
                objective = objective
            )
        }

        return Result.success(
            UserProfile(
                id = dto.id,
                name = dto.name,
                email = dto.email,
                dailyGoals = DailyGoals(
                    calories = calories,
                    proteinGrams = proteinGrams,
                    carbsGrams = carbsGrams,
                    fatGrams = fatGrams,
                    waterMl = waterMl
                ),
                bodyMetrics = bodyMetrics,
                goalsConfigured = dto.goalsConfigured
            )
        )
    }

    fun toDto(domain: UserProfile): UserDto = UserDto(
        id = domain.id,
        name = domain.name,
        email = domain.email,
        dailyGoals = toDailyGoalsDto(domain.dailyGoals),
        bodyMetrics = domain.bodyMetrics?.let(::toBodyMetricsDto),
        goalsConfigured = domain.goalsConfigured
    )

    fun toDailyGoalsDto(goals: DailyGoals): DailyGoalsDto = DailyGoalsDto(
        calories = goals.calories,
        proteinGrams = goals.proteinGrams,
        carbsGrams = goals.carbsGrams,
        fatGrams = goals.fatGrams,
        waterMl = goals.waterMl
    )

    fun toBodyMetricsDto(metrics: BodyMetrics): BodyMetricsDto = BodyMetricsDto(
        sex = metrics.sex.name,
        ageYears = metrics.ageYears,
        heightCm = metrics.heightCm,
        weightKg = metrics.weightKg,
        activityLevel = metrics.activityLevel.name,
        objective = metrics.objective.name
    )
}
