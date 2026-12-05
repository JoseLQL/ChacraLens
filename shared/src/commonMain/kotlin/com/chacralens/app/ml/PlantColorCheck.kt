package com.chacralens.app.ml

/**
 * Guard against images that are clearly not a plant (a dog, a floor, a face).
 *
 * The classifier is closed-set: it must pick one of its 6 classes even for things it never saw,
 * and softmax scores are over-confident. Before trusting it, we measure how much of the model input
 * has plant colors (green to yellow-green). Corn leaves, even diseased ones, keep a lot of green;
 * most non-leaf photos do not. Below [MIN_COVERAGE] the result is reported as "not a corn leaf".
 * It does not catch green things that are not corn (grass, other plants): the model still decides those.
 */
object PlantColorCheck {
    /** Minimum share of plant-colored pixels. The bundled leaf samples measure 0.56–0.97. */
    const val MIN_COVERAGE: Float = 0.15f

    private const val MIN_HUE = 35f
    private const val MAX_HUE = 170f
    private const val MIN_SATURATION = 0.20f
    private const val MIN_VALUE = 0.20f

    /** Share (0..1) of pixels in the NCHW RGB [tensor] (values 0..1, [size]x[size]) with plant colors. */
    fun coverage(tensor: FloatArray, size: Int = ModelSpec.INPUT_SIZE): Float {
        val plane = size * size
        require(tensor.size >= ModelSpec.CHANNELS * plane) { "Tensor too small for ${size}x$size" }
        var plant = 0
        for (i in 0 until plane) {
            if (isPlantColor(tensor[i], tensor[plane + i], tensor[2 * plane + i])) plant++
        }
        return plant.toFloat() / plane
    }

    /** `true` when the image has enough plant colors to be a leaf. */
    fun looksLikePlant(tensor: FloatArray, size: Int = ModelSpec.INPUT_SIZE): Boolean = coverage(tensor, size) >= MIN_COVERAGE

    internal fun isPlantColor(r: Float, g: Float, b: Float): Boolean {
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        if (max < MIN_VALUE || delta / max < MIN_SATURATION) return false
        val hue = when (max) {
            r -> 60f * (((g - b) / delta).mod(6f))
            g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }
        return hue in MIN_HUE..MAX_HUE
    }
}
