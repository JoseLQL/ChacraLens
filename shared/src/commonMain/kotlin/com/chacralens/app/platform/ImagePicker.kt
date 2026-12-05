package com.chacralens.app.platform

import androidx.compose.runtime.Composable

/** Opens the platform's photo sources. Results arrive through the callback given to [rememberImagePicker]. */
interface ImagePicker {
    /** `true` when the device can take a photo (phones); Desktop only picks files. */
    val supportsCamera: Boolean

    fun takePhoto()

    fun pickImage()
}

/** Remembers a picker that delivers the encoded bytes of the chosen photo to [onImage]. */
@Composable
expect fun rememberImagePicker(onImage: (ByteArray) -> Unit): ImagePicker

/** Handles the system back action where the platform has one (Android). */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/** Formats an epoch-millis timestamp as a short local date and time. */
expect fun formatTimestamp(epochMillis: Long): String
