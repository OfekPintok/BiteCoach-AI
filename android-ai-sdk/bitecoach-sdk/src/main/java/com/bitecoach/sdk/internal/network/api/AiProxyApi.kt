package com.bitecoach.sdk.internal.network.api

import com.bitecoach.sdk.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.network.models.ParseMealRequest
import com.bitecoach.sdk.internal.network.models.ParseMealResponse
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

internal class AiProxyApi(
    private val okHttpClient: OkHttpClient,
    private val config: BiteCoachSdkConfig,
) {
    private val jsonConfig = Json { ignoreUnknownKeys = true }

    @Throws(Exception::class)
    fun parseMeal(text: String): ParseMealResponse {
        val payload = ParseMealRequest(text)
        val jsonBody = jsonConfig.encodeToString(payload)

        val body = jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url("${config.baseUrl}${ApiRoutes.PARSE_MEAL}")
            .post(body)
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("Network error: HTTP ${response.code}")
            }
            return jsonConfig.decodeFromString(response.body.string())
        }
    }
}