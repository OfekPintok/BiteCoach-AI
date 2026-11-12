package com.ofekpintok.bitecoach.localization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import platform.Foundation.NSUserDefaults

private const val APPLE_LANGUAGES_KEY = "AppleLanguages"

private fun applyIosLocale(appLanguage: AppLanguage) {
    val defaults = NSUserDefaults.standardUserDefaults
    when (appLanguage) {
        AppLanguage.HEBREW -> {
            defaults.setObject(listOf("he"), APPLE_LANGUAGES_KEY)
        }
        AppLanguage.ENGLISH -> {
            defaults.setObject(listOf("en"), APPLE_LANGUAGES_KEY)
        }
        AppLanguage.SYSTEM -> {
            defaults.removeObjectForKey(APPLE_LANGUAGES_KEY)
        }
    }
}

@Composable
actual fun BindPlatformAppLanguage(appLanguage: AppLanguage) {
    applyIosLocale(appLanguage)
    DisposableEffect(appLanguage) {
        onDispose { }
    }
}
