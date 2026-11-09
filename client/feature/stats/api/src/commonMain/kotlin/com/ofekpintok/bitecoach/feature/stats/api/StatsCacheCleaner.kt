package com.ofekpintok.bitecoach.feature.stats.api

public fun interface StatsCacheCleaner {
    public suspend fun clearStatsCache()
}
