package com.chacralens.app.ml

import kotlin.math.roundToInt

/** Width and height of an image in pixels. */
data class ImageSize(val width: Int, val height: Int)

/** Top-left corner of a crop. */
data class CropOffset(val x: Int, val y: Int)

/**
 * Platform-independent image preprocessing shared by every [ImageDecoder] (SPEC §3):
 * resize the shortest side to the target, center-crop, convert to NCHW RGB in `0..1`.
 */
object Preprocessor {

    /** Size after scaling the shortest side to [target] while keeping the aspect ratio. */
    fun scaledSize(width: Int, height: Int, target: Int = ModelSpec.INPUT_SIZE): ImageSize {
        require(width > 0 && height > 0) { "Image size must be positive, was ${width}x$height" }
        val scale = target.toFloat() / minOf(width, height)
        return ImageSize(
            width = maxOf(target, (width * scale).roundToInt()),
            height = maxOf(target, (height * scale).roundToInt()),
        )
    }

    /** Offset of a centered [target]x[target] crop inside a [width]x[height] image. */
    fun centerCropOffset(width: Int, height: Int, target: Int = ModelSpec.INPUT_SIZE): CropOffset =
        CropOffset(x = (width - target) / 2, y = (height - target) / 2)

    /**
     * Converts row-major ARGB [pixels] of an image already scaled with [scaledSize]
     * into an NCHW tensor of the centered [target]x[target] crop.
     */
    fun toNchwTensor(
        pixels: IntArray,
        width: Int,
        height: Int,
        target: Int = ModelSpec.INPUT_SIZE,
    ): FloatArray {
        require(pixels.size == width * height) { "Expected ${width * height} pixels, got ${pixels.size}" }
        require(width >= target && height >= target) { "Image ${width}x$height is smaller than $target" }

        val offset = centerCropOffset(width, height, target)
        val plane = target * target
        val tensor = FloatArray(ModelSpec.CHANNELS * plane)
        for (y in 0 until target) {
            for (x in 0 until target) {
                val pixel = pixels[(y + offset.y) * width + (x + offset.x)]
                val index = y * target + x
                tensor[index] = channel(pixel, shift = 16)
                tensor[plane + index] = channel(pixel, shift = 8)
                tensor[2 * plane + index] = channel(pixel, shift = 0)
            }
        }
        return tensor
    }

    private fun channel(pixel: Int, shift: Int): Float = ((pixel shr shift) and 0xFF) / 255f
}
