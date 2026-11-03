package com.ofekpintok.bitecoach.core.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

public class AppNavigator(
    initialKey: NavKey = LogKey()
) {
    private val _backStack = MutableStateFlow(listOf(initialKey))
    public val backStack: StateFlow<List<NavKey>> = _backStack.asStateFlow()

    private val _currentKey = MutableStateFlow(initialKey)
    public val currentKey: StateFlow<NavKey> = _currentKey.asStateFlow()

    public fun navigateTo(key: NavKey) {
        _backStack.update { stack ->
            val updated = if (stack.lastOrNull() == key) stack else stack + key
            _currentKey.value = updated.last()
            updated
        }
    }

    public fun switchTopLevel(key: NavKey) {
        _backStack.value = listOf(key)
        _currentKey.value = key
    }

    public fun popBack(): Boolean {
        val currentStack = _backStack.value
        if (currentStack.size <= 1) return false
        val updated = currentStack.dropLast(1)
        _backStack.value = updated
        _currentKey.value = updated.last()
        return true
    }
}
