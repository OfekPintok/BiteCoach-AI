package com.ofekpintok.bitecoach.feature.settings.data.di

import android.content.Context
import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier
import com.ofekpintok.bitecoach.feature.settings.data.AndroidNotificationNotifier
import com.ofekpintok.bitecoach.feature.settings.data.RecordingNotificationNotifier
import org.koin.core.scope.Scope

internal actual fun Scope.createPlatformNotificationNotifier(): NotificationNotifier {
    val context = getOrNull<Context>() ?: return RecordingNotificationNotifier()
    return AndroidNotificationNotifier(context)
}
