package com.ofekpintok.bitecoach.navigation

import com.ofekpintok.bitecoach.core.navigation.AppNavigator
import com.ofekpintok.bitecoach.core.navigation.LogKey
import com.ofekpintok.bitecoach.core.navigation.SettingsKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

public class ShellDrawerNavigationHandler(
    private val navigator: AppNavigator
) {
    public val activeSelectedDateIso: Flow<String?> =
        navigator.currentKey
            .map { key -> (key as? LogKey)?.dateIso }
            .distinctUntilChanged()

    public fun onDaySelected(dateIso: String?) {
        navigator.switchTopLevel(LogKey(dateIso = dateIso))
    }

    public fun onSettingsClick() {
        navigator.navigateTo(SettingsKey)
    }
}
