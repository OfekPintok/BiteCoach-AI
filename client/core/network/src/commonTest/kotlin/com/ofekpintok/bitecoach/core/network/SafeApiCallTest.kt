package com.ofekpintok.bitecoach.core.network

import com.ofekpintok.bitecoach.core.common.AppException
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SafeApiCallTest {

    @Serializable
    private data class TestDto(val id: String, val value: Int)

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test
    fun `200 OK deserializes DTO into Result success and attaches Bearer token`() = runTest {
        var capturedAuthHeader: String? = null
        val engine = MockEngine { request ->
            capturedAuthHeader = request.headers[HttpHeaders.Authorization]
            respond(
                content = """{"id":"abc","value":42}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders
            )
        }
        val client = HttpClientFactory.create(
            engine = engine,
            tokenProvider = SessionTokenProvider { "secret-jwt" }
        )

        val result = safeApiCall<TestDto> { client.get("test") }

        assertTrue(result.isSuccess)
        assertEquals(TestDto("abc", 42), result.getOrThrow())
        assertEquals("Bearer secret-jwt", capturedAuthHeader)
    }

    @Test
    fun `401 Unauthorized maps to AppException UnauthorizedException`() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"error":"Unauthorized"}""",
                status = HttpStatusCode.Unauthorized,
                headers = jsonHeaders
            )
        }
        val client = HttpClientFactory.create(engine, SessionTokenProvider { "expired" })

        val result = safeApiCall<TestDto> { client.get("test") }

        assertTrue(result.isFailure)
        assertIs<AppException.UnauthorizedException>(result.exceptionOrNull())
    }

    @Test
    fun `500 Internal Server Error maps to AppException ServerException`() = runTest {
        val engine = MockEngine {
            respond(
                content = "Database down",
                status = HttpStatusCode.InternalServerError,
                headers = jsonHeaders
            )
        }
        val client = HttpClientFactory.create(engine, SessionTokenProvider { "token" })

        val result = safeApiCall<TestDto> { client.get("test") }

        val exception = assertIs<AppException.ServerException>(result.exceptionOrNull())
        assertEquals(500, exception.httpCode)
        assertEquals("Database down", exception.message)
    }

    @Test
    fun `IOException maps to AppException NetworkException`() = runTest {
        val engine = MockEngine {
            throw IOException("Connection reset by peer")
        }
        val client = HttpClientFactory.create(engine, SessionTokenProvider { "token" })

        val result = safeApiCall<TestDto> { client.get("test") }

        val exception = assertIs<AppException.NetworkException>(result.exceptionOrNull())
        assertTrue(exception.message.orEmpty().contains("Connection reset"))
    }

    @Test
    fun `Malformed JSON maps to AppException ParsingException`() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"id": 123, "malformed": [}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders
            )
        }
        val client = HttpClientFactory.create(engine, SessionTokenProvider { "token" })

        val result = safeApiCall<TestDto> { client.get("test") }

        assertIs<AppException.ParsingException>(result.exceptionOrNull())
    }
}
