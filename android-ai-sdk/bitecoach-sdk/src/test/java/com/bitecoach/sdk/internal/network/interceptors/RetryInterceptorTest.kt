package com.bitecoach.sdk.internal.network.interceptors

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class RetryInterceptorTest {

    private val retryInterceptor = RetryInterceptor()

    @Test
    fun doesNotRetryOnSuccessfulResponse() {
        val request = Request.Builder().url("https://api.example.com").build()
        val response = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("".toResponseBody())
            .build()

        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(request) } returns response

        val result = retryInterceptor.intercept(chain)

        assertEquals(200, result.code)
        verify(exactly = 1) { chain.proceed(request) }
    }

    @Test
    fun retriesOnServerErrorAndSucceeds() {
        val request = Request.Builder().url("https://api.example.com").build()
        val errorResponse = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(500)
            .message("Internal Server Error")
            .body("".toResponseBody())
            .build()
        val successResponse = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("".toResponseBody())
            .build()

        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(request) } returnsMany listOf(errorResponse, successResponse)

        val result = retryInterceptor.intercept(chain)

        assertEquals(200, result.code)
        verify(exactly = 2) { chain.proceed(request) }
    }

    @Test
    fun retriesOnIOExceptionAndThrowsWhenMaxRetriesExceeded() {
        val request = Request.Builder().url("https://api.example.com").build()

        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(request) } throws IOException("Connection failed")

        try {
            retryInterceptor.intercept(chain)
            assert(value = false) { "Expected IOException" }
        } catch (e: IOException) {
            assertEquals("Connection failed", e.message)
        }

        verify(exactly = 3) { chain.proceed(request) }
    }
}
