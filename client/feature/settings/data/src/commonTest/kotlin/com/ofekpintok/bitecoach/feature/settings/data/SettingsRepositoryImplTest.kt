package com.ofekpintok.bitecoach.feature.settings.data

import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsRepositoryImplTest {

    private fun createClient(
        statusCode: HttpStatusCode = HttpStatusCode.OK,
        getResponseJson: String = """{"status":"ok"}""",
        onCall: (String) -> Unit = {}
    ): HttpClient = HttpClient(MockEngine) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        engine {
            addHandler { request ->
                assertEquals("/api/v1/users/settings", request.url.encodedPath)
                if (request.method == HttpMethod.Get) {
                    respond(
                        content = getResponseJson,
                        status = statusCode,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )
                } else {
                    assertEquals(HttpMethod.Patch, request.method)
                    val body = request.body.toByteArray().decodeToString()
                    onCall(body)
                    respond(
                        content = """{"status":"ok"}""",
                        status = statusCode,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )
                }
            }
        }
    }

    @Test
    fun `observeNotificationPreferences returns default preferences when empty`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        val remote = SettingsRemoteDataSource(createClient())
        val repository = SettingsRepositoryImpl(local, remote)

        val prefs = repository.observeNotificationPreferences().first()

        assertTrue(prefs.skippedMealsEnabled)
        assertTrue(prefs.hydrationAlertsEnabled)
        assertEquals(QuietHours.DEFAULT_START_TIME, prefs.quietHours.startTime)
        assertEquals(QuietHours.DEFAULT_END_TIME, prefs.quietHours.endTime)
    }

    @Test
    fun `setSkippedMealsEnabled updates local store and syncs with backend`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        var capturedPayload: String? = null
        val remote = SettingsRemoteDataSource(createClient { capturedPayload = it })
        val repository = SettingsRepositoryImpl(local, remote)

        val result = repository.setSkippedMealsEnabled(false)

        assertTrue(result.isSuccess)
        val updated = repository.observeNotificationPreferences().first()
        assertFalse(updated.skippedMealsEnabled)
        assertTrue(updated.hydrationAlertsEnabled)
        assertTrue(capturedPayload?.contains("\"skippedMealsEnabled\":false") == true)
    }

    @Test
    fun `setHydrationAlertsEnabled updates local store and syncs with backend`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        var capturedPayload: String? = null
        val remote = SettingsRemoteDataSource(createClient { capturedPayload = it })
        val repository = SettingsRepositoryImpl(local, remote)

        val result = repository.setHydrationAlertsEnabled(false)

        assertTrue(result.isSuccess)
        val updated = repository.observeNotificationPreferences().first()
        assertFalse(updated.hydrationAlertsEnabled)
        assertTrue(capturedPayload?.contains("\"hydrationAlertsEnabled\":false") == true)
    }

    @Test
    fun `setQuietHours updates local store and syncs with backend`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        var capturedPayload: String? = null
        val remote = SettingsRemoteDataSource(createClient { capturedPayload = it })
        val repository = SettingsRepositoryImpl(local, remote)

        val newQuietHours = QuietHours(startTime = "23:00", endTime = "07:00")
        val result = repository.setQuietHours(newQuietHours)

        assertTrue(result.isSuccess)
        val updated = repository.observeNotificationPreferences().first()
        val payload = kotlin.test.assertNotNull(capturedPayload)
        assertTrue(payload.contains("\"startTime\":\"23:00\""))
        assertTrue(payload.contains("\"endTime\":\"07:00\""))
    }

    @Test
    fun `setSkippedMealsEnabled preserves local update when backend sync fails`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        val remote = SettingsRemoteDataSource(createClient(HttpStatusCode.InternalServerError))
        val repository = SettingsRepositoryImpl(local, remote)

        val result = repository.setSkippedMealsEnabled(false)

        assertTrue(result.isFailure)
        val updated = repository.observeNotificationPreferences().first()
        assertFalse(updated.skippedMealsEnabled)
    }

    @Test
    fun `clearSettings removes all stored preferences`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        local.setSkippedMealsEnabled(false)
        local.setHydrationAlertsEnabled(false)
        local.setQuietHours(QuietHours("01:00", "06:00"))

        local.clearSettings()

        val prefs = local.observeNotificationPreferences().first()
        assertTrue(prefs.skippedMealsEnabled)
        assertTrue(prefs.hydrationAlertsEnabled)
        assertEquals(QuietHours.DEFAULT_START_TIME, prefs.quietHours.startTime)
        assertEquals(QuietHours.DEFAULT_END_TIME, prefs.quietHours.endTime)
        val lang = local.observeAppLanguage().first()
        assertEquals(AppLanguage.SYSTEM, lang)
    }

    @Test
    fun `observeAppLanguage returns SYSTEM by default and reflects setAppLanguage`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        var capturedPayload: String? = null
        val remote = SettingsRemoteDataSource(createClient { capturedPayload = it })
        val repository = SettingsRepositoryImpl(local, remote)

        assertEquals(AppLanguage.SYSTEM, repository.observeAppLanguage().first())

        val result = repository.setAppLanguage(AppLanguage.HEBREW)
        assertTrue(result.isSuccess)
        assertEquals(AppLanguage.HEBREW, repository.observeAppLanguage().first())
        val payload = kotlin.test.assertNotNull(capturedPayload)
        assertTrue(payload.contains("\"language\":\"he\""))
    }

    @Test
    fun `setAppLanguage preserves local update when backend sync fails`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        val remote = SettingsRemoteDataSource(createClient(HttpStatusCode.InternalServerError))
        val repository = SettingsRepositoryImpl(local, remote)

        val result = repository.setAppLanguage(AppLanguage.ENGLISH)
        assertTrue(result.isFailure)
        assertEquals(AppLanguage.ENGLISH, repository.observeAppLanguage().first())
    }

    @Test
    fun `syncSettings fetches remote settings and hydrates local preferences`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        val remoteJson = """
            {
                "language": "he",
                "notificationPreferences": {
                    "skippedMealsEnabled": false,
                    "hydrationAlertsEnabled": false,
                    "quietHours": {
                        "startTime": "23:30",
                        "endTime": "07:30"
                    }
                }
            }
        """.trimIndent()
        val remote = SettingsRemoteDataSource(createClient(getResponseJson = remoteJson))
        val repository = SettingsRepositoryImpl(local, remote)

        val result = repository.syncSettings()

        assertTrue(result.isSuccess)
        assertEquals(AppLanguage.HEBREW, repository.observeAppLanguage().first())
        val prefs = repository.observeNotificationPreferences().first()
        assertFalse(prefs.skippedMealsEnabled)
        assertFalse(prefs.hydrationAlertsEnabled)
        assertEquals("23:30", prefs.quietHours.startTime)
        assertEquals("07:30", prefs.quietHours.endTime)
    }

    @Test
    fun `syncSettings preserves explicit local language when remote is default system and syncs to remote`() = runTest {
        val store = InMemoryPreferencesStore()
        val local = SettingsLocalDataSource(store)
        local.setAppLanguage(AppLanguage.HEBREW)
        var capturedPatch: String? = null
        val remoteJson = """
            {
                "language": "system",
                "notificationPreferences": {
                    "skippedMealsEnabled": true,
                    "hydrationAlertsEnabled": true,
                    "quietHours": {
                        "startTime": "22:00",
                        "endTime": "08:00"
                    }
                }
            }
        """.trimIndent()
        val remote = SettingsRemoteDataSource(createClient(getResponseJson = remoteJson) { capturedPatch = it })
        val repository = SettingsRepositoryImpl(local, remote)

        val result = repository.syncSettings()

        assertTrue(result.isSuccess)
        assertEquals(AppLanguage.HEBREW, repository.observeAppLanguage().first())
        val patch = kotlin.test.assertNotNull(capturedPatch)
        assertTrue(patch.contains("\"language\":\"he\""))
    }

    @Test
    fun `deleteAccount calls DELETE on users me and returns success on 204 NoContent`() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null
        val client = HttpClient(MockEngine) {
            engine {
                addHandler { request ->
                    requestedPath = request.url.encodedPath
                    requestedMethod = request.method
                    respond(
                        content = "",
                        status = HttpStatusCode.NoContent
                    )
                }
            }
        }
        val store = InMemoryPreferencesStore()
        val repository = SettingsRepositoryImpl(
            localDataSource = SettingsLocalDataSource(store),
            remoteDataSource = SettingsRemoteDataSource(client)
        )

        val result = repository.deleteAccount()

        assertTrue(result.isSuccess)
        assertEquals("/api/v1/users/me", requestedPath)
        assertEquals(HttpMethod.Delete, requestedMethod)
    }

    @Test
    fun `deleteAccount returns failure on HTTP 500 server error`() = runTest {
        val client = HttpClient(MockEngine) {
            engine {
                addHandler {
                    respond(
                        content = "Server error",
                        status = HttpStatusCode.InternalServerError
                    )
                }
            }
        }
        val store = InMemoryPreferencesStore()
        val repository = SettingsRepositoryImpl(
            localDataSource = SettingsLocalDataSource(store),
            remoteDataSource = SettingsRemoteDataSource(client)
        )

        val result = repository.deleteAccount()

        assertFalse(result.isSuccess)
    }
}
