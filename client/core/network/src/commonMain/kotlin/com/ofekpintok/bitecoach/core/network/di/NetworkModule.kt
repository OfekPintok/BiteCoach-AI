package com.ofekpintok.bitecoach.core.network.di

import com.ofekpintok.bitecoach.core.network.DevSessionTokenProvider
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.core.network.SessionTokenProvider
import com.ofekpintok.bitecoach.core.network.UnauthorizedHandler
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.dsl.module

public val networkModule: Module = module {
    single<Json> { HttpClientFactory.defaultJson }
    single<HttpClient> {
        HttpClientFactory.create(
            engine = get(),
            tokenProvider = getOrNull<SessionTokenProvider>() ?: DevSessionTokenProvider(),
            json = get(),
            unauthorizedHandlerProvider = { getOrNull<UnauthorizedHandler>() }
        )
    }
}

