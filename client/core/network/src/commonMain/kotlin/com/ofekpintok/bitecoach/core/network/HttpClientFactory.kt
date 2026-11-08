package com.ofekpintok.bitecoach.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.plugin
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

public object HttpClientFactory {

    public val defaultJson: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
    }

    public fun create(
        engine: HttpClientEngine,
        tokenProvider: SessionTokenProvider,
        baseUrl: String = "https://api.bitecoach.ai/api/v1/",
        json: Json = defaultJson,
        unauthorizedHandler: UnauthorizedHandler? = null,
        unauthorizedHandlerProvider: (() -> UnauthorizedHandler?)? = null
    ): HttpClient {
        val client = HttpClient(engine) {
            expectSuccess = false
            install(ContentNegotiation) {
                json(json)
            }
            install(DefaultRequest) {
                url(baseUrl)
                contentType(ContentType.Application.Json)
            }
        }
        client.plugin(HttpSend).intercept { request ->
            val token = tokenProvider.getAccessToken()
            if (!token.isNullOrBlank() && !request.headers.contains(HttpHeaders.Authorization)) {
                request.header(HttpHeaders.Authorization, "Bearer $token")
            }
            val call = execute(request)
            if (call.response.status == HttpStatusCode.Unauthorized &&
                !call.request.url.encodedPath.contains("/auth/")
            ) {
                val handler = unauthorizedHandlerProvider?.invoke() ?: unauthorizedHandler
                handler?.onUnauthorized()
            }
            call
        }
        return client
    }
}

