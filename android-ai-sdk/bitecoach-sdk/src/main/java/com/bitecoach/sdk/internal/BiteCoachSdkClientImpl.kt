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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class BiteCoachSdkClientImpl(
    private val config: BiteCoachSdkConfig,
    private val diContainer: DiContainer = DiContainer(config)
) : BiteCoachSdkClient {

    override suspend fun parseMeal(text: String): Result<MealData> = withContext(Dispatchers.IO) {
        try {
            val cached = diContainer.mealCacheRepository.get(text)
            if (cached != null) {
                return@withContext Result.success(cached)
            }

            val response = diContainer.aiProxyApi.parseMeal(text)
            val mealData = response.toPublicModel()
            diContainer.mealCacheRepository.put(text, mealData)
            Result.success(mealData)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun parseMealStream(text: String): Flow<ParseMealEvent> = flow {
        val cached = diContainer.mealCacheRepository.get(text)
        if (cached != null) {
            emit(ParseMealEvent.Result(cached))
            return@flow
        }

        val networkFlow = diContainer.aiProxyApi.fetchMealStream(text)
            .map { rawEvent ->
                when (rawEvent) {
                    is AiProxyApi.RawStreamEvent.Status -> ParseMealEvent.StatusUpdate(rawEvent.message)
                    is AiProxyApi.RawStreamEvent.Completed -> {
                        val mealData = rawEvent.response.toPublicModel()
                        diContainer.mealCacheRepository.put(text, mealData)
                        ParseMealEvent.Result(mealData)
                    }
                }
            }
        emitAll(networkFlow)
    }
        .catch { e ->
            val sdkError = e as? BiteCoachException
                ?: BiteCoachException.MealParsingStreamException(e.message ?: "Stream error", e)
            emit(ParseMealEvent.Error(sdkError))
        }
        .flowOn(Dispatchers.IO)
}
