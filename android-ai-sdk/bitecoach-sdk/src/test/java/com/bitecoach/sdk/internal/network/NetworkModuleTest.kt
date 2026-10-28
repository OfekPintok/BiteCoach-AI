package com.bitecoach.sdk.internal.network

import android.content.Context
import com.bitecoach.sdk.internal.config.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.network.interceptors.AuthInterceptor
import com.bitecoach.sdk.internal.network.interceptors.RetryInterceptor
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkModuleTest {

    @Test
    fun okHttpClientIncludesAuthAndRetryInterceptors() {
        val mockContext = mockk<Context>()
        val config = BiteCoachSdkConfig(
            apiKey = "test-key",
            applicationContext = mockContext,
            enableLocalCache = false,
            timeoutSeconds = 15,
        )
        val networkModule = NetworkModule(config)
        val client = networkModule.okHttpClient

        assertEquals(15000, client.connectTimeoutMillis)
        assertEquals(15000, client.readTimeoutMillis)

        val interceptors = client.interceptors
        assertEquals(2, interceptors.size)
        assertTrue(interceptors[0] is AuthInterceptor)
        assertTrue(interceptors[1] is RetryInterceptor)
    }
}
