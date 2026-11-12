package com.ofekpintok.bitecoach.localization

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import java.util.Locale

private val systemDefaultLocale: Locale by lazy { Locale.getDefault() }
private val systemDefaultLocaleList: LocaleList? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) LocaleList.getDefault() else null
}

private fun applyAndroidLocale(appLanguage: AppLanguage, context: Context) {
    val targetLocale = when (appLanguage) {
        AppLanguage.HEBREW -> Locale.forLanguageTag("he")
        AppLanguage.ENGLISH -> Locale.ENGLISH
        AppLanguage.SYSTEM -> systemDefaultLocale
    }

    if (Locale.getDefault() != targetLocale) {
        Locale.setDefault(targetLocale)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        val targetList = when (appLanguage) {
            AppLanguage.SYSTEM -> systemDefaultLocaleList ?: LocaleList(targetLocale)
            else -> LocaleList(targetLocale)
        }
        if (LocaleList.getDefault() != targetList) {
            LocaleList.setDefault(targetList)
        }
    }

    val res = context.resources
    val config = Configuration(res.configuration)
    config.setLocale(targetLocale)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        val targetList = when (appLanguage) {
            AppLanguage.SYSTEM -> systemDefaultLocaleList ?: LocaleList(targetLocale)
            else -> LocaleList(targetLocale)
        }
        config.setLocales(targetList)
    }
    config.setLayoutDirection(targetLocale)
    @Suppress("DEPRECATION")
    res.updateConfiguration(config, res.displayMetrics)
}

@Composable
actual fun BindPlatformAppLanguage(appLanguage: AppLanguage) {
    val context = LocalContext.current
    applyAndroidLocale(appLanguage, context)
    DisposableEffect(appLanguage) {
        onDispose { }
    }
}
