package com.ofekpintok.bitecoach.feature.feed.data

import com.ofekpintok.bitecoach.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

public class MealRemoteDataSource(
    private val httpClient: HttpClient
) {
    public suspend fun fetchMealsByDate(dateIso: String): Result<List<MealDto>> = safeApiCall {
        httpClient.get("/api/v1/meals") {
            parameter("date", dateIso)
        }
    }

    public suspend fun fetchDailySummaries(
        fromDateIso: String,
        toDateIso: String,
        timeZoneId: String? = null
    ): Result<List<DailySummaryDto>> = safeApiCall {
        httpClient.get("/api/v1/meals/summary") {
            parameter("from", fromDateIso)
            parameter("to", toDateIso)
            if (!timeZoneId.isNullOrBlank()) {
                parameter("tz", timeZoneId)
            }
        }
    }

    public suspend fun createMeal(request: CreateMealRequestDto): Result<MealDto> = safeApiCall {
        httpClient.post("/api/v1/meals") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    public suspend fun patchMeal(
        serverId: String,
        request: PatchMealRequestDto
    ): Result<MealDto> = safeApiCall {
        httpClient.patch("/api/v1/meals/$serverId") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    public suspend fun deleteMeal(serverId: String): Result<Unit> = safeApiCall {
        httpClient.delete("/api/v1/meals/$serverId")
    }

    public suspend fun fetchHydration(dateIso: String): Result<HydrationDto> = safeApiCall {
        httpClient.get("/api/v1/hydration") {
            parameter("date", dateIso)
        }
    }

    public suspend fun addHydration(request: AddHydrationRequestDto): Result<HydrationDto> = safeApiCall {
        httpClient.post("/api/v1/hydration") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }
}

