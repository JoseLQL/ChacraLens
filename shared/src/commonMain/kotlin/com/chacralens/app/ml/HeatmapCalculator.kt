package com.chacralens.app.ml

import kotlin.math.ln

/**
 * Occlusion-sensitivity explainability (SPEC §3.2), pure Kotlin so it runs the same on every platform:
 * hide one cell of the input at a time and measure how much the evidence for the target class drops.
 *
 * Evidence is the log-margin `ln(p_target) - ln(max p_other)` instead of the raw probability:
 * confident predictions saturate the softmax near 1.0, where hiding a patch barely moves the probability
 * but still clearly moves the margin.
 */
object HeatmapCalculator {
    /** Default number of cells per side (32×32 px patches on a 224 px input). */
    const val DEFAULT_GRID: Int = 7

    /** Gray used to hide a patch (inputs are in `0..1`). */
    const val OCCLUSION_FILL: Float = 0.5f

    /**
     * @param input NCHW tensor of [size]×[size] RGB.
     * @param targetIndex model output index of the class to explain.
     * @param classify runs the model and returns one probability per class.
     */
    fun occlusion(
        input: FloatArray,
        targetIndex: Int,
        classify: (FloatArray) -> FloatArray,
        gridSize: Int = DEFAULT_GRID,
        size: Int = ModelSpec.INPUT_SIZE,
    ): Heatmap {
        require(input.size == ModelSpec.CHANNELS * size * size) { "Unexpected input size ${input.size}" }
        val baseline = logMargin(classify(input), targetIndex)
        val drops = FloatArray(gridSize * gridSize)
        val occluded = input.copyOf()
        val plane = size * size

        for (row in 0 until gridSize) {
            for (column in 0 until gridSize) {
                val yRange = (row * size / gridSize) until ((row + 1) * size / gridSize)
                val xRange = (column * size / gridSize) until ((column + 1) * size / gridSize)
                fillPatch(occluded, plane, size, yRange, xRange) { OCCLUSION_FILL }
                drops[row * gridSize + column] = (baseline - logMargin(classify(occluded), targetIndex)).coerceAtLeast(0f)
                fillPatch(occluded, plane, size, yRange, xRange) { index -> input[index] }
            }
        }
        return Heatmap(gridSize, normalize(drops))
    }

    /** `ln(p_target) - ln(max p_other)`: how strongly the model prefers the target class. */
    fun logMargin(probabilities: FloatArray, targetIndex: Int): Float {
        var bestOther = 0f
        for (index in probabilities.indices) {
            if (index != targetIndex && probabilities[index] > bestOther) bestOther = probabilities[index]
        }
        return ln(probabilities[targetIndex] + EPSILON) - ln(bestOther + EPSILON)
    }

    /** Scales values so the largest becomes 1; all zeros stay zeros. */
    fun normalize(values: FloatArray): FloatArray {
        val max = values.maxOrNull() ?: 0f
        return if (max <= 0f) FloatArray(values.size) else FloatArray(values.size) { values[it] / max }
    }

    private const val EPSILON = 1e-12f

    private inline fun fillPatch(
        tensor: FloatArray,
        plane: Int,
        size: Int,
        yRange: IntRange,
        xRange: IntRange,
        value: (Int) -> Float,
    ) {
        for (channel in 0 until ModelSpec.CHANNELS) {
            for (y in yRange) {
                for (x in xRange) {
                    val index = channel * plane + y * size + x
                    tensor[index] = value(index)
                }
            }
        }
    }
}
