package com.ofekpintok.bitecoach.localization

import androidx.compose.runtime.Composable
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage

@Composable
expect fun BindPlatformAppLanguage(appLanguage: AppLanguage)
