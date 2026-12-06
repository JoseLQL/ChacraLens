package com.chacralens.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigatorTest {

    @Test
    fun startsOnAnalyze() {
        val navigator = Navigator()
        assertEquals(Destination.Tab.ANALYZE, navigator.current)
    }

    @Test
    fun pushAndBack() {
        val navigator = Navigator()
        navigator.navigate(Destination.Result)
        assertEquals(Destination.Result, navigator.current)
        assertEquals(Destination.Tab.ANALYZE, navigator.currentTab)

        assertTrue(navigator.back())
        assertEquals(Destination.Tab.ANALYZE, navigator.current)
        assertFalse(navigator.back())
    }

    @Test
    fun selectingTabResetsStack() {
        val navigator = Navigator()
        navigator.navigate(Destination.Result)
        navigator.navigate(Destination.Tab.GUIDE)
        assertEquals(listOf<Destination>(Destination.Tab.GUIDE), navigator.backStack.value)
    }

    @Test
    fun backFromAnotherTabGoesHomeThenLetsTheAppClose() {
        val navigator = Navigator()
        navigator.navigate(Destination.Tab.HISTORY)
        navigator.navigate(Destination.Result)

        assertTrue(navigator.back())
        assertEquals(Destination.Tab.HISTORY, navigator.current)
        assertTrue(navigator.back())
        assertEquals(Destination.Tab.ANALYZE, navigator.current)
        assertFalse(navigator.canGoBack)
        assertFalse(navigator.back())
    }
}
