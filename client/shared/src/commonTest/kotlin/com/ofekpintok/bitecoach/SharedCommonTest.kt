package com.ofekpintok.bitecoach

import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.core.datastore.InMemorySecureStorage
import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import com.ofekpintok.bitecoach.core.datastore.SecureStorage
import com.ofekpintok.bitecoach.core.network.UnauthorizedHandler
import com.ofekpintok.bitecoach.di.sharedCoreModules
import com.ofekpintok.bitecoach.feature.auth.domain.AuthRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineCapability
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpProtocolVersion
import io.ktor.http.HttpStatusCode
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.InternalAPI
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SharedCommonTest {

    @Test
    fun example() {
        assertEquals(3, 1 + 2)
    }

    @OptIn(InternalAPI::class)
    @Test
    fun `sharedCoreModules resolves network and auth dependencies without circular reference`() {
        val dummyEngine = object : HttpClientEngine {
            override val config: HttpClientEngineConfig = HttpClientEngineConfig()
            override val coroutineContext: CoroutineContext = Dispatchers.Unconfined
            override val dispatcher: CoroutineDispatcher = Dispatchers.Unconfined
            override val supportedCapabilities: Set<HttpClientEngineCapability<*>> = emptySet()
            override suspend fun execute(data: HttpRequestData): HttpResponseData {
                return HttpResponseData(
                    statusCode = HttpStatusCode.OK,
                    requestTime = GMTDate(),
                    headers = Headers.Empty,
                    version = HttpProtocolVersion.HTTP_1_1,
                    body = "{}",
                    callContext = Dispatchers.Unconfined
                )
            }
            override fun close() {}
        }
        val testEngineModule = module {
            single<HttpClientEngine> { dummyEngine }
            single<PreferencesStore> { InMemoryPreferencesStore() }
            single<SecureStorage> { InMemorySecureStorage() }
        }
        val koinApp = koinApplication {
            allowOverride(true)
            modules(sharedCoreModules(listOf(testEngineModule)))
        }
        try {
            val httpClient = koinApp.koin.getOrNull<HttpClient>()
            assertNotNull(httpClient)

            val authRepository = koinApp.koin.getOrNull<AuthRepository>()
            assertNotNull(authRepository)

            val unauthorizedHandler = koinApp.koin.getOrNull<UnauthorizedHandler>()
            assertNotNull(unauthorizedHandler)
        } finally {
            koinApp.close()
        }
    }
}