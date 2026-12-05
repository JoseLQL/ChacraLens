package com.chacralens.app.ml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HeatmapCalculatorTest {

    /** Fake model: the target probability drops only when the top-left pixel region is hidden. */
    private fun classifierSensitiveToTopLeft(target: Int): (FloatArray) -> FloatArray = { input ->
        val hidden = input[0] == HeatmapCalculator.OCCLUSION_FILL
        FloatArray(ModelSpec.CLASS_COUNT) { index -> if (index == target) (if (hidden) 0.2f else 0.9f) else 0.02f }
    }

    @Test
    fun occlusionHighlightsTheRegionThatMatters() {
        val input = FloatArray(ModelSpec.CHANNELS * ModelSpec.INPUT_SIZE * ModelSpec.INPUT_SIZE) { 1f }
        val target = DiseaseLabel.COMMON_RUST.ordinal

        val heatmap = HeatmapCalculator.occlusion(input, target, classifierSensitiveToTopLeft(target), gridSize = 7)

        assertEquals(1f, heatmap[0, 0])
        assertEquals(0f, heatmap[6, 6])
        assertEquals(48, heatmap.values.count { it == 0f })
    }

    @Test
    fun occlusionRestoresTheInput() {
        val input = FloatArray(ModelSpec.CHANNELS * ModelSpec.INPUT_SIZE * ModelSpec.INPUT_SIZE) { (it % 255) / 255f }
        val copy = input.copyOf()
        HeatmapCalculator.occlusion(input, 0, { FloatArray(ModelSpec.CLASS_COUNT) { 0.5f } })
        assertTrue(copy.contentEquals(input))
    }

    @Test
    fun logMarginGrowsWithConfidence() {
        val low = HeatmapCalculator.logMargin(floatArrayOf(0.5f, 0.4f, 0.1f), 0)
        val high = HeatmapCalculator.logMargin(floatArrayOf(0.99f, 0.005f, 0.005f), 0)
        assertTrue(high > low && low > 0f)
    }

    @Test
    fun normalizeKeepsZerosAndScalesMaxToOne() {
        assertEquals(listOf(0f, 0.5f, 1f), HeatmapCalculator.normalize(floatArrayOf(0f, 1f, 2f)).toList())
        assertEquals(listOf(0f, 0f), HeatmapCalculator.normalize(floatArrayOf(0f, 0f)).toList())
    }

    @Test
    fun upsampleKeepsRangeAndSize() {
        val heatmap = Heatmap(2, floatArrayOf(0f, 1f, 1f, 0f)).upsample(8)
        assertEquals(64, heatmap.values.size)
        assertTrue(heatmap.values.all { it in 0f..1f })
    }
}
