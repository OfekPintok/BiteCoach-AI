package com.bitecoach.sdk.internal.di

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
}