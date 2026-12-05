package com.chacralens.app.ml

/** Decodes every image to one solid [color] (RGB 0..1); leaf green by default. */
class FakeImageDecoder(private val color: Triple<Float, Float, Float> = LEAF_GREEN) : ImageDecoder {
    var decodedCount = 0
        private set

    override fun decodeToTensor(bytes: ByteArray, size: Int): FloatArray {
        decodedCount++
        val plane = size * size
        return FloatArray(ModelSpec.CHANNELS * plane) { index ->
            when (index / plane) {
                0 -> color.first
                1 -> color.second
                else -> color.third
            }
        }
    }

    companion object {
        val LEAF_GREEN = Triple(0.25f, 0.55f, 0.20f)
        val DOG_BROWN = Triple(0.55f, 0.38f, 0.22f)
        val FLOOR_GRAY = Triple(0.60f, 0.60f, 0.58f)
    }
}

class FakeLeafClassifier(private val output: FloatArray) : LeafClassifier {
    var closed = false
        private set

    override fun classify(input: FloatArray): FloatArray = output

    override fun close() {
        closed = true
    }
}

fun probabilitiesFor(label: DiseaseLabel, confidence: Float): FloatArray {
    val rest = (1f - confidence) / (ModelSpec.CLASS_COUNT - 1)
    return FloatArray(ModelSpec.CLASS_COUNT) { index -> if (index == label.ordinal) confidence else rest }
}
