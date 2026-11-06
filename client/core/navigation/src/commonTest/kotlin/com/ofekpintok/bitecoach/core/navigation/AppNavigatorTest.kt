package com.ofekpintok.bitecoach.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppNavigatorTest {

    @Test
    fun initialStateStartsAtLogKey() {
        val navigator = AppNavigator()

        assertEquals(LogKey(dateIso = null), navigator.currentKey.value)
        assertEquals(listOf<NavKey>(LogKey(dateIso = null)), navigator.backStack.value)
        assertFalse((navigator.currentKey.value as LogKey).isReadOnly)
    }

    @Test
    fun switchTopLevelReplacesRootBetweenLogAndProfile() {
        val navigator = AppNavigator()

        navigator.switchTopLevel(ProfileKey())
        assertEquals(ProfileKey(), navigator.currentKey.value)
        assertEquals(listOf<NavKey>(ProfileKey()), navigator.backStack.value)

        navigator.switchTopLevel(LogKey())
        assertEquals(LogKey(), navigator.currentKey.value)
        assertEquals(listOf<NavKey>(LogKey()), navigator.backStack.value)
    }

    @Test
    fun navigateToPushesReadOnlyLogKeyAndPopBackRestoresPreviousKey() {
        val navigator = AppNavigator()
        val historyKey = LogKey(dateIso = "2026-11-01")

        navigator.navigateTo(historyKey)
        assertEquals(historyKey, navigator.currentKey.value)
        assertTrue((navigator.currentKey.value as LogKey).isReadOnly)
        assertEquals(2, navigator.backStack.value.size)

        assertTrue(navigator.popBack())
        assertEquals(LogKey(dateIso = null), navigator.currentKey.value)
        assertFalse(navigator.popBack())
    }
}
