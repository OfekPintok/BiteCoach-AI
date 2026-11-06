package com.ofekpintok.bitecoach.feature.profile.data

import com.ofekpintok.bitecoach.core.datastore.PreferencesStore
import com.ofekpintok.bitecoach.feature.profile.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal class ProfileLocalDataSource(
    private val preferencesStore: PreferencesStore,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    fun observeProfile(): Flow<UserProfile?> =
        preferencesStore.observeString(KEY_CACHED_USER_PROFILE).map { raw ->
            raw?.let { decodeSafe(it) }
        }

    suspend fun getProfile(): UserProfile? =
        preferencesStore.getString(KEY_CACHED_USER_PROFILE)?.let { decodeSafe(it) }

    suspend fun saveProfile(profile: UserProfile) {
        val dto = UserDtoMapper.toDto(profile)
        preferencesStore.putString(KEY_CACHED_USER_PROFILE, json.encodeToString(dto))
    }

    suspend fun clearProfile() {
        preferencesStore.remove(KEY_CACHED_USER_PROFILE)
    }

    private fun decodeSafe(raw: String): UserProfile? =
        runCatching {
            val dto = json.decodeFromString<UserDto>(raw)
            UserDtoMapper.toDomain(dto).getOrNull()
        }.getOrNull()

    companion object {
        internal const val KEY_CACHED_USER_PROFILE: String = "cached_user_profile_v1"
    }
}
