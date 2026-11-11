package com.ofekpintok.bitecoach.core.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

public interface MealDao {
    public fun observeAllMeals(): Flow<List<MealEntity>>
    public suspend fun getAllMeals(): List<MealEntity>
    public suspend fun getMealByClientId(clientId: String): MealEntity?
    public suspend fun upsertMeal(meal: MealEntity)
    public suspend fun updateMeal(clientId: String, transform: (MealEntity) -> MealEntity): MealEntity?
    public suspend fun mergeRemoteMeals(
        remoteMeals: List<MealEntity>,
        maxRevisionByClientId: Map<String, Long> = emptyMap()
    )
    public suspend fun upsertAll(meals: List<MealEntity>)
    public suspend fun deleteMeal(clientId: String)
    public suspend fun clearAll()

    public fun observeWaterIntakeMap(): Flow<Map<String, Int>>
    public suspend fun getWaterIntakeMl(dateIso: String): Int
    public suspend fun setWaterIntakeMl(dateIso: String, waterMl: Int)
    public suspend fun addWaterIntakeMl(dateIso: String, deltaMl: Int): Int
    public suspend fun mergeRemoteWaterIntakeMl(dateIso: String, remoteWaterMl: Int): Int
    public suspend fun clearWaterIntake()

    public fun observeDailySummaries(): Flow<List<DailySummaryEntity>> =
        kotlinx.coroutines.flow.flowOf(emptyList())
    public suspend fun getDailySummaries(): List<DailySummaryEntity> = emptyList()
    public suspend fun replaceDailySummariesInRange(
        fromDateIso: String,
        toDateIso: String,
        summaries: List<DailySummaryEntity>
    ) {}
    public suspend fun clearDailySummaries() {}
}

public class InMemoryMealDao(
    initialMeals: List<MealEntity> = emptyList()
) : MealDao {
    private val mutex = Mutex()
    private val state = MutableStateFlow(initialMeals.associateBy { it.clientId })
    private val hydrationState = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val summariesState = MutableStateFlow<Map<String, DailySummaryEntity>>(emptyMap())

    override fun observeAllMeals(): Flow<List<MealEntity>> =
        state.map { map -> map.values.sortedBy { it.timestampEpochMillis } }

    override suspend fun getAllMeals(): List<MealEntity> =
        state.value.values.sortedBy { it.timestampEpochMillis }

    override suspend fun getMealByClientId(clientId: String): MealEntity? =
        state.value[clientId]

    override suspend fun upsertMeal(meal: MealEntity) {
        mutex.withLock {
            state.update { it + (meal.clientId to meal) }
        }
    }

    override suspend fun updateMeal(clientId: String, transform: (MealEntity) -> MealEntity): MealEntity? =
        mutex.withLock {
            val existing = state.value[clientId] ?: return@withLock null
            val updated = transform(existing)
            state.update { it + (clientId to updated) }
            updated
        }

    override suspend fun mergeRemoteMeals(
        remoteMeals: List<MealEntity>,
        maxRevisionByClientId: Map<String, Long>
    ) {
        if (remoteMeals.isEmpty()) return
        mutex.withLock {
            state.update { current ->
                val updated = current.toMutableMap()
                remoteMeals.forEach { remote ->
                    val local = updated[remote.clientId]
                    val maxAllowedRev = maxRevisionByClientId[remote.clientId]
                    val isNotStale = local == null ||
                        (maxRevisionByClientId.isEmpty() || (maxAllowedRev != null && local.localRevision <= maxAllowedRev))
                    if (local == null || (local.syncStatus == "SYNCED" && isNotStale)) {
                        val nextRevision = local?.localRevision ?: remote.localRevision
                        updated[remote.clientId] = remote.copy(localRevision = nextRevision)
                    }
                }
                updated
            }
        }
    }

    override suspend fun upsertAll(meals: List<MealEntity>) {
        if (meals.isEmpty()) return
        mutex.withLock {
            state.update { current ->
                val updated = current.toMutableMap()
                meals.forEach { updated[it.clientId] = it }
                updated
            }
        }
    }

    override suspend fun deleteMeal(clientId: String) {
        mutex.withLock {
            state.update { it - clientId }
        }
    }

    override suspend fun clearAll() {
        mutex.withLock {
            state.value = emptyMap()
            summariesState.value = emptyMap()
        }
    }

    override fun observeWaterIntakeMap(): Flow<Map<String, Int>> = hydrationState

    override suspend fun getWaterIntakeMl(dateIso: String): Int =
        hydrationState.value[dateIso] ?: 0

    override suspend fun setWaterIntakeMl(dateIso: String, waterMl: Int) {
        mutex.withLock {
            hydrationState.update { it + (dateIso to waterMl.coerceAtLeast(0)) }
        }
    }

    override suspend fun addWaterIntakeMl(dateIso: String, deltaMl: Int): Int =
        mutex.withLock {
            val updated = ((hydrationState.value[dateIso] ?: 0) + deltaMl).coerceAtLeast(0)
            hydrationState.update { it + (dateIso to updated) }
            updated
        }

    override suspend fun mergeRemoteWaterIntakeMl(dateIso: String, remoteWaterMl: Int): Int =
        mutex.withLock {
            val resolved = maxOf(hydrationState.value[dateIso] ?: 0, remoteWaterMl.coerceAtLeast(0))
            hydrationState.update { it + (dateIso to resolved) }
            resolved
        }

    override suspend fun clearWaterIntake() {
        mutex.withLock {
            hydrationState.value = emptyMap()
        }
    }

    override fun observeDailySummaries(): Flow<List<DailySummaryEntity>> =
        summariesState.map { map -> map.values.sortedByDescending { it.dateIso } }

    override suspend fun getDailySummaries(): List<DailySummaryEntity> =
        summariesState.value.values.sortedByDescending { it.dateIso }

    override suspend fun replaceDailySummariesInRange(
        fromDateIso: String,
        toDateIso: String,
        summaries: List<DailySummaryEntity>
    ) {
        mutex.withLock {
            summariesState.update { current ->
                val retained = current.filterKeys { dateIso ->
                    dateIso < fromDateIso || dateIso > toDateIso
                }.toMutableMap()
                summaries.forEach { summary ->
                    retained[summary.dateIso] = summary
                }
                retained
            }
        }
    }

    override suspend fun clearDailySummaries() {
        mutex.withLock {
            summariesState.value = emptyMap()
        }
    }
}
