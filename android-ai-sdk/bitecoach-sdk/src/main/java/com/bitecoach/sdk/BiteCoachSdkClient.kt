package com.bitecoach.sdk

import android.content.Context
import com.bitecoach.sdk.api.events.ParseMealEvent
import com.bitecoach.sdk.api.models.MealData
import com.bitecoach.sdk.internal.BiteCoachSdkClientImpl
import com.bitecoach.sdk.internal.config.BiteCoachSdkConfig
import kotlinx.coroutines.flow.Flow

public interface BiteCoachSdkClient {

    public class Builder public constructor(context: Context) {
        private val appContext = context.applicationContext

        private var apiKey: String? = null

        private var enableLocalCache: Boolean = true
        private var timeoutSeconds: Int = 30

        public fun setApiKey(key: String): Builder {
            this.apiKey = key
            return this
        }

        public fun setEnableLocalCache(enable: Boolean): Builder {
            this.enableLocalCache = enable
            return this
        }

        public fun setTimeoutSeconds(seconds: Int): Builder {
            require(seconds > 0) { "BiteCoach SDK: Timeout must be strictly positive." }
            this.timeoutSeconds = seconds
            return this
        }

        public fun build(): BiteCoachSdkClient {
            val validApiKey = requireNotNull(apiKey) {
                "BiteCoach SDK: API Key is missing. Call setApiKey() before build()."
            }

            val config = BiteCoachSdkConfig(
                apiKey = validApiKey,
                applicationContext = appContext,
                enableLocalCache = enableLocalCache,
                timeoutSeconds = timeoutSeconds
            )

            return BiteCoachSdkClientImpl(config)
        }
    }

    public suspend fun parseMeal(text: String): Result<MealData>

    public fun parseMealStream(text: String): Flow<ParseMealEvent>
}