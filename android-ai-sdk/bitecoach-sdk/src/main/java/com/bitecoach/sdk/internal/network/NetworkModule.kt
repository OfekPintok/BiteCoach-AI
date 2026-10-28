package com.bitecoach.sdk.internal.network

import com.bitecoach.sdk.internal.config.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.network.interceptors.AuthInterceptor
import com.bitecoach.sdk.internal.network.interceptors.RetryInterceptor
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

internal class NetworkModule(private val config: BiteCoachSdkConfig) {

    internal val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(config.timeoutSeconds.toLong(), TimeUnit.SECONDS)
            .readTimeout(config.timeoutSeconds.toLong(), TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(config.apiKey))
            .addInterceptor(RetryInterceptor())
            .build()
    }
}