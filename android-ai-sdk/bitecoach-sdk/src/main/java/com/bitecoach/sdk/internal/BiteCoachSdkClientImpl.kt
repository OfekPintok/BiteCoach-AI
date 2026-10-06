package com.bitecoach.sdk.internal

import com.bitecoach.sdk.BiteCoachSdkClient
import com.bitecoach.sdk.BiteCoachSdkConfig
import com.bitecoach.sdk.internal.di.DiContainer
import com.bitecoach.sdk.models.MealData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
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

    override fun parseMealStream(text: String): Flow<String> {
        return emptyFlow()
    }
}
