package com.chacralens.app.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.chacralens.app.ml.ImageDecoder
import com.chacralens.app.ml.Preprocessor

/** Android adapter for [ImageDecoder] based on [BitmapFactory]. */
class AndroidImageDecoder : ImageDecoder {

    override fun decodeToTensor(bytes: ByteArray, size: Int): FloatArray {
        val bitmap = decodeSampled(bytes, size)
            ?: throw IllegalArgumentException("Unsupported or corrupted image")
        val scaledSize = Preprocessor.scaledSize(bitmap.width, bitmap.height, size)
        val scaled = Bitmap.createScaledBitmap(bitmap, scaledSize.width, scaledSize.height, true)
        val pixels = IntArray(scaledSize.width * scaledSize.height)
        scaled.getPixels(pixels, 0, scaledSize.width, 0, 0, scaledSize.width, scaledSize.height)
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
        return Preprocessor.toNchwTensor(pixels, scaledSize.width, scaledSize.height, size)
    }

    /** Decodes with a power-of-two sample size so large camera photos do not exhaust memory. */
    private fun decodeSampled(bytes: ByteArray, target: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val shortestSide = minOf(bounds.outWidth, bounds.outHeight)
        if (shortestSide <= 0) return null

        var sampleSize = 1
        while (shortestSide / (sampleSize * 2) >= target * 2) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}
