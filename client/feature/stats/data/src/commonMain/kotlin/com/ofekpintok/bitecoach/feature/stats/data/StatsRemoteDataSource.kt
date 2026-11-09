package com.ofekpintok.bitecoach.feature.stats.data

import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter

internal class StatsRemoteDataSource(
    private val httpClient: HttpClient,
    private val timeZoneProvider: TimeZoneProvider = TimeZoneProvider { kotlinx.datetime.TimeZone.currentSystemDefault() },
) {
    suspend fun fetchStats(rangeParam: String): Result<StatsDto> = safeApiCall {
        httpClient.get("/api/v1/stats") {
            parameter("range", rangeParam)
            parameter("tz", timeZoneProvider.currentTimeZone().id)
        }
    }
}
