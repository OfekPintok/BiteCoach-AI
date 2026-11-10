package com.ofekpintok.bitecoach.navigation

import app.cash.turbine.test
import com.ofekpintok.bitecoach.core.navigation.AppNavigator
import com.ofekpintok.bitecoach.core.navigation.LogKey
import com.ofekpintok.bitecoach.core.navigation.ProfileKey
import com.ofekpintok.bitecoach.core.navigation.SettingsKey
import com.ofekpintok.bitecoach.di.sharedCoreModules
import com.ofekpintok.bitecoach.feature.history.api.HistoryDrawerSlot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ShellDrawerNavigationHandlerTest {

    @Test
    fun `activeSelectedDateIso tracks current LogKey dateIso and emits null on non-LogKey`() = runTest {
        val navigator = AppNavigator()
        val handler = ShellDrawerNavigationHandler(navigator)

        handler.activeSelectedDateIso.test {
            assertNull(awaitItem())

            navigator.switchTopLevel(LogKey(dateIso = "2026-11-07"))
            assertEquals("2026-11-07", awaitItem())

            navigator.switchTopLevel(ProfileKey())
            assertNull(awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onDaySelected switches top-level between read-only past day and live Today`() {
        val navigator = AppNavigator()
        val handler = ShellDrawerNavigationHandler(navigator)

        handler.onDaySelected("2026-11-07")
        assertEquals(LogKey(dateIso = "2026-11-07"), navigator.currentKey.value)
        assertTrue((navigator.currentKey.value as LogKey).isReadOnly)

        handler.onDaySelected(null)
        assertEquals(LogKey(dateIso = null), navigator.currentKey.value)
        assertFalse((navigator.currentKey.value as LogKey).isReadOnly)
    }

    @Test
    fun `onSettingsClick pushes SettingsKey onto backstack so popBack restores previous screen`() {
        val navigator = AppNavigator()
        val handler = ShellDrawerNavigationHandler(navigator)

        handler.onDaySelected("2026-11-05")
        handler.onSettingsClick()

        assertEquals(SettingsKey, navigator.currentKey.value)
        assertTrue(navigator.popBack())
        assertEquals(LogKey(dateIso = "2026-11-05"), navigator.currentKey.value)
    }

    @Test
    fun `sharedCoreModules registers HistoryDrawerSlot in Koin`() {
        val koinApp = koinApplication {
            modules(sharedCoreModules())
        }
        try {
            val slot = koinApp.koin.getOrNull<HistoryDrawerSlot>()
            assertNotNull(slot)
        } finally {
            koinApp.close()
        }
    }

    @Test
    fun `loggedMealDates triggers navigation to live Today when currently on historical LogKey`() = runTest {
        val navigator = AppNavigator()
        navigator.switchTopLevel(LogKey(dateIso = "2026-11-08"))
        assertTrue((navigator.currentKey.value as LogKey).isReadOnly)

        val mealDatesFlow = MutableSharedFlow<LocalDate>(extraBufferCapacity = 1)
        val handler = ShellDrawerNavigationHandler(
            navigator = navigator,
            loggedMealDates = mealDatesFlow,
            scope = backgroundScope
        )
        runCurrent()

        mealDatesFlow.emit(LocalDate(2026, 11, 9))
        runCurrent()

        assertEquals(LogKey(dateIso = null), navigator.currentKey.value)
        assertFalse((navigator.currentKey.value as LogKey).isReadOnly)
        handler.cancel()
    }

    @Test
    fun `loggedMealDates does not re-navigate if already on live Today`() = runTest {
        val navigator = AppNavigator()
        navigator.switchTopLevel(LogKey(dateIso = null))

        val mealDatesFlow = MutableSharedFlow<LocalDate>(extraBufferCapacity = 1)
        val handler = ShellDrawerNavigationHandler(
            navigator = navigator,
            loggedMealDates = mealDatesFlow,
            scope = backgroundScope
        )
        runCurrent()

        mealDatesFlow.emit(LocalDate(2026, 11, 9))
        runCurrent()

        assertEquals(LogKey(dateIso = null), navigator.currentKey.value)
        handler.cancel()
    }

    @Test
    fun `loggedMealDates does not navigate away if on non-LogKey screen`() = runTest {
        val navigator = AppNavigator()
        navigator.switchTopLevel(SettingsKey)

        val mealDatesFlow = MutableSharedFlow<LocalDate>(extraBufferCapacity = 1)
        val handler = ShellDrawerNavigationHandler(
            navigator = navigator,
            loggedMealDates = mealDatesFlow,
            scope = backgroundScope
        )
        runCurrent()

        mealDatesFlow.emit(LocalDate(2026, 11, 9))
        runCurrent()

        assertEquals(SettingsKey, navigator.currentKey.value)
        handler.cancel()
    }

    @Test
    fun `isParsing triggers immediate navigation to live Today when currently on historical LogKey`() = runTest {
        val navigator = AppNavigator()
        navigator.switchTopLevel(LogKey(dateIso = "2026-11-08"))
        assertTrue((navigator.currentKey.value as LogKey).isReadOnly)

        val isParsingFlow = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
        val handler = ShellDrawerNavigationHandler(
            navigator = navigator,
            isParsing = isParsingFlow,
            scope = backgroundScope
        )
        runCurrent()

        isParsingFlow.emit(true)
        runCurrent()

        assertEquals(LogKey(dateIso = null), navigator.currentKey.value)
        assertFalse((navigator.currentKey.value as LogKey).isReadOnly)
        handler.cancel()
    }

    @Test
    fun `isParsing does not navigate away if on non-LogKey screen`() = runTest {
        val navigator = AppNavigator()
        navigator.switchTopLevel(SettingsKey)

        val isParsingFlow = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
        val handler = ShellDrawerNavigationHandler(
            navigator = navigator,
            isParsing = isParsingFlow,
            scope = backgroundScope
        )
        runCurrent()

        isParsingFlow.emit(true)
        runCurrent()

        assertEquals(SettingsKey, navigator.currentKey.value)
        handler.cancel()
    }
}
