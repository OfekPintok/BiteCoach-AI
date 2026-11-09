package com.ofekpintok.bitecoach.feature.stats.data

import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

internal class StatsLocalDataSource(
    private val preferencesStore: PreferencesStore,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun observeStats(rangeKey: String): Flow<StatsDto?> {
        return preferencesStore.observeString("stats_cache_$rangeKey").map { raw ->
            raw?.let {
                runCatching { json.decodeFromString<StatsDto>(it) }.getOrNull()
            }
        }
    }

    suspend fun saveStats(rangeKey: String, statsDto: StatsDto) {
        val raw = json.encodeToString(StatsDto.serializer(), statsDto)
        preferencesStore.putString("stats_cache_$rangeKey", raw)
    }

    suspend fun clearStatsCache() {
        preferencesStore.remove("stats_cache_7D")
        preferencesStore.remove("stats_cache_30D")
    }
}
