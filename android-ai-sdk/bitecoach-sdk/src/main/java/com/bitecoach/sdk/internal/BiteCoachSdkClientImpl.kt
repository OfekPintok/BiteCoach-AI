package com.bitecoach.sdk.internal

import com.bitecoach.sdk.BiteCoachSdkClient
import com.bitecoach.sdk.api.events.ParseMealEvent
import com.bitecoach.sdk.api.models.BiteCoachException
import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.internal.config.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.di.DiContainer
import com.bitecoach.sdk.internal.network.api.AiProxyApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class BiteCoachSdkClientImpl(
    private val config: BiteCoachSdkConfig,
    private val diContainer: DiContainer = DiContainer(config)
) : BiteCoachSdkClient {

    override suspend fun parseMeal(text: String): Result<MealData> = withContext(Dispatchers.IO) {
        try {
            val response = diContainer.aiProxyApi.parseMeal(text)
            Result.success(response.toPublicModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun parseMealStream(text: String): Flow<ParseMealEvent> =
        diContainer.aiProxyApi.fetchMealStream(text)
            .map { rawEvent ->
                when (rawEvent) {
                    is AiProxyApi.RawStreamEvent.Status -> ParseMealEvent.StatusUpdate(rawEvent.message)
                    is AiProxyApi.RawStreamEvent.Completed -> ParseMealEvent.Result(rawEvent.response.toPublicModel())
                }
            }
            .catch { e ->
                val sdkError = e as? BiteCoachException
                    ?: BiteCoachException.MealParsingStreamException(e.message ?: "Stream error", e)
                emit(ParseMealEvent.Error(sdkError))
            }
            .flowOn(Dispatchers.IO)
}
