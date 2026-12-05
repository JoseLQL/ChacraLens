package com.chacralens.app.platform

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.chacralens.app.data.storage.FileStore
import com.chacralens.app.domain.port.ThumbnailMaker
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

/** Android adapters wired into Koin (called from MainActivity). */
fun androidPlatformModule(context: Context): Module = module {
    single<FileStore> { LocalFileStore(File(context.filesDir, "chacralens")) }
    single<ThumbnailMaker> { AndroidThumbnailMaker() }
}

@Composable
actual fun rememberImagePicker(onImage: (ByteArray) -> Unit): ImagePicker {
    val context = LocalContext.current
    val currentOnImage by rememberUpdatedState(onImage)
    var pendingCapture by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { context.readBytes(it) }?.let(currentOnImage)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val uri = pendingCapture
        if (taken && uri != null) context.readBytes(uri)?.let(currentOnImage)
    }

    return remember(context) {
        object : ImagePicker {
            override val supportsCamera: Boolean = true

            override fun takePhoto() {
                val directory = File(context.cacheDir, "captures").apply { mkdirs() }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.chacralens.fileprovider",
                    File(directory, "capture.jpg"),
                )
                pendingCapture = uri
                cameraLauncher.launch(uri)
            }

            override fun pickImage() {
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

private fun Context.readBytes(uri: Uri): ByteArray? =
    runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()

private val TimestampFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())

actual fun formatTimestamp(epochMillis: Long): String =
    synchronized(TimestampFormat) { TimestampFormat.format(java.util.Date(epochMillis)) }
