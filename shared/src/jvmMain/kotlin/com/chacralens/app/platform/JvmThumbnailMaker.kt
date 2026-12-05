package com.chacralens.app.platform

import com.chacralens.app.domain.port.ThumbnailMaker
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

actual val deviceKind: String = "desktop"

/** Desktop adapter: small JPEG thumbnails with ImageIO. */
class JvmThumbnailMaker : ThumbnailMaker {
    override fun thumbnail(imageBytes: ByteArray, maxSide: Int): ByteArray? {
        val source = runCatching { ImageIO.read(ByteArrayInputStream(imageBytes)) }.getOrNull() ?: return null
        val scale = minOf(1f, maxSide.toFloat() / maxOf(source.width, source.height))
        val width = maxOf(1, (source.width * scale).toInt())
        val height = maxOf(1, (source.height * scale).toInt())
        val target = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val graphics = target.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            graphics.drawImage(source, 0, 0, width, height, null)
        } finally {
            graphics.dispose()
        }
        return ByteArrayOutputStream().use { out ->
            ImageIO.write(target, "jpg", out)
            out.toByteArray()
        }
    }
}
