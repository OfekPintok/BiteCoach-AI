package com.ofekpintok.bitecoach.feature.feed.data

import com.ofekpintok.bitecoach.core.database.DailySummaryEntity
import com.ofekpintok.bitecoach.core.database.MealDao
import com.ofekpintok.bitecoach.feature.feed.data.MealMapper.toDomain
import com.ofekpintok.bitecoach.feature.feed.data.MealMapper.toEntity
import com.ofekpintok.bitecoach.feature.feed.domain.Meal
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

public data class SyncApplyOutcome(
    val meal: Meal,
    val needsFollowUpPatch: Boolean
)

public class MealLocalDataSource(
    private val mealDao: MealDao
) {
    public fun observeAllMeals(): Flow<List<Meal>> =
        mealDao.observeAllMeals().map { list ->
            list.map { it.toDomain() }
        }

    public suspend fun getAllMeals(): List<Meal> =
        mealDao.getAllMeals().map { it.toDomain() }

    public suspend fun getMealByClientId(clientId: String): Meal? =
        mealDao.getMealByClientId(clientId)?.toDomain()

    public suspend fun getMealSnapshotByClientId(clientId: String): Pair<Meal, Long>? =
        mealDao.getMealByClientId(clientId)?.let { entity ->
            entity.toDomain() to entity.localRevision
        }

    public suspend fun upsertMeal(meal: Meal, localRevision: Long = 1L) {
        mealDao.upsertMeal(meal.toEntity(localRevision = localRevision))
    }

    public suspend fun deleteMeal(clientId: String) {
        mealDao.deleteMeal(clientId)
    }

    public suspend fun updateLocalMealEdit(
        clientId: String,
        transform: (Meal) -> Meal
    ): Meal? = mealDao.updateMeal(clientId) { currentEntity ->
        val currentDomain = currentEntity.toDomain()
        val updatedDomain = transform(currentDomain).copy(syncStatus = SyncStatus.PENDING)
        updatedDomain.toEntity(localRevision = currentEntity.localRevision + 1L)
    }?.toDomain()

    public suspend fun applySyncSuccess(
        clientId: String,
        syncedRevision: Long,
        remoteMeal: Meal
    ): SyncApplyOutcome? {
        var followUpNeeded = false
        val updatedEntity = mealDao.updateMeal(clientId) { currentEntity ->
            if (currentEntity.localRevision > syncedRevision) {
                followUpNeeded = true
                currentEntity.copy(
                    serverId = remoteMeal.serverId ?: currentEntity.serverId,
                    syncStatus = SyncStatus.PENDING.name
                )
            } else {
                followUpNeeded = false
                remoteMeal.copy(syncStatus = SyncStatus.SYNCED).toEntity(
                    localRevision = currentEntity.localRevision
                )
            }
        } ?: return null
        return SyncApplyOutcome(
            meal = updatedEntity.toDomain(),
            needsFollowUpPatch = followUpNeeded
        )
    }

    public suspend fun applySyncFailure(clientId: String): Meal? =
        mealDao.updateMeal(clientId) { currentEntity ->
            currentEntity.copy(syncStatus = SyncStatus.FAILED.name)
        }?.toDomain()

    public suspend fun getLocalRevisionsByClientId(): Map<String, Long> =
        mealDao.getAllMeals().associate { it.clientId to it.localRevision }

    public suspend fun mergeRemoteMeals(
        remoteMeals: List<Meal>,
        revisionsAtFetchStart: Map<String, Long> = emptyMap()
    ) {
        if (remoteMeals.isEmpty()) return
        mealDao.mergeRemoteMeals(
            remoteMeals = remoteMeals.map { it.copy(syncStatus = SyncStatus.SYNCED).toEntity() },
            maxRevisionByClientId = revisionsAtFetchStart
        )
    }

    public suspend fun clearAll() {
        mealDao.clearAll()
    }

    public fun observeWaterIntakeMl(dateIso: String): Flow<Int> =
        mealDao.observeWaterIntakeMap().map { map -> map[dateIso] ?: 0 }

    public fun observeWaterIntakeMap(): Flow<Map<String, Int>> =
        mealDao.observeWaterIntakeMap()

    public suspend fun getWaterIntakeMl(dateIso: String): Int =
        mealDao.getWaterIntakeMl(dateIso)

    public suspend fun setWaterIntakeMl(dateIso: String, waterMl: Int) {
        mealDao.setWaterIntakeMl(dateIso, waterMl)
    }

    public suspend fun addWaterIntakeMl(dateIso: String, deltaMl: Int): Int =
        mealDao.addWaterIntakeMl(dateIso, deltaMl)

    public suspend fun mergeRemoteWaterIntakeMl(dateIso: String, remoteWaterMl: Int): Int =
        mealDao.mergeRemoteWaterIntakeMl(dateIso, remoteWaterMl)

    public suspend fun clearWaterIntake() {
        mealDao.clearWaterIntake()
    }

    public fun observeDailySummaries(): Flow<List<DailySummaryEntity>> =
        mealDao.observeDailySummaries()

    public suspend fun replaceDailySummariesInRange(
        fromDateIso: String,
        toDateIso: String,
        summaries: List<DailySummaryEntity>
    ) {
        mealDao.replaceDailySummariesInRange(
            fromDateIso = fromDateIso,
            toDateIso = toDateIso,
            summaries = summaries
        )
    }
}
