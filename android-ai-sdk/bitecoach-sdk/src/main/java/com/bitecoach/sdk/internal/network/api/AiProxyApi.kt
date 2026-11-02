package com.bitecoach.sdk.internal.network.api

import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.internal.config.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.network.models.ParseMealRequest
import com.bitecoach.sdk.internal.network.models.ParseMealResponse
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources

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
                throw BiteCoachException.NetworkException(
                    httpCode = response.code,
                    message = "Network error: HTTP ${response.code}"
                )
            }

            return decodeMealResponse(response.body.string())
        }
    }

    private fun decodeMealResponse(rawJson: String): ParseMealResponse {
        try {
            return jsonConfig.decodeFromString<ParseMealResponse>(rawJson)
        } catch (e: Exception) {
            throw BiteCoachException.ParsingException(e)
        }
    }

    internal sealed interface RawStreamEvent {
        data class Status(val message: String) : RawStreamEvent
        data class Completed(val response: ParseMealResponse) : RawStreamEvent
    }

    fun fetchMealStream(text: String): Flow<RawStreamEvent> = callbackFlow {
        trySend(RawStreamEvent.Status("Initiating connection..."))

        val payload = ParseMealRequest(text)
        val jsonBody = jsonConfig.encodeToString(payload)
        val body = jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url("${config.baseUrl}${ApiRoutes.PARSE_MEAL_STREAM}")
            .post(body)
            .addHeader("Accept", "text/event-stream")
            .build()

        val listener = object : EventSourceListener() {
            private val accumulatedJson = StringBuilder()

            override fun onOpen(eventSource: EventSource, response: Response) {
                trySend(RawStreamEvent.Status("Connected. Receiving data..."))
            }

            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                accumulatedJson.append(data)
            }

            override fun onClosed(eventSource: EventSource) {
                try {
                    trySend(RawStreamEvent.Status("Parsing results..."))
                    val dto = decodeMealResponse(accumulatedJson.toString())
                    trySend(RawStreamEvent.Completed(dto))
                    close()
                } catch (e: BiteCoachException.ParsingException) {
                    close(e)
                } catch (e: Exception) {
                    close(BiteCoachException.ParsingException(e))
                }
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                close(
                    BiteCoachException.MealParsingStreamException(
                        message = response?.message ?: t?.message ?: "SSE Stream Failed",
                        cause = t
                    )
                )
            }
        }

        val eventSource = EventSources.createFactory(okHttpClient).newEventSource(request, listener)
        awaitClose { eventSource.cancel() }
    }
}