package com.chacralens.app.ml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PreprocessorTest {

    @Test
    fun scaledSizeKeepsAspectRatioOnShortestSide() {
        assertEquals(ImageSize(448, 224), Preprocessor.scaledSize(1000, 500))
        assertEquals(ImageSize(224, 336), Preprocessor.scaledSize(400, 600))
        assertEquals(ImageSize(224, 224), Preprocessor.scaledSize(224, 224))
    }

    @Test
    fun centerCropOffsetIsCentered() {
        assertEquals(CropOffset(112, 0), Preprocessor.centerCropOffset(448, 224))
        assertEquals(CropOffset(0, 56), Preprocessor.centerCropOffset(224, 336))
    }

    @Test
    fun tensorIsNchwOfCenteredCrop() {
        // 4x2 image, crop 2x2 from x = 1..2. Each pixel encodes its column in R, row in G, 7 in B.
        val width = 4
        val height = 2
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            (0xFF shl 24) or (x shl 16) or (y shl 8) or 7
        }

        val tensor = Preprocessor.toNchwTensor(pixels, width, height, target = 2)

        val plane = 4
        assertEquals(12, tensor.size)
        // R plane holds the source columns 1 and 2.
        assertEquals(listOf(1f, 2f, 1f, 2f).map { it / 255f }, tensor.slice(0 until plane))
        // G plane holds the source rows 0 and 1.
        assertEquals(listOf(0f, 0f, 1f, 1f).map { it / 255f }, tensor.slice(plane until 2 * plane))
        // B plane is constant.
        assertEquals(List(plane) { 7f / 255f }, tensor.slice(2 * plane until 3 * plane))
    }

    @Test
    fun rejectsImagesSmallerThanTarget() {
        assertFailsWith<IllegalArgumentException> {
            Preprocessor.toNchwTensor(IntArray(4), width = 2, height = 2, target = 3)
        }
    }
}
