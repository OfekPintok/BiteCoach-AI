package com.ofekpintok.bitecoach.navigation

import com.ofekpintok.bitecoach.core.navigation.AppNavigator
import com.ofekpintok.bitecoach.core.navigation.LogKey
import com.ofekpintok.bitecoach.core.navigation.SettingsKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.datetime.LocalDate

public class ShellDrawerNavigationHandler(
    private val navigator: AppNavigator,
    loggedMealDates: Flow<LocalDate>? = null,
    scope: CoroutineScope? = null
) {
    public val activeSelectedDateIso: Flow<String?> =
        navigator.currentKey
            .map { key -> (key as? LogKey)?.dateIso }
            .distinctUntilChanged()

    private val loggedMealsJob: Job? = if (loggedMealDates != null && scope != null) {
        loggedMealDates
            .onEach {
                val current = navigator.currentKey.value
                if (current is LogKey && current.isReadOnly) {
                    onDaySelected(null)
                }
            }
            .launchIn(scope)
    } else {
        null
    }

    public fun onDaySelected(dateIso: String?) {
        navigator.switchTopLevel(LogKey(dateIso = dateIso))
    }

    public fun onSettingsClick() {
        navigator.navigateTo(SettingsKey)
    }

    public fun cancel() {
        loggedMealsJob?.cancel()
    }
}
