package com.chacralens.app.platform

import androidx.compose.runtime.Composable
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
    // Desktop has no system back action; the in-app back arrow is used instead.
}

private val TimestampFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())

actual fun formatTimestamp(epochMillis: Long): String =
    synchronized(TimestampFormat) { TimestampFormat.format(java.util.Date(epochMillis)) }
