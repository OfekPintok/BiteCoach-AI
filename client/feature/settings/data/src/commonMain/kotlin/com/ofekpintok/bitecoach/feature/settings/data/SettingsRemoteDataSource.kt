package com.ofekpintok.bitecoach.feature.settings.data

import com.ofekpintok.bitecoach.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

public class SettingsRemoteDataSource(
    private val httpClient: HttpClient
) {
    public suspend fun fetchUserSettings(): Result<UserSettingsResponseDto> = safeApiCall {
        httpClient.get("/api/v1/users/settings")
    }

    public suspend fun patchUserSettings(request: PatchUserSettingsRequestDto): Result<Unit> = safeApiCall {
        httpClient.patch("/api/v1/users/settings") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    public suspend fun deleteAccount(): Result<Unit> = safeApiCall {
        httpClient.delete("/api/v1/users/me")
    }
}
