package com.ofekpintok.bitecoach.feature.feed.data

import com.ofekpintok.bitecoach.core.common.AppException
import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.database.DailySummaryEntity
import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.core.sync.SyncScheduler
import com.ofekpintok.bitecoach.feature.feed.api.DailyThreadSummary
import com.ofekpintok.bitecoach.feature.feed.api.FeedCacheCleaner
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryEntry
import com.ofekpintok.bitecoach.feature.feed.api.MealHistoryReader
import com.ofekpintok.bitecoach.feature.feed.data.MealMapper.toCreateRequestDto
import com.ofekpintok.bitecoach.feature.feed.data.MealMapper.toDomain
import com.ofekpintok.bitecoach.feature.feed.data.MealMapper.toPatchRequestDto
import com.ofekpintok.bitecoach.feature.feed.domain.DailyLog
import com.ofekpintok.bitecoach.feature.feed.domain.HydrationRepository
import com.ofekpintok.bitecoach.feature.feed.domain.LocalDateUtils
import com.ofekpintok.bitecoach.feature.feed.domain.Meal
import com.ofekpintok.bitecoach.feature.feed.domain.MealChatInteraction
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.MealRepository
import com.ofekpintok.bitecoach.feature.feed.domain.MealSource
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import com.ofekpintok.bitecoach.feature.feed.domain.mergeOrStackItems
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

@OptIn(ExperimentalTime::class)
public class MealRepositoryImpl(
    private val localDataSource: MealLocalDataSource,
    private val remoteDataSource: MealRemoteDataSource,
    private val syncScheduler: SyncScheduler,
    private val timeZoneProvider: TimeZoneProvider,
    private val clockProvider: ClockProvider = ClockProvider { Clock.System.now().toEpochMilliseconds() }
) : MealRepository, MealHistoryReader, FeedCacheCleaner {

    private val mutexRegistryLock = Mutex()
    private val syncMutexByClientId = mutableMapOf<String, Mutex>()

    private suspend fun syncMutexFor(clientId: String): Mutex =
        mutexRegistryLock.withLock {
            syncMutexByClientId.getOrPut(clientId) { Mutex() }
        }

    override fun observeDailyLog(date: LocalDate): Flow<DailyLog> =
        combine(
            localDataSource.observeAllMeals(),
            localDataSource.observeWaterIntakeMl(date.toString())
        ) { allMeals, standaloneWaterMl ->
            val tz = timeZoneProvider.currentTimeZone()
            val dayMeals = allMeals
                .filter { meal ->
                    LocalDateUtils.epochMillisToLocalDate(meal.timestampEpochMillis, tz) == date
                }
                .sortedBy { it.timestampEpochMillis }
            val mealTotals = dayMeals.fold(MacroNutrients.ZERO) { acc, meal -> acc + meal.totals }
            val combinedTotals = mealTotals.copy(waterMl = mealTotals.waterMl + standaloneWaterMl)
            DailyLog(
                date = date,
                meals = dayMeals,
                totals = combinedTotals,
                waterIntakeMl = standaloneWaterMl
            )
        }

    override suspend fun refresh(date: LocalDate): Result<Unit> {
        val dateIso = date.toString()
        val revisionsBeforeFetch = localDataSource.getLocalRevisionsByClientId()
        val mealsResult = remoteDataSource.fetchMealsByDate(dateIso).map { dtos ->
            val remoteMeals = dtos.map { it.toDomain(syncStatus = SyncStatus.SYNCED) }
            localDataSource.mergeRemoteMeals(
                remoteMeals = remoteMeals,
                revisionsAtFetchStart = revisionsBeforeFetch
            )
        }
        remoteDataSource.fetchHydration(dateIso).onSuccess { hydrationDto ->
            localDataSource.mergeRemoteWaterIntakeMl(dateIso, hydrationDto.waterMl)
        }
        return mealsResult
    }

    override suspend fun saveOptimisticMeal(meal: Meal): Result<Meal> {
        val pendingMeal = meal.copy(syncStatus = SyncStatus.PENDING)
        localDataSource.upsertMeal(pendingMeal, localRevision = 1L)
        syncScheduler.enqueueMealSync(pendingMeal.clientId)

        val syncResult = syncPendingMeal(pendingMeal.clientId)
        val currentStored = localDataSource.getMealByClientId(pendingMeal.clientId) ?: pendingMeal
        return syncResult.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.success(currentStored) }
        )
    }

    override suspend fun getActiveMealForSlot(date: LocalDate, slot: MealSlot): Meal? {
        val allMeals = localDataSource.getAllMeals()
        val tz = timeZoneProvider.currentTimeZone()
        return allMeals
            .filter { meal ->
                val mealDate = LocalDateUtils.epochMillisToLocalDate(meal.timestampEpochMillis, tz)
                val mealHour = LocalDateUtils.epochMillisToLocalHour(meal.timestampEpochMillis, tz)
                val mealSlot = MealSlot.fromLocalTime(mealHour)
                mealDate == date && mealSlot == slot
            }
            .maxByOrNull { it.timestampEpochMillis }
    }

    override suspend fun appendMealItems(
        clientId: String,
        newItems: List<MealItem>,
        newTotals: MacroNutrients,
        interaction: MealChatInteraction,
        latestCoachTip: String
    ): Result<Meal> {
        val updatedMeal = localDataSource.updateLocalMealEdit(clientId) { existing ->
            val mergedItems = existing.items.mergeOrStackItems(newItems)
            val mergedTotals = existing.totals + newTotals
            val mergedInteractions = (existing.chatInteractions.ifEmpty {
                listOf(
                    MealChatInteraction(
                        id = "init_${existing.clientId}",
                        rawInput = existing.rawInput,
                        openingText = existing.openingText,
                        timestampEpochMillis = existing.timestampEpochMillis
                    )
                )
            } + interaction).distinctBy { it.id }
            val combinedRaw = mergedInteractions.joinToString("\n") { it.rawInput }
            val tip = if (latestCoachTip.isNotBlank()) latestCoachTip else existing.coachTip
            existing.copy(
                items = mergedItems,
                totals = mergedTotals,
                rawInput = combinedRaw,
                openingText = interaction.openingText.ifBlank { existing.openingText },
                coachTip = tip,
                chatInteractions = mergedInteractions,
                syncStatus = SyncStatus.PENDING
            )
        } ?: return Result.failure(AppException.ValidationException("Meal not found: $clientId"))

        syncScheduler.enqueueMealSync(clientId)

        val mealMutex = syncMutexFor(clientId)
        if (mealMutex.isLocked) {
            return Result.success(updatedMeal)
        }

        syncPendingMeal(clientId)
        val latest = localDataSource.getMealByClientId(clientId) ?: updatedMeal
        return Result.success(latest)
    }

    override suspend fun appendMealWater(
        clientId: String,
        deltaWaterMl: Int,
        interaction: MealChatInteraction
    ): Result<Meal> {
        val updatedMeal = localDataSource.updateLocalMealEdit(clientId) { existing ->
            val mergedTotals = existing.totals.copy(waterMl = existing.totals.waterMl + deltaWaterMl)
            val mergedInteractions = (existing.chatInteractions.ifEmpty {
                listOf(
                    MealChatInteraction(
                        id = "init_${existing.clientId}",
                        rawInput = existing.rawInput,
                        openingText = existing.openingText,
                        timestampEpochMillis = existing.timestampEpochMillis
                    )
                )
            } + interaction).distinctBy { it.id }
            val combinedRaw = mergedInteractions.joinToString("\n") { it.rawInput }

            val glasses = HydrationConstants.glassesConsumed(deltaWaterMl)
            val glassText = if (glasses % 1.0 == 0.0) "${glasses.toInt()}" else "$glasses"
            val glassSuffix = if (glasses == 1.0) "glass" else "glasses"
            val waterItem = MealItem(
                id = interaction.id,
                name = "Water",
                emoji = "💧",
                portionDescription = "$glassText $glassSuffix ($deltaWaterMl ml)",
                grams = deltaWaterMl,
                macros = MacroNutrients(
                    calories = 0,
                    proteinGrams = 0.0,
                    carbsGrams = 0.0,
                    fatGrams = 0.0,
                    waterMl = deltaWaterMl
                )
            )
            val updatedItems = existing.items.mergeOrStackItems(listOf(waterItem))

            existing.copy(
                items = updatedItems,
                totals = mergedTotals,
                rawInput = combinedRaw,
                openingText = interaction.openingText.ifBlank { existing.openingText },
                chatInteractions = mergedInteractions,
                syncStatus = SyncStatus.PENDING
            )
        } ?: return Result.failure(AppException.ValidationException("Meal not found: $clientId"))

        syncScheduler.enqueueMealSync(clientId)

        val mealMutex = syncMutexFor(clientId)
        if (mealMutex.isLocked) {
            return Result.success(updatedMeal)
        }

        syncPendingMeal(clientId)
        val latest = localDataSource.getMealByClientId(clientId) ?: updatedMeal
        return Result.success(latest)
    }

    override suspend fun updateMealPortions(
        clientId: String,
        updatedItems: List<MealItem>,
        updatedTotals: MacroNutrients
    ): Result<Meal> {
        val updatedMeal = localDataSource.updateLocalMealEdit(clientId) { existing ->
            existing.copy(
                items = updatedItems,
                totals = updatedTotals,
                source = MealSource.MANUAL_EDITED,
                syncStatus = SyncStatus.PENDING
            )
        } ?: return Result.failure(AppException.ValidationException("Meal not found: $clientId"))

        syncScheduler.enqueueMealSync(clientId)

        val mealMutex = syncMutexFor(clientId)
        if (updatedMeal.serverId == null || mealMutex.isLocked) {
            return Result.success(updatedMeal)
        }

        syncPendingMeal(clientId)
        val latest = localDataSource.getMealByClientId(clientId) ?: updatedMeal
        return Result.success(latest)
    }

    override suspend fun deleteMeal(clientId: String): Result<Unit> {
        val mealMutex = syncMutexFor(clientId)
        return mealMutex.withLock {
            val meal = localDataSource.getMealByClientId(clientId)
            localDataSource.deleteMeal(clientId)
            val serverId = meal?.serverId
            if (serverId != null) {
                remoteDataSource.deleteMeal(serverId)
            }
            Result.success(Unit)
        }
    }

    override suspend fun updateMealNote(clientId: String, note: String?): Result<Meal> {
        val normalizedNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val updatedMeal = localDataSource.updateLocalMealEdit(clientId) { existing ->
            val updatedSource = if (existing.source == MealSource.AI) {
                MealSource.MANUAL_EDITED
            } else {
                existing.source
            }
            existing.copy(
                note = normalizedNote,
                source = updatedSource,
                syncStatus = SyncStatus.PENDING
            )
        } ?: return Result.failure(AppException.ValidationException("Meal not found: $clientId"))

        syncScheduler.enqueueMealSync(clientId)

        val mealMutex = syncMutexFor(clientId)
        if (updatedMeal.serverId == null || mealMutex.isLocked) {
            return Result.success(updatedMeal)
        }

        syncPendingMeal(clientId)
        val latest = localDataSource.getMealByClientId(clientId) ?: updatedMeal
        return Result.success(latest)
    }

    override suspend fun syncPendingMeal(clientId: String): Result<Meal> {
        val mealMutex = syncMutexFor(clientId)
        return mealMutex.withLock {
            var attempts = 0
            while (attempts < MAX_FOLLOW_UP_SYNC_ATTEMPTS) {
                attempts++
                val (existing, snapshotRevision) = localDataSource.getMealSnapshotByClientId(clientId)
                    ?: return@withLock Result.failure(AppException.ValidationException("Meal not found: $clientId"))

                if (existing.syncStatus == SyncStatus.SYNCED) {
                    return@withLock Result.success(existing)
                }

                val serverId = existing.serverId
                val remoteResult = if (serverId == null) {
                    remoteDataSource.createMeal(existing.toCreateRequestDto())
                } else {
                    val patchResult = remoteDataSource.patchMeal(serverId, existing.toPatchRequestDto())
                    if (patchResult.isFailure && (patchResult.exceptionOrNull() as? AppException.NetworkException)?.httpCode == 404) {
                        remoteDataSource.createMeal(existing.toCreateRequestDto())
                    } else {
                        patchResult
                    }
                }

                val foldResult = remoteResult.fold(
                    onSuccess = { dto ->
                        val outcome = localDataSource.applySyncSuccess(
                            clientId = clientId,
                            syncedRevision = snapshotRevision,
                            remoteMeal = dto.toDomain()
                        ) ?: return@withLock Result.failure(
                            AppException.ValidationException("Meal not found after sync: $clientId")
                        )
                        outcome
                    },
                    onFailure = { error ->
                        localDataSource.applySyncFailure(clientId)
                        return@withLock Result.failure(error)
                    }
                )

                if (!foldResult.needsFollowUpPatch) {
                    return@withLock Result.success(foldResult.meal)
                }
            }
            val latest = localDataSource.getMealByClientId(clientId)
                ?: return@withLock Result.failure(AppException.ValidationException("Meal not found: $clientId"))
            Result.success(latest)
        }
    }

    override suspend fun getMealByClientId(clientId: String): Meal? =
        localDataSource.getMealByClientId(clientId)

    override suspend fun clearLocalMeals() {
        localDataSource.clearAll()
        localDataSource.clearWaterIntake()
    }

    override suspend fun clearFeedCache() {
        clearLocalMeals()
    }

    override fun observeMeals(
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<MealHistoryEntry>> =
        localDataSource.observeAllMeals().map { allMeals ->
            val tz = timeZoneProvider.currentTimeZone()
            allMeals.mapNotNull { meal ->
                val localDate = LocalDateUtils.epochMillisToLocalDate(meal.timestampEpochMillis, tz)
                if (localDate in startDate..endDate) {
                    val localTime = LocalDateUtils.epochMillisToLocalTime(meal.timestampEpochMillis, tz)
                    MealHistoryEntry(
                        clientId = meal.clientId,
                        timestampEpochMillis = meal.timestampEpochMillis,
                        date = localDate,
                        localTime = localTime,
                        rawInput = meal.rawInput,
                        totals = meal.totals
                    )
                } else {
                    null
                }
            }
        }

    override fun observeDailyWaterIntakeMl(date: LocalDate): Flow<Int> =
        observeDailyLog(date).map { it.totals.waterMl }

    override fun observeDailyWater(startDate: LocalDate, endDate: LocalDate): Flow<Map<LocalDate, Int>> =
        localDataSource.observeWaterIntakeMap().map { map ->
            val result = mutableMapOf<LocalDate, Int>()
            map.forEach { (dateIso, amount) ->
                val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull()
                if (parsed != null && parsed in startDate..endDate) {
                    result[parsed] = amount
                }
            }
            result
        }

    override fun observeDailySummaries(): Flow<List<DailyThreadSummary>> =
        combine(
            localDataSource.observeDailySummaries(),
            localDataSource.observeAllMeals()
        ) { cachedSummaries, allMeals ->
            val tz = timeZoneProvider.currentTimeZone()
            val byDate = linkedMapOf<LocalDate, DailyThreadSummary>()

            cachedSummaries.forEach { entity ->
                val parsedDate = runCatching { LocalDate.parse(entity.dateIso) }.getOrNull()
                    ?: return@forEach
                if (entity.mealCount > 0) {
                    byDate[parsedDate] = DailyThreadSummary(
                        date = parsedDate,
                        mealCount = entity.mealCount,
                        totalCalories = entity.totalCalories,
                        lastMealPreview = entity.lastMealPreview
                    )
                }
            }

            allMeals
                .groupBy { LocalDateUtils.epochMillisToLocalDate(it.timestampEpochMillis, tz) }
                .forEach { (date, mealsForDate) ->
                    val sorted = mealsForDate.sortedBy { it.timestampEpochMillis }
                    val localSummary = DailyThreadSummary(
                        date = date,
                        mealCount = sorted.size,
                        totalCalories = sorted.sumOf { it.totals.calories },
                        lastMealPreview = sorted.lastOrNull()?.rawInput
                    )
                    val existingCached = byDate[date]
                    if (existingCached == null || localSummary.mealCount >= existingCached.mealCount) {
                        byDate[date] = localSummary
                    }
                }

            byDate.values.sortedByDescending { it.date }
        }

    override suspend fun refreshHistory(days: Int): Result<Unit> {
        val tz = timeZoneProvider.currentTimeZone()
        val toDate = LocalDateUtils.epochMillisToLocalDate(
            epochMillis = clockProvider.nowEpochMillis(),
            timeZone = tz
        )
        val windowDays = days.coerceAtLeast(1)
        val fromDate = toDate.minus(windowDays - 1, DateTimeUnit.DAY)
        val fromDateIso = fromDate.toString()
        val toDateIso = toDate.toString()

        return remoteDataSource.fetchDailySummaries(
            fromDateIso = fromDateIso,
            toDateIso = toDateIso,
            timeZoneId = tz.id
        ).map { dtos ->
            val entities = dtos.mapNotNull { dto ->
                val parsedDate = runCatching { LocalDate.parse(dto.date.trim()) }.getOrNull()
                    ?: return@mapNotNull null
                if (dto.mealCount <= 0) return@mapNotNull null
                DailySummaryEntity(
                    dateIso = parsedDate.toString(),
                    mealCount = dto.mealCount,
                    totalCalories = dto.totalCalories.coerceAtLeast(0),
                    lastMealPreview = dto.lastMealPreview?.trim()?.takeIf { it.isNotEmpty() }
                )
            }
            localDataSource.replaceDailySummariesInRange(
                fromDateIso = fromDateIso,
                toDateIso = toDateIso,
                summaries = entities
            )
        }
    }

    private companion object {
        const val MAX_FOLLOW_UP_SYNC_ATTEMPTS = 3
    }
}

public class HydrationRepositoryImpl(
    private val localDataSource: MealLocalDataSource,
    private val remoteDataSource: MealRemoteDataSource,
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider
) : HydrationRepository {

    override fun observeWaterIntakeMl(date: LocalDate): Flow<Int> =
        localDataSource.observeWaterIntakeMl(date.toString())

    override suspend fun addGlass(date: LocalDate?): Result<Int> {
        val targetDate = date ?: LocalDateUtils.epochMillisToLocalDate(
            epochMillis = clockProvider.nowEpochMillis(),
            timeZone = timeZoneProvider.currentTimeZone()
        )
        val dateIso = targetDate.toString()
        localDataSource.addWaterIntakeMl(
            dateIso = dateIso,
            deltaMl = HydrationConstants.WATER_GLASS_ML
        )
        val remoteResult = remoteDataSource.addHydration(
            AddHydrationRequestDto(
                date = dateIso,
                deltaMl = HydrationConstants.WATER_GLASS_ML
            )
        )
        return remoteResult.fold(
            onSuccess = { dto ->
                val resolvedMl = localDataSource.mergeRemoteWaterIntakeMl(dateIso, dto.waterMl)
                Result.success(resolvedMl)
            },
            onFailure = {
                Result.success(localDataSource.getWaterIntakeMl(dateIso))
            }
        )
    }

    override suspend fun clearLocalHydration() {
        localDataSource.clearWaterIntake()
    }
}

