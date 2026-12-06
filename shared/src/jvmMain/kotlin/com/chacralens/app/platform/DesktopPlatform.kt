package com.chacralens.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.chacralens.app.data.storage.FileStore
import com.chacralens.app.domain.port.ThumbnailMaker
import org.koin.core.module.Module
import org.koin.dsl.module
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

private val ImageExtensions = setOf("jpg", "jpeg", "png", "bmp")

/** Desktop adapters wired into Koin (called from main()). */
fun desktopPlatformModule(): Module = module {
    single<FileStore> { LocalFileStore(File(System.getProperty("user.home"), ".chacralens")) }
    single<ThumbnailMaker> { JvmThumbnailMaker() }
}

@Composable
actual fun rememberImagePicker(onImage: (ByteArray) -> Unit): ImagePicker {
    val currentOnImage by rememberUpdatedState(onImage)
    return remember {
        object : ImagePicker {
            override val supportsCamera: Boolean = false

            override fun takePhoto() = pickImage()

            override fun pickImage() {
                val dialog = FileDialog(null as Frame?, "ChacraLens", FileDialog.LOAD).apply {
                    setFilenameFilter { _, name -> name.substringAfterLast('.').lowercase() in ImageExtensions }
                    isVisible = true
                }
                val name = dialog.file ?: return
                val file = File(dialog.directory, name)
                runCatching { file.readBytes() }.getOrNull()?.let(currentOnImage)
            }
        }
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val currentOnBack by rememberUpdatedState(onBack)
    val isEnabled by rememberUpdatedState(enabled)
    DisposableEffect(Unit) {
        val callback: () -> Boolean = {
            if (isEnabled) {
                currentOnBack()
                true
            } else {
                false
            }
        }
        DesktopBack.register(callback)
        onDispose { DesktopBack.unregister(callback) }
    }
}

/**
 * Desktop equivalent of the Android back button: the window calls [dispatch] when Esc is pressed,
 * and the most recent enabled [PlatformBackHandler] handles it.
 */
object DesktopBack {
    private val callbacks = mutableListOf<() -> Boolean>()

    internal fun register(callback: () -> Boolean) {
        callbacks += callback
    }

    internal fun unregister(callback: () -> Boolean) {
        callbacks -= callback
    }

    /** Returns `true` when a screen handled the back action. */
    fun dispatch(): Boolean = callbacks.asReversed().any { it() }
}

private val TimestampFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())

actual fun formatTimestamp(epochMillis: Long): String =
    synchronized(TimestampFormat) { TimestampFormat.format(java.util.Date(epochMillis)) }
