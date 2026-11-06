package com.ofekpintok.bitecoach.feature.auth.data

import com.ofekpintok.bitecoach.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody

internal class AuthRemoteDataSource(
    private val httpClient: HttpClient
) {
    suspend fun register(request: EmailAuthRequestDto): Result<AuthResponseDto> =
        safeApiCall {
            httpClient.post("/auth/register") {
                setBody(request)
            }
        }

    suspend fun login(request: EmailAuthRequestDto): Result<AuthResponseDto> =
        safeApiCall {
            httpClient.post("/auth/login") {
                setBody(request)
            }
        }

    suspend fun googleSignIn(request: GoogleAuthRequestDto): Result<AuthResponseDto> =
        safeApiCall {
            httpClient.post("/auth/google") {
                setBody(request)
            }
        }
}
