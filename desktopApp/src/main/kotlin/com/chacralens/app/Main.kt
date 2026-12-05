package com.chacralens.app

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.chacralens.app.platform.desktopPlatformModule

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "ChacraLens",
    ) {
        App(platformModule = desktopPlatformModule())
    }
}
