package com.ofekpintok.bitecoach

import android.content.Context
import com.bitecoach.sdk.BiteCoachSdkClient
import com.ofekpintok.bitecoach.core.aiparser.MealParser
import com.ofekpintok.bitecoach.core.aiparser.SdkMealParserAdapter
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.module.Module
import org.koin.dsl.module

public fun createBackendFlavorModule(appContext: Context): Module = module {
    single<HttpClientEngine> { OkHttp.create() }
    single<BiteCoachSdkClient> {
        BiteCoachSdkClient.Builder(appContext)
            .setApiKey("bitecoach-real-api-key")
            .setBaseUrl("https://api.bitecoach.ai")
            .build()
    }
    single<MealParser> { SdkMealParserAdapter(get()) }
}
