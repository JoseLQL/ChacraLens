package com.chacralens.app.platform

import com.chacralens.app.ml.ImageDecoder
import com.chacralens.app.ml.Preprocessor
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO

/** Desktop (JVM) adapter for [ImageDecoder] based on ImageIO and Java2D. */
class JvmImageDecoder : ImageDecoder {

    override fun decodeToTensor(bytes: ByteArray, size: Int): FloatArray {
        val source = ImageIO.read(ByteArrayInputStream(bytes))
            ?: throw IllegalArgumentException("Unsupported or corrupted image")
        val scaledSize = Preprocessor.scaledSize(source.width, source.height, size)
        val scaled = downscale(source, scaledSize.width, scaledSize.height)
        val pixels = scaled.getRGB(0, 0, scaledSize.width, scaledSize.height, null, 0, scaledSize.width)
        return Preprocessor.toNchwTensor(pixels, scaledSize.width, scaledSize.height, size)
    }

    /** Halves the image step by step before the final resize to avoid aliasing on big photos. */
    private fun downscale(source: BufferedImage, width: Int, height: Int): BufferedImage {
        var current = source
        while (current.width / 2 >= width && current.height / 2 >= height) {
            current = resize(current, current.width / 2, current.height / 2)
        }
        return resize(current, width, height)
    }

    private fun resize(source: BufferedImage, width: Int, height: Int): BufferedImage {
        val target = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val graphics = target.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            graphics.drawImage(source, 0, 0, width, height, null)
        } finally {
            graphics.dispose()
        }
        return target
    }
}
