package com.chacralens.app.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
        stack.value = when (destination) {
            is Destination.Tab -> listOf(destination)
            else -> stack.value + destination
        }
    }

    /** `true` when [back] has somewhere to go, so the system back action must not close the app. */
    val canGoBack: Boolean get() = canGoBack(stack.value)

    /**
     * System back behavior, as in most Android apps: pop the top screen; on the root of another tab,
     * return to the home tab ([Destination.Tab.ANALYZE]). Returns `false` on the home tab root,
     * where the platform may close the app.
     */
    fun back(): Boolean {
        val current = stack.value
        if (!canGoBack(current)) return false
        stack.value = if (current.size > 1) current.dropLast(1) else listOf(HOME)
        return true
    }

    companion object {
        /** Tab that the back action returns to before leaving the app. */
        val HOME: Destination.Tab = Destination.Tab.ANALYZE

        /** Same rule as [canGoBack], for a back stack observed by the UI. */
        fun canGoBack(backStack: List<Destination>): Boolean = backStack.size > 1 || backStack.firstOrNull() != HOME
    }
}
