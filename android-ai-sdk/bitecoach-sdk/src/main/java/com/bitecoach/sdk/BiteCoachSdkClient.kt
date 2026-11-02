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
        private var baseUrl: String = "http://10.0.2.2:3000"
        private var enableLocalCache: Boolean = true
        private var timeoutSeconds: Int = 30

        public fun setApiKey(key: String): Builder {
            this.apiKey = key
            return this
        }

        public fun setBaseUrl(baseUrl: String): Builder {
            require(baseUrl.isNotBlank()) { "BiteCoach SDK: Base URL cannot be blank." }
            this.baseUrl = baseUrl.trimEnd('/')
            return this
        }

        /**
         * Enables or disables the on-device meal parse cache (enabled by default).
         *
         * When enabled, validated results for previously parsed prompts are stored locally
         * and returned immediately on subsequent calls to [parseMeal] or [parseMealStream]
         * (for example, when replaying a prompt for a Quick-Add feature) without making
         * a network or LLM request.
         */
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
                timeoutSeconds = timeoutSeconds,
                baseUrl = baseUrl
            )

            return BiteCoachSdkClientImpl(config)
        }
    }

    public suspend fun parseMeal(text: String): Result<MealData>

    public fun parseMealStream(text: String): Flow<ParseMealEvent>
}