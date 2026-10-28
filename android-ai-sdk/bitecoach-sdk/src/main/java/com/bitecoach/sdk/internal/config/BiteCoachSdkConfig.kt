package com.bitecoach.sdk.internal.config

import android.content.Context

internal class BiteCoachSdkConfig internal constructor(
    val apiKey: String,
    val applicationContext: Context,
    val enableLocalCache: Boolean,
    val timeoutSeconds: Int,
    val baseUrl: String = "http://10.0.2.2:3000"
)