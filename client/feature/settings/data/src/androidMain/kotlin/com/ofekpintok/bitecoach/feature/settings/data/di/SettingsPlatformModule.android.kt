package com.ofekpintok.bitecoach.feature.settings.data.di

import android.content.Context
import com.ofekpintok.bitecoach.feature.settings.api.NotificationNotifier
import com.ofekpintok.bitecoach.feature.settings.data.AndroidNotificationNotifier
import org.koin.core.scope.Scope

internal actual fun Scope.createPlatformNotificationNotifier(): NotificationNotifier {
    val context = checkNotNull(getOrNull<Context>()) {
        "Android Context is required to initialize AndroidNotificationNotifier"
    }
    return AndroidNotificationNotifier(context)
}
