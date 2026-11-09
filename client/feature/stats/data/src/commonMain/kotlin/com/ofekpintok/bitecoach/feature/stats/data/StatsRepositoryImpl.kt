package com.ofekpintok.bitecoach.feature.stats.data

import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import com.ofekpintok.bitecoach.feature.stats.api.StatsCacheCleaner
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRepository
import com.ofekpintok.bitecoach.feature.stats.domain.StatsTrends
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

public class StatsRepositoryImpl internal constructor(
    private val remoteDataSource: StatsRemoteDataSource,
    private val localDataSource: StatsLocalDataSource,
) : StatsRepository, StatsCacheCleaner {

    public constructor(
        httpClient: HttpClient,
        preferencesStore: PreferencesStore,
        timeZoneProvider: TimeZoneProvider = TimeZoneProvider { kotlinx.datetime.TimeZone.currentSystemDefault() },
    ) : this(
        remoteDataSource = StatsRemoteDataSource(httpClient, timeZoneProvider),
        localDataSource = StatsLocalDataSource(preferencesStore),
    )

    override fun observeTrends(range: StatsRange): Flow<StatsTrends?> {
        val key = range.toParam()
        return localDataSource.observeStats(key).map { dto ->
            dto?.toDomain(range)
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
