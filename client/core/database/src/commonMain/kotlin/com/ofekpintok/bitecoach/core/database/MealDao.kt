package com.ofekpintok.bitecoach.core.database

import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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
    public suspend fun clearAll()

    public fun observeWaterIntakeMap(): Flow<Map<String, Int>>
    public suspend fun getWaterIntakeMl(dateIso: String): Int
    public suspend fun setWaterIntakeMl(dateIso: String, waterMl: Int)
    public suspend fun addWaterIntakeMl(dateIso: String, deltaMl: Int): Int
    public suspend fun mergeRemoteWaterIntakeMl(dateIso: String, remoteWaterMl: Int): Int
    public suspend fun clearWaterIntake()
}

public class PreferencesMealDao(
    private val preferencesStore: PreferencesStore,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
) : MealDao {
    private val mutex = Mutex()

    override fun observeAllMeals(): Flow<List<MealEntity>> =
        preferencesStore.observeString(KEY_MEALS_TABLE).map { raw ->
            decodeList(raw).sortedBy { it.timestampEpochMillis }
        }

    override suspend fun getAllMeals(): List<MealEntity> =
        decodeList(preferencesStore.getString(KEY_MEALS_TABLE)).sortedBy { it.timestampEpochMillis }

    override suspend fun getMealByClientId(clientId: String): MealEntity? =
        getAllMeals().firstOrNull { it.clientId == clientId }

    override suspend fun upsertMeal(meal: MealEntity) {
        mutex.withLock {
            val current = decodeList(preferencesStore.getString(KEY_MEALS_TABLE)).toMutableList()
            val index = current.indexOfFirst { it.clientId == meal.clientId }
            if (index >= 0) {
                current[index] = meal
            } else {
                current.add(meal)
            }
            preferencesStore.putString(KEY_MEALS_TABLE, json.encodeToString(current))
        }
    }

    override suspend fun updateMeal(clientId: String, transform: (MealEntity) -> MealEntity): MealEntity? =
        mutex.withLock {
            val current = decodeList(preferencesStore.getString(KEY_MEALS_TABLE)).toMutableList()
            val index = current.indexOfFirst { it.clientId == clientId }
            if (index < 0) return@withLock null
            val updated = transform(current[index])
            current[index] = updated
            preferencesStore.putString(KEY_MEALS_TABLE, json.encodeToString(current))
            updated
        }

    override suspend fun mergeRemoteMeals(
        remoteMeals: List<MealEntity>,
        maxRevisionByClientId: Map<String, Long>
    ) {
        if (remoteMeals.isEmpty()) return
        mutex.withLock {
            val byClientId = decodeList(preferencesStore.getString(KEY_MEALS_TABLE))
                .associateBy { it.clientId }
                .toMutableMap()
            remoteMeals.forEach { remote ->
                val local = byClientId[remote.clientId]
                val maxAllowedRev = maxRevisionByClientId[remote.clientId]
                val isNotStale = local == null || maxAllowedRev == null || local.localRevision <= maxAllowedRev
                if (local == null || (local.syncStatus == "SYNCED" && isNotStale)) {
                    val nextRevision = local?.localRevision ?: remote.localRevision
                    byClientId[remote.clientId] = remote.copy(localRevision = nextRevision)
                }
            }
            preferencesStore.putString(
                KEY_MEALS_TABLE,
                json.encodeToString(byClientId.values.sortedBy { it.timestampEpochMillis })
            )
        }
    }

    override suspend fun upsertAll(meals: List<MealEntity>) {
        if (meals.isEmpty()) return
        mutex.withLock {
            val byClientId = decodeList(preferencesStore.getString(KEY_MEALS_TABLE))
                .associateBy { it.clientId }
                .toMutableMap()
            meals.forEach { entity ->
                byClientId[entity.clientId] = entity
            }
            preferencesStore.putString(
                KEY_MEALS_TABLE,
                json.encodeToString(byClientId.values.sortedBy { it.timestampEpochMillis })
            )
        }
    }

    override suspend fun clearAll() {
        mutex.withLock {
            preferencesStore.remove(KEY_MEALS_TABLE)
        }
    }

    override fun observeWaterIntakeMap(): Flow<Map<String, Int>> =
        preferencesStore.observeString(KEY_HYDRATION_TABLE).map { raw ->
            decodeHydrationMap(raw)
        }

    override suspend fun getWaterIntakeMl(dateIso: String): Int =
        decodeHydrationMap(preferencesStore.getString(KEY_HYDRATION_TABLE))[dateIso] ?: 0

    override suspend fun setWaterIntakeMl(dateIso: String, waterMl: Int) {
        mutex.withLock {
            val current = decodeHydrationMap(preferencesStore.getString(KEY_HYDRATION_TABLE)).toMutableMap()
            current[dateIso] = waterMl.coerceAtLeast(0)
            preferencesStore.putString(KEY_HYDRATION_TABLE, json.encodeToString(current))
        }
    }

    override suspend fun addWaterIntakeMl(dateIso: String, deltaMl: Int): Int =
        mutex.withLock {
            val current = decodeHydrationMap(preferencesStore.getString(KEY_HYDRATION_TABLE)).toMutableMap()
            val updated = ((current[dateIso] ?: 0) + deltaMl).coerceAtLeast(0)
            current[dateIso] = updated
            preferencesStore.putString(KEY_HYDRATION_TABLE, json.encodeToString(current))
            updated
        }

    override suspend fun mergeRemoteWaterIntakeMl(dateIso: String, remoteWaterMl: Int): Int =
        mutex.withLock {
            val current = decodeHydrationMap(preferencesStore.getString(KEY_HYDRATION_TABLE)).toMutableMap()
            val resolved = maxOf(current[dateIso] ?: 0, remoteWaterMl.coerceAtLeast(0))
            current[dateIso] = resolved
            preferencesStore.putString(KEY_HYDRATION_TABLE, json.encodeToString(current))
            resolved
        }

    override suspend fun clearWaterIntake() {
        mutex.withLock {
            preferencesStore.remove(KEY_HYDRATION_TABLE)
        }
    }

    private fun decodeList(raw: String?): List<MealEntity> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<MealEntity>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeHydrationMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrDefault(emptyMap())
    }

    public companion object {
        public const val KEY_MEALS_TABLE: String = "db_meals_table_v1"
        public const val KEY_HYDRATION_TABLE: String = "db_hydration_table_v1"
    }
}

public class InMemoryMealDao(
    initialMeals: List<MealEntity> = emptyList()
) : MealDao {
    private val mutex = Mutex()
    private val state = MutableStateFlow(initialMeals.associateBy { it.clientId })
    private val hydrationState = MutableStateFlow<Map<String, Int>>(emptyMap())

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
                    val isNotStale = local == null || maxAllowedRev == null || local.localRevision <= maxAllowedRev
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

    override suspend fun clearAll() {
        mutex.withLock {
            state.value = emptyMap()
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
}

