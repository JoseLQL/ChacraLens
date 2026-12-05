package com.chacralens.app.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Minimal multiplatform back stack. The bottom of the stack is always a [Destination.Tab].
 * Kept framework-free so it is unit-testable in commonTest.
 */
class Navigator(start: Destination.Tab = Destination.Tab.ANALYZE) {
    private val stack = MutableStateFlow<List<Destination>>(listOf(start))

    /** Current back stack, root first. */
    val backStack: StateFlow<List<Destination>> = stack.asStateFlow()

    /** Screen on top of the stack. */
    val current: Destination get() = stack.value.last()

    /** Tab that owns the current screen. */
    val currentTab: Destination.Tab get() = stack.value.first() as Destination.Tab

    /** Pushes [destination]; selecting a tab resets the stack to that tab. */
    fun navigate(destination: Destination) {
        stack.update { current ->
            when (destination) {
                is Destination.Tab -> listOf(destination)
                else -> current + destination
            }
        }
    }

    /** Pops the top screen. Returns `false` when already at a tab root. */
    fun back(): Boolean {
        if (stack.value.size <= 1) return false
        stack.update { it.dropLast(1) }
        return true
    }
}
