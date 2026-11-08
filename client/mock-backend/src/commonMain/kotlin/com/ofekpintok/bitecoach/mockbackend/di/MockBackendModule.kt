package com.ofekpintok.bitecoach.mockbackend.di

import com.ofekpintok.bitecoach.core.aiparser.MealParser
import com.ofekpintok.bitecoach.mockbackend.FakeMealParser
import com.ofekpintok.bitecoach.mockbackend.MockBackendRouter
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.module.Module
import org.koin.dsl.module

public val mockBackendModule: Module = module {
    single { MockBackendRouter(seedDefaultHistory = true) }
    single<HttpClientEngine> { get<MockBackendRouter>().createEngine() }
    single<MealParser> { FakeMealParser(streamDelayMs = 1200L) }
}
