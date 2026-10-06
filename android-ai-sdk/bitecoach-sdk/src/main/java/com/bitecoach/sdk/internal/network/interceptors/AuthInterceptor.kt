package com.bitecoach.sdk.internal.network.interceptors

import okhttp3.Interceptor
import okhttp3.Response

internal class AuthInterceptor(
    private val apiKey: String
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestWithAuth = originalRequest.newBuilder()
            .header("Authorization", "Bearer $apiKey")
            .header("User-Agent", "BiteCoach-Android-SDK/1.0")
            .build()
        return chain.proceed(requestWithAuth)
    }
}
