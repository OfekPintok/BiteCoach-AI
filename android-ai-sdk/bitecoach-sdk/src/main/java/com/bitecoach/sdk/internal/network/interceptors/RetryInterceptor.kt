package com.bitecoach.sdk.internal.network.interceptors

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import kotlin.random.Random

internal class RetryInterceptor : Interceptor {

    private val maxRetries = 2
    private val initialBackoffMs = 500L

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var response: Response?
        var attempt = 0
        var backoff = initialBackoffMs

        while (attempt <= maxRetries) {
            try {
                response = chain.proceed(request)

                if (response.isSuccessful || (response.code != 429 && response.code !in 500..599)) {
                    return response
                }

                if (attempt == maxRetries) {
                    return response
                }

                response.close()

            } catch (e: IOException) {
                if (attempt == maxRetries) throw e
            }

            val jitteredBackoff = Random.nextLong(backoff / 2, backoff + 1)
            Thread.sleep(jitteredBackoff)
            backoff *= 2
            attempt++
        }

        throw IOException("Unexpected network failure after $maxRetries retries")
    }
}