package com.chacralens.app

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.chacralens.app.platform.DesktopBack
import com.chacralens.app.platform.desktopPlatformModule
import java.awt.Dimension
import javax.imageio.ImageIO

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "ChacraLens",
        state = rememberWindowState(width = 1100.dp, height = 760.dp),
        // Esc works like the Android back button.
        onPreviewKeyEvent = { event ->
            event.type == KeyEventType.KeyDown && event.key == Key.Escape && DesktopBack.dispatch()
        },
    ) {
        // Narrowest window still usable: the phone layout with the bottom bar.
        window.minimumSize = Dimension(380, 600)
        // Taskbar and title bar icon (the MSI and shortcuts use icons/chacralens.ico).
        Thread.currentThread().contextClassLoader.getResourceAsStream("chacralens_icon.png")?.use {
            window.iconImage = ImageIO.read(it)
        }
        App(platformModule = desktopPlatformModule())
    }
}
