package com.bitecoach.sdk.internal.di

import com.bitecoach.sdk.internal.cache.DefaultMealCacheRepository
import com.bitecoach.sdk.internal.cache.MealCacheDbHelper
import com.bitecoach.sdk.internal.cache.MealCacheRepository
import com.bitecoach.sdk.internal.cache.NoOpMealCacheRepository
import com.bitecoach.sdk.internal.cache.SqliteMealCacheDataSource
import com.bitecoach.sdk.internal.config.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.network.NetworkModule
import com.bitecoach.sdk.internal.network.api.AiProxyApi

internal class DiContainer(
    private val config: BiteCoachSdkConfig
) {
    internal val networkModule: NetworkModule by lazy {
        NetworkModule(config)
    }

    internal val aiProxyApi: AiProxyApi by lazy {
        AiProxyApi(networkModule.okHttpClient, config)
    }

    internal val mealCacheRepository: MealCacheRepository by lazy {
        if (config.enableLocalCache) {
            val dbHelper = MealCacheDbHelper(config.applicationContext)
            val dataSource = SqliteMealCacheDataSource(dbHelper)
            DefaultMealCacheRepository(dataSource = dataSource)
        } else {
            NoOpMealCacheRepository
        }
    }
}