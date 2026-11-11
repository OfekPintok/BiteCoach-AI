package com.ofekpintok.bitecoach.feature.settings.data.di

import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier
import org.koin.core.scope.Scope

internal expect fun Scope.createPlatformNotificationNotifier(): NotificationNotifier
