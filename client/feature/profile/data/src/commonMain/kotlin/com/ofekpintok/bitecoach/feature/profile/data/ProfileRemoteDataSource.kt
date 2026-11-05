package com.ofekpintok.bitecoach.feature.profile.data

import com.ofekpintok.bitecoach.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

internal class ProfileRemoteDataSource(
    private val httpClient: HttpClient
) {
    suspend fun fetchCurrentUser(): Result<UserDto> = safeApiCall {
        httpClient.get("/api/v1/users/me")
    }

    suspend fun updateGoals(request: UpdateGoalsRequestDto): Result<UserDto> = safeApiCall {
        httpClient.put("/api/v1/users/me/goals") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }
}
