package com.chacralens.app.ml

class FakeImageDecoder : ImageDecoder {
    var decodedCount = 0
        private set

    override fun decodeToTensor(bytes: ByteArray, size: Int): FloatArray {
        decodedCount++
        return FloatArray(ModelSpec.CHANNELS * size * size)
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
