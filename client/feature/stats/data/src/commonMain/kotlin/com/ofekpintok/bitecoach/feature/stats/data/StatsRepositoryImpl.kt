package com.ofekpintok.bitecoach.feature.stats.data

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryReader
import com.ofekpintok.bitecoach.feature.stats.api.StatsCacheCleaner
import com.ofekpintok.bitecoach.feature.stats.domain.Badge
import com.ofekpintok.bitecoach.feature.stats.domain.DailyMetricRecord
import com.ofekpintok.bitecoach.feature.stats.domain.DayActivity
import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsPoint
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRepository
import com.ofekpintok.bitecoach.feature.stats.domain.StatsTrends
import com.ofekpintok.bitecoach.feature.stats.domain.StreakRules
import com.ofekpintok.bitecoach.feature.stats.domain.StreakSummary
import com.ofekpintok.bitecoach.feature.stats.domain.StreakTier
import com.ofekpintok.bitecoach.feature.stats.domain.StreaksInfo
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

public class StatsRepositoryImpl internal constructor(
    private val remoteDataSource: StatsRemoteDataSource,
    private val localDataSource: StatsLocalDataSource,
    private val mealHistoryReader: MealHistoryReader? = null,
    private val timeZoneProvider: TimeZoneProvider = TimeZoneProvider { kotlinx.datetime.TimeZone.currentSystemDefault() },
    private val clockProvider: ClockProvider = ClockProvider { kotlin.time.Clock.System.now().toEpochMilliseconds() },
) : StatsRepository, StatsCacheCleaner {

    public constructor(
        httpClient: HttpClient,
        preferencesStore: PreferencesStore,
        timeZoneProvider: TimeZoneProvider = TimeZoneProvider { kotlinx.datetime.TimeZone.currentSystemDefault() },
        mealHistoryReader: MealHistoryReader? = null,
        clockProvider: ClockProvider = ClockProvider { kotlin.time.Clock.System.now().toEpochMilliseconds() },
    ) : this(
        remoteDataSource = StatsRemoteDataSource(httpClient, timeZoneProvider),
        localDataSource = StatsLocalDataSource(preferencesStore),
        mealHistoryReader = mealHistoryReader,
        timeZoneProvider = timeZoneProvider,
        clockProvider = clockProvider,
    )

    override fun observeTrends(range: StatsRange): Flow<StatsTrends?> {
        val key = range.toParam()
        if (mealHistoryReader == null) {
            return localDataSource.observeStats(key).map { it?.toDomain(range) }
        }

        val daysCount = when (range) {
            StatsRange.SEVEN_DAYS -> 7
            StatsRange.THIRTY_DAYS -> 30
        }

        val tzInitial = timeZoneProvider.currentTimeZone()
        val nowInitial = clockProvider.nowEpochMillis()
        val todayInitial = Instant.fromEpochMilliseconds(nowInitial).toLocalDateTime(tzInitial).date
        val wideStart = todayInitial.minus(daysCount + 5, DateTimeUnit.DAY)
        val wideEnd = todayInitial.plus(1, DateTimeUnit.DAY)

        val mealsFlow = mealHistoryReader.observeMeals(wideStart, wideEnd)
        val waterFlow = mealHistoryReader.observeDailyWater(wideStart, wideEnd)
        val cacheFlow = localDataSource.observeStats(key)

        return combine(cacheFlow, mealsFlow, waterFlow) { dto, localMeals, localWater ->
            if (dto == null && localMeals.isEmpty() && localWater.isEmpty()) {
                return@combine null
            }

            val currentTz = timeZoneProvider.currentTimeZone()
            val currentNow = clockProvider.nowEpochMillis()
            val today = Instant.fromEpochMilliseconds(currentNow).toLocalDateTime(currentTz).date

            val localMealsByDate = localMeals.groupBy { it.date }
            val remoteSeriesByDate = dto?.series?.associateBy { it.date }.orEmpty()

            val calGoal = dto?.goals?.calories?.takeIf { it > 0.0 } ?: 2000.0
            val proGoal = dto?.goals?.protein?.takeIf { it > 0.0 } ?: 140.0
            val carbGoal = dto?.goals?.carbs?.takeIf { it > 0.0 } ?: 220.0
            val fatGoal = dto?.goals?.fat?.takeIf { it > 0.0 } ?: 65.0
            val waterGoal = dto?.goals?.waterMl?.takeIf { it > 0.0 } ?: 2500.0

            val goalsMap = mapOf(
                StatsMetric.CALORIES to calGoal,
                StatsMetric.PROTEIN to proGoal,
                StatsMetric.CARBS to carbGoal,
                StatsMetric.FAT to fatGoal,
                StatsMetric.WATER to waterGoal,
            )

            val caloriesPoints = mutableListOf<StatsPoint>()
            val proteinPoints = mutableListOf<StatsPoint>()
            val carbsPoints = mutableListOf<StatsPoint>()
            val fatPoints = mutableListOf<StatsPoint>()
            val waterPoints = mutableListOf<StatsPoint>()

            val dailyMetricRecords = mutableListOf<DailyMetricRecord>()

            for (offset in (daysCount - 1) downTo 0) {
                val d = today.minus(offset, DateTimeUnit.DAY)
                val dateIso = d.toString()

                val mealsForDate = localMealsByDate[d].orEmpty()
                val standaloneWater = (localWater[d] ?: 0).toDouble()
                val hasLocalMeals = mealsForDate.isNotEmpty()
                val hasLocalWater = standaloneWater > 0.0

                val remotePoint = remoteSeriesByDate[dateIso]

                val finalCal: Double
                val finalPro: Double
                val finalCarb: Double
                val finalFat: Double
                val finalWater: Double
                val hasEntry: Boolean

                if (hasLocalMeals || hasLocalWater) {
                    finalCal = mealsForDate.sumOf { it.totals.calories }.toDouble()
                    finalPro = mealsForDate.sumOf { it.totals.proteinGrams }
                    finalCarb = mealsForDate.sumOf { it.totals.carbsGrams }
                    finalFat = mealsForDate.sumOf { it.totals.fatGrams }
                    finalWater = mealsForDate.sumOf { it.totals.waterMl }.toDouble() + standaloneWater
                    hasEntry = true
                } else if (remotePoint != null) {
                    finalCal = remotePoint.calories
                    finalPro = remotePoint.protein
                    finalCarb = remotePoint.carbs
                    finalFat = remotePoint.fat
                    finalWater = remotePoint.waterMl
                    hasEntry = finalCal > 0.0 || finalWater > 0.0
                } else {
                    finalCal = 0.0
                    finalPro = 0.0
                    finalCarb = 0.0
                    finalFat = 0.0
                    finalWater = 0.0
                    hasEntry = false
                }

                caloriesPoints.add(StatsPoint(dateIso, finalCal))
                proteinPoints.add(StatsPoint(dateIso, finalPro))
                carbsPoints.add(StatsPoint(dateIso, finalCarb))
                fatPoints.add(StatsPoint(dateIso, finalFat))
                waterPoints.add(StatsPoint(dateIso, finalWater))

                dailyMetricRecords.add(
                    DailyMetricRecord(
                        dateIso = dateIso,
                        calories = finalCal,
                        waterMl = finalWater,
                        hasEntry = hasEntry,
                    )
                )
            }

            val calculatedStreaks = StreakRules.calculateStreaks(
                history = dailyMetricRecords,
                calGoal = calGoal,
                waterGoal = waterGoal,
                todayDate = today,
            )

            val streaks = if (dto?.streaks != null) {
                val remoteBronze = dto.streaks.bronze
                val remoteSilver = dto.streaks.silver
                val remoteGold = dto.streaks.gold

                val todayCompletedBronze = calculatedStreaks.bronze.isTodayCompleted
                val todayCompletedSilver = calculatedStreaks.silver.isTodayCompleted
                val todayCompletedGold = calculatedStreaks.gold.isTodayCompleted

                StreaksInfo(
                    bronze = StreakSummary(
                        currentStreakDays = if (todayCompletedBronze && !remoteBronze.isTodayCompleted) {
                            remoteBronze.currentStreakDays + 1
                        } else {
                            maxOf(calculatedStreaks.bronze.currentStreakDays, remoteBronze.currentStreakDays)
                        },
                        bestStreakDays = maxOf(calculatedStreaks.bronze.bestStreakDays, remoteBronze.bestStreakDays),
                        isTodayCompleted = todayCompletedBronze,
                    ),
                    silver = StreakSummary(
                        currentStreakDays = if (todayCompletedSilver && !remoteSilver.isTodayCompleted) {
                            remoteSilver.currentStreakDays + 1
                        } else {
                            maxOf(calculatedStreaks.silver.currentStreakDays, remoteSilver.currentStreakDays)
                        },
                        bestStreakDays = maxOf(calculatedStreaks.silver.bestStreakDays, remoteSilver.bestStreakDays),
                        isTodayCompleted = todayCompletedSilver,
                    ),
                    gold = StreakSummary(
                        currentStreakDays = if (todayCompletedGold && !remoteGold.isTodayCompleted) {
                            remoteGold.currentStreakDays + 1
                        } else {
                            maxOf(calculatedStreaks.gold.currentStreakDays, remoteGold.currentStreakDays)
                        },
                        bestStreakDays = maxOf(calculatedStreaks.gold.bestStreakDays, remoteGold.bestStreakDays),
                        isTodayCompleted = todayCompletedGold,
                    ),
                )
            } else {
                calculatedStreaks
            }

            val activityStrip = StreakRules.buildActivityStrip(
                history = dailyMetricRecords,
                calGoal = calGoal,
                waterGoal = waterGoal,
                todayDate = today,
            )

            val badges = dto?.badges.orEmpty().map { b ->
                Badge(
                    id = b.id,
                    tier = runCatching { StreakTier.valueOf(b.tier.uppercase()) }.getOrDefault(StreakTier.BRONZE),
                    title = b.title,
                    description = b.description,
                    isUnlocked = b.unlocked,
                    currentProgress = b.currentProgress,
                    target = b.target,
                )
            }

            StatsTrends(
                range = range,
                metricPoints = mapOf(
                    StatsMetric.CALORIES to caloriesPoints,
                    StatsMetric.PROTEIN to proteinPoints,
                    StatsMetric.CARBS to carbsPoints,
                    StatsMetric.FAT to fatPoints,
                    StatsMetric.WATER to waterPoints,
                ),
                goals = goalsMap,
                streaks = streaks,
                activityStrip = activityStrip,
                badges = badges,
            )
        }
    }

    override suspend fun refresh(range: StatsRange): Result<Unit> {
        val key = range.toParam()
        return remoteDataSource.fetchStats(key).mapCatching { dto ->
            localDataSource.saveStats(key, dto)
        }
    }

    override suspend fun clearStatsCache() {
        localDataSource.clearStatsCache()
    }

    internal companion object {
        fun StatsRange.toParam(): String = when (this) {
            StatsRange.SEVEN_DAYS -> "7D"
            StatsRange.THIRTY_DAYS -> "30D"
        }
    }
}
