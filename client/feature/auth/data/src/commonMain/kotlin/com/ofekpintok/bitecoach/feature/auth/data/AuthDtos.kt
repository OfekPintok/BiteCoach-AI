package com.ofekpintok.bitecoach.feature.auth.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class EmailAuthRequestDto(
    @SerialName("email") val email: String,
    @SerialName("password") val password: String
)

@Serializable
internal data class GoogleAuthRequestDto(
    @SerialName("idToken") val idToken: String
)

@Serializable
internal data class AuthUserDto(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String,
    @SerialName("name") val name: String? = null,
    @SerialName("goalsConfigured") val goalsConfigured: Boolean = false
)

@Serializable
internal data class AuthResponseDto(
    @SerialName("accessToken") val accessToken: String,
    @SerialName("user") val user: AuthUserDto
)
