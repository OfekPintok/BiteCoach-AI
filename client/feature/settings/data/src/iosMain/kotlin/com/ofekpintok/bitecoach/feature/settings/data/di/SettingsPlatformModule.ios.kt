package com.ofekpintok.bitecoach.feature.settings.data.di

import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier
import com.ofekpintok.bitecoach.feature.settings.data.RecordingNotificationNotifier
import org.koin.core.scope.Scope

internal actual fun Scope.createPlatformNotificationNotifier(): NotificationNotifier =
    RecordingNotificationNotifier()
