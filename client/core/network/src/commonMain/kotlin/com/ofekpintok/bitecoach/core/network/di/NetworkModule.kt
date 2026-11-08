package com.ofekpintok.bitecoach.core.network.di

import com.ofekpintok.bitecoach.core.network.DevSessionTokenProvider
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.core.network.SessionTokenProvider
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.dsl.module

public val networkModule: Module = module {
    single<Json> { HttpClientFactory.defaultJson }
    single<SessionTokenProvider> { DevSessionTokenProvider() }
    single<HttpClient> {
        HttpClientFactory.create(
            engine = get(),
            tokenProvider = get(),
            json = get(),
            unauthorizedHandler = getOrNull()
        )
    }
}

