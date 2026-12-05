package com.chacralens.app.ml

/** Port: runs the classification model on a preprocessed tensor. */
interface LeafClassifier : AutoCloseable {
    /**
     * Classifies an NCHW [input] tensor of shape [ModelSpec.INPUT_SHAPE].
     *
     * @return one probability per [DiseaseLabel], in model output order (softmax already applied).
     */
    fun classify(input: FloatArray): FloatArray
}
