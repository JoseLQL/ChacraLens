package com.chacralens.app.ml

/**
 * Runs the full on-device diagnosis: decode → preprocess → classify → [Prediction].
 * Depends only on ports, so every platform and every test can plug its own adapters.
 */
class DiagnosisEngine(
    private val decoder: ImageDecoder,
    private val classifier: LeafClassifier,
) : AutoCloseable {

    /** Diagnoses the encoded image in [imageBytes]. Blocking: call it off the main thread. */
    fun diagnose(imageBytes: ByteArray): Prediction {
        val input = decoder.decodeToTensor(imageBytes, ModelSpec.INPUT_SIZE)
        return toPrediction(classifier.classify(input))
    }

    /** Occlusion heatmap showing which regions drove the [label] probability. Blocking. */
    fun explain(imageBytes: ByteArray, label: DiseaseLabel, gridSize: Int = HeatmapCalculator.DEFAULT_GRID): Heatmap {
        val input = decoder.decodeToTensor(imageBytes, ModelSpec.INPUT_SIZE)
        return HeatmapCalculator.occlusion(input, label.ordinal, classifier::classify, gridSize)
    }

    override fun close() {
        classifier.close()
    }

    companion object {
        /** Builds a [Prediction] from the model output (argmax + probability map). */
        fun toPrediction(probabilities: FloatArray): Prediction {
            require(probabilities.size == ModelSpec.CLASS_COUNT) {
                "Expected ${ModelSpec.CLASS_COUNT} probabilities, got ${probabilities.size}"
            }
            val best = probabilities.indices.maxBy { probabilities[it] }
            return Prediction(
                label = DiseaseLabel.fromIndex(best),
                confidence = probabilities[best],
                probabilities = DiseaseLabel.entries.associateWith { probabilities[it.ordinal] },
            )
        }
    }
}
