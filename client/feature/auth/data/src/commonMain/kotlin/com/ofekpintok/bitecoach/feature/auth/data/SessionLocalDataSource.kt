package com.ofekpintok.bitecoach.feature.auth.data

import com.ofekpintok.bitecoach.core.datastore.SecureStorage
import com.ofekpintok.bitecoach.core.network.HttpClientFactory
import com.ofekpintok.bitecoach.core.network.SessionTokenProvider
import com.ofekpintok.bitecoach.feature.auth.api.AuthProvider
import com.ofekpintok.bitecoach.feature.auth.api.Session
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
internal data class StoredSessionDto(
    val userId: String,
    val email: String,
    val accessToken: String,
    val authProvider: String = AuthProvider.EMAIL.name
)

internal class SessionLocalDataSource(
    private val secureStorage: SecureStorage,
    private val json: Json = HttpClientFactory.defaultJson
) : SessionTokenProvider {
    private val mutex = Mutex()

    fun observeSession(): Flow<Session?> =
        secureStorage.observeString(KEY_SESSION_JSON)
            .map { raw -> raw?.let(::decodeSessionOrNull) }
            .distinctUntilChanged()

    suspend fun getSession(): Session? =
        secureStorage.getString(KEY_SESSION_JSON)?.let(::decodeSessionOrNull)

    suspend fun saveSession(session: Session) {
        mutex.withLock {
            val dto = StoredSessionDto(
                userId = session.userId,
                email = session.email,
                accessToken = session.accessToken,
                authProvider = session.authProvider.name
            )
            secureStorage.putString(KEY_SESSION_JSON, json.encodeToString(dto))
        }
    }

    suspend fun clearSession() {
        mutex.withLock {
            secureStorage.remove(KEY_SESSION_JSON)
        }
    }

    override suspend fun getAccessToken(): String? = getSession()?.accessToken

    private fun decodeSessionOrNull(raw: String): Session? =
        runCatching {
            val dto = json.decodeFromString<StoredSessionDto>(raw)
            val provider = runCatching { AuthProvider.valueOf(dto.authProvider.uppercase()) }
                .getOrDefault(AuthProvider.EMAIL)
            Session(
                userId = dto.userId,
                email = dto.email,
                accessToken = dto.accessToken,
                authProvider = provider
            )
        }.getOrNull()

    companion object {
        const val KEY_SESSION_JSON: String = "auth_session_v1"
    }
}
