package com.ofekpintok.bitecoach.core.network

public fun interface SessionTokenProvider {
    public suspend fun getAccessToken(): String?
}

public class DevSessionTokenProvider(
    private val devToken: String = "dev-bitecoach-jwt-token"
) : SessionTokenProvider {
    override suspend fun getAccessToken(): String = devToken
}
